package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ActiveCallState(
    val phoneNumber: String,
    val isConnected: Boolean = false,
    val secondsElapsed: Int = 0,
    val accumulatedCost: Double = 0.0,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false
)

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository
    private val context: Context = application.applicationContext

    init {
        val database = AppDatabase.getDatabase(context)
        repository = AppRepository(database.dao())
        
        // Ensure initial user data and call logs are prepopulated
        viewModelScope.launch {
            repository.ensurePrepopulatedData()
        }
    }

    // --- Authentication & Account States ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val usernameInput = MutableStateFlow("")
    val passwordInput = MutableStateFlow("")
    val authError = MutableStateFlow<String?>(null)

    // --- Admin panel lists ---
    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Dynamic navigation & ui states ---
    private val _currentTab = MutableStateFlow(1) // Start at Recents tab (tab indices: 0=Favorites, 1=Recents, 2=Contacts, 3=Chat)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _showSideMenu = MutableStateFlow(false)
    val showSideMenu: StateFlow<Boolean> = _showSideMenu.asStateFlow()

    private val _showKeypad = MutableStateFlow(false)
    val showKeypad: StateFlow<Boolean> = _showKeypad.asStateFlow()

    private val _keypadInput = MutableStateFlow("")
    val keypadInput: StateFlow<String> = _keypadInput.asStateFlow()

    private val _contactsPermissionGranted = MutableStateFlow(false)
    val contactsPermissionGranted: StateFlow<Boolean> = _contactsPermissionGranted.asStateFlow()

    private val _showAdminPanel = MutableStateFlow(false)
    val showAdminPanel: StateFlow<Boolean> = _showAdminPanel.asStateFlow()

    private val _showCallScreen = MutableStateFlow(false)
    val showCallScreen: StateFlow<Boolean> = _showCallScreen.asStateFlow()

    // --- Active simulated call state ---
    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()
    private var callJob: Job? = null

    // Cost rate in USD per second (e.g. $0.003/sec is roughly $0.18/min)
    private val callRatePerSecond = 0.003 

    // --- Reactive Lists based on logged in user ---
    val currentCallLogs: StateFlow<List<CallLog>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getCallLogs(user.username) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentContacts: StateFlow<List<Contact>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getContacts(user.username) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentFavoriteContacts: StateFlow<List<Contact>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getFavoriteContacts(user.username) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentChats: StateFlow<List<ChatMessage>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getChatMessages(user.username) else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Chat Room state ---
    private val _activeChatContact = MutableStateFlow<String?>(null)
    val activeChatContact: StateFlow<String?> = _activeChatContact.asStateFlow()

    val currentChatConversation: StateFlow<List<ChatMessage>> = combine(_currentUser, _activeChatContact) { user, contact ->
        user to contact
    }.flatMapLatest { (user, contact) ->
        if (user != null && contact != null) {
            repository.getConversation(user.username, contact)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentChatMessageText = MutableStateFlow("")

    // --- Functions & Actions ---

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    fun toggleSideMenu(show: Boolean) {
        _showSideMenu.value = show
    }

    fun toggleKeypad(show: Boolean) {
        _showKeypad.value = show
    }

    fun toggleAdminPanel(show: Boolean) {
        _showAdminPanel.value = show
    }

    fun requestContactsPermission() {
        _contactsPermissionGranted.value = true
        Toast.makeText(context, "Contacts list synchronized successfully!", Toast.LENGTH_SHORT).show()
    }

    // Keypad number manipulation
    fun onKeypadPress(char: Char) {
        _keypadInput.value += char
    }

    fun onKeypadBackspace() {
        val current = _keypadInput.value
        if (current.isNotEmpty()) {
            _keypadInput.value = current.dropLast(1)
        }
    }

    fun clearKeypadInput() {
        _keypadInput.value = ""
    }

    // Authentication Logic
    fun login() {
        val userVal = usernameInput.value.trim()
        val passVal = passwordInput.value.trim()

        if (userVal.isEmpty() || passVal.isEmpty()) {
            authError.value = "Username and password cannot be empty!"
            return
        }

        viewModelScope.launch {
            val dbUser = repository.getUserByUsername(userVal)
            if (dbUser != null && dbUser.password == passVal) {
                _currentUser.value = dbUser
                authError.value = null
                // Clear inputs
                usernameInput.value = ""
                passwordInput.value = ""
                Toast.makeText(context, "Welcome back, ${dbUser.username}!", Toast.LENGTH_SHORT).show()
            } else {
                authError.value = "Incorrect Username or Password!"
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _showSideMenu.value = false
        _showAdminPanel.value = false
        _showKeypad.value = false
        _showCallScreen.value = false
        _activeCall.value = null
        callJob?.cancel()
        Toast.makeText(context, "Logged out successfully.", Toast.LENGTH_SHORT).show()
    }

    suspend fun registerUserSelf(user: String, pass: String): Boolean {
        val existing = repository.getUserByUsername(user)
        if (existing != null) {
            authError.value = "Username '$user' is already taken!"
            return false
        }
        val newUser = User(username = user, password = pass, balance = 10.0, isAdmin = false)
        val id = repository.insertUser(newUser)
        return id > 0
    }

    // --- Admin Operations ---
    val adminNewUsername = MutableStateFlow("")
    val adminNewPassword = MutableStateFlow("")
    val adminNewIsAdmin = MutableStateFlow(false)
    val adminBalanceAddAmount = MutableStateFlow("")

    fun adminCreateUser() {
        val username = adminNewUsername.value.trim()
        val password = adminNewPassword.value.trim()
        val isAdmin = adminNewIsAdmin.value

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(context, "Username and password required for new user!", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            val existing = repository.getUserByUsername(username)
            if (existing != null) {
                Toast.makeText(context, "User '$username' already exists!", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val newUser = User(username = username, password = password, balance = 0.0, isAdmin = isAdmin)
            val insertedId = repository.insertUser(newUser)
            if (insertedId > 0) {
                Toast.makeText(context, "Account '$username' created successfully!", Toast.LENGTH_SHORT).show()
                adminNewUsername.value = ""
                adminNewPassword.value = ""
                adminNewIsAdmin.value = false
            } else {
                Toast.makeText(context, "Failed to create account.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun adminAddBalance(targetUsername: String) {
        val amountStr = adminBalanceAddAmount.value.trim()
        val amount = amountStr.toDoubleOrNull() ?: 0.0

        if (amount <= 0.0) {
            Toast.makeText(context, "Please enter a valid positive amount!", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            val targetUser = repository.getUserByUsername(targetUsername)
            if (targetUser != null) {
                val updatedBalance = targetUser.balance + amount
                repository.updateBalanceByUsername(targetUsername, updatedBalance)
                Toast.makeText(context, "Added $$amount to $targetUsername success! New balance: $$updatedBalance", Toast.LENGTH_LONG).show()
                adminBalanceAddAmount.value = ""
                
                // If the target is the currently logged in user, refresh their session
                val current = _currentUser.value
                if (current != null && current.username == targetUsername) {
                    _currentUser.value = targetUser.copy(balance = updatedBalance)
                }
            } else {
                Toast.makeText(context, "User not found!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- Contact Management ---
    val contactNameInput = MutableStateFlow("")
    val contactPhoneInput = MutableStateFlow("")
    val contactEmailInput = MutableStateFlow("")

    fun saveContact() {
        val user = _currentUser.value ?: return
        val name = contactNameInput.value.trim()
        val phone = contactPhoneInput.value.trim()
        val email = contactEmailInput.value.trim()

        if (name.isEmpty() || phone.isEmpty()) {
            Toast.makeText(context, "Name and Phone Number are required!", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            val newContact = Contact(username = user.username, name = name, phoneNumber = phone, email = email)
            repository.insertContact(newContact)
            Toast.makeText(context, "Contact saved successfully!", Toast.LENGTH_SHORT).show()
            contactNameInput.value = ""
            contactPhoneInput.value = ""
            contactEmailInput.value = ""
        }
    }

    fun toggleContactFavorite(contact: Contact) {
        viewModelScope.launch {
            repository.insertContact(contact.copy(isFavorite = !contact.isFavorite))
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            Toast.makeText(context, "Contact deleted.", Toast.LENGTH_SHORT).show()
        }
    }

    // --- SMS/Chat Operations ---
    fun openChat(contactName: String) {
        _activeChatContact.value = contactName
        _currentTab.value = 3 // Switch to Chat Tab or navigate inside chat dialog
    }

    fun sendChatMessage() {
        val user = _currentUser.value ?: return
        val contactName = _activeChatContact.value ?: return
        val text = currentChatMessageText.value.trim()

        if (text.isEmpty()) return

        viewModelScope.launch {
            // Write user's message
            val outMsg = ChatMessage(username = user.username, contactNumber = contactName, messageText = text, isSent = true)
            repository.insertChatMessage(outMsg)
            currentChatMessageText.value = ""

            // Simulate automatic receiver counter-reply for real interactive experience!
            delay(1500)
            val replyMessage = "I received your packet. Calling you soon via Orange SIP server!"
            val inMsg = ChatMessage(username = user.username, contactNumber = contactName, messageText = replyMessage, isSent = false)
            repository.insertChatMessage(inMsg)
        }
    }

    // --- Call Processing ---

    // Option A: Real SIM Calling to any country (calls native Android call routing framework)
    fun startNativeSIMCall(number: String) {
        if (number.trim().isEmpty()) return
        try {
            val callIntent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:${Uri.encode(number)}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(callIntent)
            Toast.makeText(context, "Initiating cellular call via SIM...", Toast.LENGTH_SHORT).show()
            
            // Log it
            val loggedIn = _currentUser.value?.username ?: "Guest"
            viewModelScope.launch {
                repository.insertCallLog(
                    CallLog(
                        username = loggedIn,
                        phoneNumber = number,
                        direction = "Outgoing",
                        durationSeconds = 0,
                        cost = 0.0
                    )
                )
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open dialer: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // Option B: Simulated Real-time VoIP Call (with dynamic balance decrease and timing ticks!)
    fun startVoIPCall(number: String) {
        val user = _currentUser.value
        if (user == null) {
            Toast.makeText(context, "Please login first to place a VoIP call!", Toast.LENGTH_SHORT).show()
            return
        }

        if (number.trim().isEmpty()) {
            Toast.makeText(context, "Enter a valid phone number!", Toast.LENGTH_SHORT).show()
            return
        }

        if (user.balance <= 0.0) {
            Toast.makeText(context, "নির্ধারিত ব্যালেন্স নেই! এডমিন প্যানেল থেকে ব্যালেন্স এড করুন। (No Balance!)", Toast.LENGTH_LONG).show()
            return
        }

        _activeCall.value = ActiveCallState(phoneNumber = number)
        _showCallScreen.value = true
        _showKeypad.value = false

        // Run the call simulation in a separate Coroutine
        callJob?.cancel()
        callJob = viewModelScope.launch {
            // Step 1: Ringing
            delay(2000)
            if (_activeCall.value == null) return@launch
            _activeCall.value = _activeCall.value!!.copy(isConnected = true)

            // Step 2: Running ticker
            while (true) {
                delay(1000)
                val callState = _activeCall.value ?: break
                
                val seconds = callState.secondsElapsed + 1
                val cost = seconds * callRatePerSecond

                // Fetch latest user details to verify balance
                val latestUser = repository.getUserByUsername(user.username) ?: break
                val remainingBalance = latestUser.balance - callRatePerSecond

                if (remainingBalance <= 0.0) {
                    // Force terminate call due to lack of balance
                    repository.updateBalanceByUsername(user.username, 0.0)
                    _currentUser.value = latestUser.copy(balance = 0.0)
                    hangUpvoIPCall("Balance depleted during call.")
                    break
                } else {
                    // Update user balance dynamically in DB and state
                    repository.updateBalanceByUsername(user.username, remainingBalance)
                    _currentUser.value = latestUser.copy(balance = remainingBalance)
                    _activeCall.value = callState.copy(
                        secondsElapsed = seconds,
                        accumulatedCost = cost
                    )
                }
            }
        }
    }

    fun toggleCallMute() {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(isMuted = !current.isMuted)
    }

    fun toggleCallSpeaker() {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(isSpeakerOn = !current.isSpeakerOn)
    }

    fun hangUpvoIPCall(reason: String = "Call ended.") {
        callJob?.cancel()
        val finishedCall = _activeCall.value
        val user = _currentUser.value

        if (finishedCall != null && user != null) {
            viewModelScope.launch {
                // Log the final call details to database
                val duration = finishedCall.secondsElapsed
                val cost = finishedCall.accumulatedCost
                repository.insertCallLog(
                    CallLog(
                        username = user.username,
                        phoneNumber = finishedCall.phoneNumber,
                        direction = "Outgoing",
                        durationSeconds = duration,
                        cost = cost
                    )
                )
                Toast.makeText(context, "$reason Duration: ${duration}s, Cost: $$colorFormatCost", Toast.LENGTH_LONG).show()
            }
        }

        _activeCall.value = null
        _showCallScreen.value = false
    }

    private val colorFormatCost: String
        get() = String.format("%.2f", _activeCall.value?.accumulatedCost ?: 0.0)
}
