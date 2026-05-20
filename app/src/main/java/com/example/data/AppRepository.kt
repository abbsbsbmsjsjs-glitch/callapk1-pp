package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AppRepository(private val dao: AppDao) {

    val allUsers: Flow<List<User>> = dao.getAllUsersFlow()

    fun getCallLogs(username: String): Flow<List<CallLog>> = dao.getCallLogsByUser(username)
    fun getContacts(username: String): Flow<List<Contact>> = dao.getContactsByUser(username)
    fun getFavoriteContacts(username: String): Flow<List<Contact>> = dao.getFavoriteContactsByUser(username)
    fun getChatMessages(username: String): Flow<List<ChatMessage>> = dao.getChatMessagesByUser(username)
    fun getConversation(username: String, contactNumber: String): Flow<List<ChatMessage>> = 
        dao.getConversationFlow(username, contactNumber)

    suspend fun getUserByUsername(username: String): User? = withContext(Dispatchers.IO) {
        dao.getUserByUsername(username)
    }

    suspend fun insertUser(user: User): Long = withContext(Dispatchers.IO) {
        try {
            dao.insertUser(user)
        } catch (e: Exception) {
            -1L
        }
    }

    suspend fun updateUser(user: User) = withContext(Dispatchers.IO) {
        dao.updateUser(user)
    }

    suspend fun updateBalanceByUsername(username: String, newBalance: Double) = withContext(Dispatchers.IO) {
        dao.updateUserBalance(username, newBalance)
    }

    suspend fun deleteUser(user: User) = withContext(Dispatchers.IO) {
        dao.deleteUser(user)
    }

    suspend fun insertCallLog(callLog: CallLog) = withContext(Dispatchers.IO) {
        dao.insertCallLog(callLog)
    }

    suspend fun insertContact(contact: Contact) = withContext(Dispatchers.IO) {
        dao.insertContact(contact)
    }

    suspend fun deleteContact(contact: Contact) = withContext(Dispatchers.IO) {
        dao.deleteContact(contact)
    }

    suspend fun insertChatMessage(message: ChatMessage) = withContext(Dispatchers.IO) {
        dao.insertChatMessage(message)
    }

    // Prepopulate database with sample user accounts and screenshot-matching call logs
    suspend fun ensurePrepopulatedData() = withContext(Dispatchers.IO) {
        val users = dao.getAllUsers()
        if (users.isEmpty()) {
            // 1. Create users
            val adminUser = User(username = "admin", password = "123", balance = 100.0, isAdmin = true)
            val monirUser = User(username = "monir22", password = "123", balance = 15.50, isAdmin = false)
            
            dao.insertUser(adminUser)
            dao.insertUser(monirUser)

            // 2. Add realistic call logs for 'monir22' to match Screenshot 2
            val sampleLogs = listOf(
                CallLog(username = "monir22", phoneNumber = "+573228541239", direction = "Outgoing", timestamp = System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000L, durationSeconds = 124, cost = 0.25),
                CallLog(username = "monir22", phoneNumber = "+573228541238", direction = "Outgoing", timestamp = System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000L - 100000L, durationSeconds = 48, cost = 0.10),
                CallLog(username = "monir22", phoneNumber = "+573228541230", direction = "Incoming", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L, durationSeconds = 300, cost = 0.0),
                CallLog(username = "monir22", phoneNumber = "+573228541231", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 320000L, durationSeconds = 15, cost = 0.05),
                CallLog(username = "monir22", phoneNumber = "+573228541228", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 1200000L, durationSeconds = 0, cost = 0.0), // Missed
                CallLog(username = "monir22", phoneNumber = "+573228541233", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 1500000L, durationSeconds = 85, cost = 0.18),
                CallLog(username = "monir22", phoneNumber = "+573228541232", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 1800000L, durationSeconds = 110, cost = 0.22),
                CallLog(username = "monir22", phoneNumber = "+573228541231", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 2500000L, durationSeconds = 202, cost = 0.40),
                CallLog(username = "monir22", phoneNumber = "+573228541228", direction = "Outgoing", timestamp = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000L - 3400000L, durationSeconds = 54, cost = 0.11)
            )
            for (log in sampleLogs) {
                dao.insertCallLog(log)
            }

            // 3. Add realistic contacts for 'monir22'
            val sampleContacts = listOf(
                Contact(username = "monir22", name = "Mom", phoneNumber = "+8801712345678", email = "mom@family.com", isFavorite = true),
                Contact(username = "monir22", name = "Sajib", phoneNumber = "+573228541239", email = "sajib@work.com", isFavorite = true),
                Contact(username = "monir22", name = "Al-Amin VoIP", phoneNumber = "+573228541238", email = "alamin@voip.net", isFavorite = false),
                Contact(username = "monir22", name = "Zoiper Office", phoneNumber = "+18005550199", email = "support@zoiper.com", isFavorite = false)
            )
            for (c in sampleContacts) {
                dao.insertContact(c)
            }

            // 4. Add realistic chats for 'monir22'
            val sampleChats = listOf(
                ChatMessage(username = "monir22", contactNumber = "Sajib", messageText = "Hi Monir, did you check the VoIP balance?", timestamp = System.currentTimeMillis() - 1 * 60 * 60 * 1000L, isSent = false),
                ChatMessage(username = "monir22", contactNumber = "Sajib", messageText = "Yes, I loaded $15.50 into my account.", timestamp = System.currentTimeMillis() - 45 * 60 * 1000L, isSent = true),
                ChatMessage(username = "monir22", contactNumber = "+573228541238", messageText = "Call me back when you are ready.", timestamp = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L, isSent = false)
            )
            for (chat in sampleChats) {
                dao.insertChatMessage(chat)
            }
        }
    }
}
