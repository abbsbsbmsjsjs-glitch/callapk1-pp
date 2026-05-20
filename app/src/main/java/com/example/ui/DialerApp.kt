package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.zIndex
import com.example.data.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialerApp(viewModel: DialerViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val showCallScreen by viewModel.showCallScreen.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        if (currentUser == null) {
            LoginScreen(viewModel = viewModel)
        } else {
            MainAppContent(viewModel = viewModel)
        }

        // Animated Incoming/Running VoIP Call Screen Overlay
        AnimatedVisibility(
            visible = showCallScreen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.zIndex(10f)
        ) {
            VoIPCallScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun LoginScreen(viewModel: DialerViewModel) {
    val userVal by viewModel.usernameInput.collectAsStateWithLifecycle()
    val passVal by viewModel.passwordInput.collectAsStateWithLifecycle()
    val error by viewModel.authError.collectAsStateWithLifecycle()
    
    var isRegisterMode by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp)
                .testTag("login_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Header Icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Orange Call Logo",
                        modifier = Modifier.size(42.dp),
                        tint = OrangePrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isRegisterMode) "অ্যাকাউন্ট তৈরি করুন" else "Orange Call লগইন",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isRegisterMode) "নিচের ফর্মটি পূরণ করে অ্যাকাউন্ট তৈরি করুন" else "কমিউনিকেশনের জন্য আপনার অ্যাকাউন্ট লগইন করুন",
                    fontSize = 13.sp,
                    color = TextLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )

                // Input fields
                OutlinedTextField(
                    value = userVal,
                    onValueChange = { viewModel.usernameInput.value = it },
                    label = { Text("Username") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = "User icon", tint = OrangePrimary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        focusedLabelColor = OrangePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("username_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = passVal,
                    onValueChange = { viewModel.passwordInput.value = it },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Lock icon", tint = OrangePrimary) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        focusedLabelColor = OrangePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input")
                )

                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error!!,
                        color = Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Left,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (isRegisterMode) {
                            // Quick registration inline
                            scope.launch {
                                if (userVal.trim().isEmpty() || passVal.trim().isEmpty()) {
                                    viewModel.authError.value = "Username and Password required!"
                                    return@launch
                                }
                                val inserted = viewModel.registerUserSelf(userVal.trim(), passVal.trim())
                                if (inserted) {
                                    isRegisterMode = false
                                    viewModel.login()
                                }
                            }
                        } else {
                            viewModel.login()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isRegisterMode) "অ্যাকাউন্ট খুলুন (Register)" else "লগইন করুন (Login)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle register/login link
                Row(
                    modifier = Modifier.clickable {
                        isRegisterMode = !isRegisterMode
                        viewModel.authError.value = null
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRegisterMode) "পূর্বেই অ্যাকাউন্ট খোলা আছে? " else "নতুন অ্যাকাউন্ট প্রয়োজন? ",
                        fontSize = 13.sp,
                        color = TextLight
                    )
                    Text(
                        text = if (isRegisterMode) "লগইন করুন" else "রেজিস্টার করুন",
                        fontSize = 13.sp,
                        color = OrangePrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = LightBg)
                Spacer(modifier = Modifier.height(8.dp))
                
                // Helper credentials note
                Text(
                    text = "ডেমো অ্যাকাউন্টসমূহ:\nইউজার: monir22, পাসওয়ার্ড: 123 (ব্যালেন্স: $15.50)\nঅ্যাডমিন: admin, পাসওয়ার্ড: 123 (অ্যাডমিন প্যানেল)",
                    fontSize = 11.sp,
                    color = TextLight.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun MainAppContent(viewModel: DialerViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val showSideMenu by viewModel.showSideMenu.collectAsStateWithLifecycle()
    val showAdminPanel by viewModel.showAdminPanel.collectAsStateWithLifecycle()
    val showKeypad by viewModel.showKeypad.collectAsStateWithLifecycle()

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightBg)
                .statusBarsPadding()
        ) {
            // Search Top Bar (Matches Screenshot Header)
            SearchTopHeader(
                viewModel = viewModel,
                onMenuClick = { viewModel.toggleSideMenu(true) }
            )

            // Orange Tab Bar Row (Matches Star - History - User - Message icons)
            OrangeTabs(
                selectedTab = currentTab,
                onTabSelected = { viewModel.setTab(it) }
            )

            // Main Contents per Tab selection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (currentTab) {
                    0 -> FavoritesScreen(viewModel = viewModel)
                    1 -> RecentsScreen(viewModel = viewModel)
                    2 -> ContactsScreen(viewModel = viewModel)
                    3 -> ChatScreen(viewModel = viewModel)
                }
            }
        }

        // Float Button Keypad Toggle Centered Bottom (Matches Screenshots Bottom Keypad FAB)
        if (!showKeypad && !showAdminPanel) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                FloatingActionButton(
                    onClick = { viewModel.toggleKeypad(true) },
                    containerColor = OrangePrimary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("keypad_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Dialpad,
                        contentDescription = "Show Keypad",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Side Navigation Drawer overlay (Monir22 Account / Balance / Admin portal trigger)
        AnimatedVisibility(
            visible = showSideMenu,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it })
        ) {
            SideMenuDrawer(
                viewModel = viewModel,
                onClose = { viewModel.toggleSideMenu(false) }
            )
        }

        // Slide-up numeric Orange Keypad Drawer overlay
        AnimatedVisibility(
            visible = showKeypad,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            CustomKeypadOverlay(
                viewModel = viewModel,
                onClose = { viewModel.toggleKeypad(false) }
            )
        }

        // Admin Panel Fullscreen Dialog Modal Custom Screen
        AnimatedVisibility(
            visible = showAdminPanel,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
        ) {
            AdminPanelScreen(
                viewModel = viewModel,
                onClose = { viewModel.toggleAdminPanel(false) }
            )
        }
    }
}

@Composable
fun SearchTopHeader(viewModel: DialerViewModel, onMenuClick: () -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu drawer trigger",
                    tint = TextLight
                )
            }

            Text(
                text = if (searchQuery.isEmpty()) "Search ..." else searchQuery,
                color = if (searchQuery.isEmpty()) TextLight.copy(alpha = 0.6f) else TextDark,
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Show short role badge or Balance bullet
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(OrangePrimary.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable { onMenuClick() }
            ) {
                Text(
                    text = "$${String.format("%.2f", currentUser?.balance ?: 0.0)}",
                    color = OrangePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OrangeTabs(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    // Custom Bar with orange background matching Screenshots
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(OrangePrimary)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tabs = listOf(
            Icons.Default.Star to "Favorites",
            Icons.Default.History to "History",
            Icons.Default.Person to "Contacts",
            Icons.Default.ChatBubble to "Chat"
        )

        tabs.forEachIndexed { index, (icon, label) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onTabSelected(index) },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val active = selectedTab == index
                    val tint = if (active) Color.White else Color.White.copy(alpha = 0.6f)
                    
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    if (active) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.dp)
                                .background(Color.White, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

// --- Screens for each of the tabs ---

@Composable
fun FavoritesScreen(viewModel: DialerViewModel) {
    val permissionGranted by viewModel.contactsPermissionGranted.collectAsStateWithLifecycle()
    val favorites by viewModel.currentFavoriteContacts.collectAsStateWithLifecycle()

    if (!permissionGranted) {
        ContactsPermissionPrompt(
            promptText = "To enable speed dial,\nturn on the Contacts permission.",
            onTurnOn = { viewModel.requestContactsPermission() }
        )
    } else {
        if (favorites.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.StarOutline,
                        contentDescription = "Empty Favorites",
                        tint = TextLight,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No speed dials configuration found.", color = TextLight, fontSize = 14.sp)
                    Text("Go to Contacts and click custom star icons to add here.", color = TextLight.copy(alpha=0.7f), fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("গোপন স্পীড ডায়াল (Favorites)", fontWeight = FontWeight.Bold, color = OrangePrimary, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
                }
                items(favorites) { contact ->
                    ContactListItem(
                        contact = contact,
                        onCall = { viewModel.startVoIPCall(contact.phoneNumber) },
                        onNativeCall = { viewModel.startNativeSIMCall(contact.phoneNumber) },
                        onToggleFavorite = { viewModel.toggleContactFavorite(contact) },
                        onMessage = { viewModel.openChat(contact.name) }
                    )
                }
            }
        }
    }
}

@Composable
fun RecentsScreen(viewModel: DialerViewModel) {
    val logs by viewModel.currentCallLogs.collectAsStateWithLifecycle()

    if (logs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Empty history",
                    tint = TextLight,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("No call history yet", color = TextLight, fontSize = 14.sp)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(logs) { log ->
                CallHistoryItem(
                    log = log,
                    onRedial = { viewModel.startVoIPCall(log.phoneNumber) }
                )
                Divider(color = LightBg.copy(alpha = 0.5f), thickness = 1.dp)
            }
        }
    }
}

@Composable
fun ContactsScreen(viewModel: DialerViewModel) {
    val permissionGranted by viewModel.contactsPermissionGranted.collectAsStateWithLifecycle()
    val contacts by viewModel.currentContacts.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!permissionGranted) {
            ContactsPermissionPrompt(
                promptText = "To see your contacts,\nturn on the Contacts permission.",
                onTurnOn = { viewModel.requestContactsPermission() }
            )
        } else {
            if (contacts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = "No contacts",
                            tint = TextLight,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No contacts saved. Click '+' below to create.", color = TextLight, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(contacts) { contact ->
                        ContactListItem(
                            contact = contact,
                            onCall = { viewModel.startVoIPCall(contact.phoneNumber) },
                            onNativeCall = { viewModel.startNativeSIMCall(contact.phoneNumber) },
                            onToggleFavorite = { viewModel.toggleContactFavorite(contact) },
                            onMessage = { viewModel.openChat(contact.name) },
                            onDelete = { viewModel.deleteContact(contact) }
                        )
                        Divider(color = LightBg)
                    }
                }
            }

            // Standard Add Contact FAB (matches screenshot styles)
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = OrangePrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_contact_fab")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add Contact")
            }
        }

        if (showDialog) {
            AddContactDialog(
                viewModel = viewModel,
                onClose = { showDialog = false }
            )
        }
    }
}

@Composable
fun ChatScreen(viewModel: DialerViewModel) {
    val messages by viewModel.currentChats.collectAsStateWithLifecycle()
    val activeChatContact by viewModel.activeChatContact.collectAsStateWithLifecycle()
    
    // Group active chats by contact number/name to represent conversations list
    val threads = remember(messages) {
        messages.groupBy { it.contactNumber }.map { entry ->
            entry.value.last() // last message of thread
        }.sortedByDescending { it.timestamp }
    }

    var showNewChatDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeChatContact != null) {
            // Immersive chat thread is active -> display conversation window overlay
            ChatConversationWindow(
                viewModel = viewModel,
                onBack = { viewModel.openChat("") } // triggers closing
            )
        } else {
            // Standard list of active chat streams (Screenshot 4 layout)
            if (threads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Empty chat",
                            tint = TextLight,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No conversations.", color = TextLight, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(threads) { lastMsg ->
                        ChatThreadItem(
                            lastMsg = lastMsg,
                            onClick = { viewModel.openChat(lastMsg.contactNumber) }
                        )
                        Divider(color = LightBg)
                    }
                }
            }

            // Message FAB
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                containerColor = OrangePrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("new_message_fab")
            ) {
                Icon(Icons.Default.Message, contentDescription = "New Message")
            }
        }

        if (showNewChatDialog) {
            NewChatDialog(
                viewModel = viewModel,
                onClose = { showNewChatDialog = false }
            )
        }
    }
}

// Contacts Permission simulated element (Screenshot 1 and 3 styles)
@Composable
fun ContactsPermissionPrompt(promptText: String, onTurnOn: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Overlapping Layer icons similar to Zoiper Speeddial screen
            Box(
                modifier = Modifier.size(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.StarRate,
                    contentDescription = null,
                    tint = Color(0xFFE0E0E0),
                    modifier = Modifier
                        .size(60.dp)
                        .offset(x = (-42).dp, y = (-12).dp)
                )

                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = Color(0xFFE0E0E0),
                    modifier = Modifier
                        .size(96.dp)
                        .offset(x = 10.dp, y = (-5).dp)
                )

                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = Color(0xFFE0E0E0),
                    modifier = Modifier
                        .size(54.dp)
                        .offset(x = 46.dp, y = 14.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = promptText,
                fontSize = 15.sp,
                color = TextLight,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Turn on",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = OrangePrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTurnOn() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

// Custom ListItem for Call Logs (Matches Screenshot 2 details)
@Composable
fun CallHistoryItem(log: CallLog, onRedial: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRedial() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val avatarColor = remember(log.phoneNumber) {
            val colors = listOf(Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF2196F3), Color(0xFF4CAF50), Color(0xFFFF9800))
            colors[Math.abs(log.phoneNumber.hashCode()) % colors.size]
        }

        // Left Avatar sphere
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.phoneNumber,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Outgoing vs Incoming vs Missed custom arrow icon (Screenshot 2 styles)
                val arrowIcon = when (log.direction) {
                    "Outgoing" -> Icons.Default.ArrowOutward
                    "Incoming" -> Icons.Default.CallReceived
                    else -> Icons.Default.CallMissed
                }
                val arrowColor = when (log.direction) {
                    "Outgoing" -> OrangePrimary
                    "Incoming" -> StatusGreen
                    else -> Color.Red
                }

                Icon(
                    imageVector = arrowIcon,
                    contentDescription = log.direction,
                    tint = arrowColor,
                    modifier = Modifier.size(14.dp)
                )

                Spacer(modifier = Modifier.width(4.dp))

                val costText = if (log.cost > 0.0) " • Cost: $${String.format("%.2f", log.cost)}" else ""
                Text(
                    text = "Custom, ${getRelativeTimeString(log.timestamp)}$costText",
                    fontSize = 13.sp,
                    color = TextLight
                )
            }
        }

        IconButton(onClick = onRedial) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Place call",
                tint = TextLight
            )
        }
    }
}

// Contacts List item
@Composable
fun ContactListItem(
    contact: Contact,
    onCall: () -> Unit,
    onNativeCall: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMessage: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCall() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val firstLetter = contact.name.firstOrNull()?.uppercase() ?: "?"
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(OrangePrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = firstLetter,
                color = OrangePrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextDark
            )
            Text(
                text = contact.phoneNumber,
                fontSize = 13.sp,
                color = TextLight
            )
        }

        // Action controls (Favorite, SMS, Native Ring, Delete)
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (contact.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                contentDescription = "Favorite",
                tint = if (contact.isFavorite) Color(0xFFFBC02D) else TextLight
            )
        }

        IconButton(onClick = onMessage) {
            Icon(
                imageVector = Icons.Default.Message,
                contentDescription = "Message contact",
                tint = TextLight
            )
        }

        IconButton(onClick = onCall) {
            Icon(
                imageVector = Icons.Default.CellTower,
                contentDescription = "VoIP call",
                tint = OrangePrimary
            )
        }

        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete contact",
                    tint = Color.Red.copy(alpha = 0.7f)
                )
            }
        }
    }
}

// Chat active list rows
@Composable
fun ChatThreadItem(lastMsg: ChatMessage, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(SecondaryOrange),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = lastMsg.contactNumber.firstOrNull()?.uppercase() ?: "?",
                color = OrangePrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lastMsg.contactNumber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextDark
                )
                Text(
                    text = getRelativeTimeString(lastMsg.timestamp),
                    fontSize = 11.sp,
                    color = TextLight
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = lastMsg.messageText,
                fontSize = 13.sp,
                color = TextLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Relative helper time strings for call list logs
fun getRelativeTimeString(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val min = diff / 60000
    val hour = min / 60
    val days = hour / 24

    return when {
        diff < 60000 -> "Just now"
        min < 60 -> "$min minutes ago"
        hour < 24 -> "$hour hours ago"
        days == 1L -> "Yesterday"
        days < 7 -> "$days days ago"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

// --- Drawer Navigation Menu (Screenshot 6 Layout) ---
@Composable
fun SideMenuDrawer(viewModel: DialerViewModel, onClose: () -> Unit) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    
    // Grey/Black semi-transparent background overlay to dim the rest of the screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onClose)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.82f)
                .background(SlateDark)
                .clickable(enabled = false) { } // prevent clicks from closing
                .padding(vertical = 24.dp)
        ) {
            // Top branding status bar matching Zoiper Side Panel
            Text(
                text = "You are using Orange Call Free.",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )

            IconButton(
                    onClick = onClose,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Menu",
                        tint = Color.White
                    )
                }

            Spacer(modifier = Modifier.height(10.dp))

            // User Info Block (resembling the "Monir22@204... - Account is ready")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentUser?.username?.firstOrNull()?.uppercase() ?: "?",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "${currentUser?.username ?: "Unknown"}@orange.sip",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Green Dot status bullet
                        val hasBalance = (currentUser?.balance ?: 0.0) > 0
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (hasBalance) StatusGreen else Color.Red, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasBalance) "Account is ready" else "Account Low Balance",
                            color = if (hasBalance) StatusGreen else Color.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Divider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

            // Current logged balance display card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(16.dp)
            ) {
                Column {
                    Text("অবশিষ্ট ব্যালেন্স (Remaining Balance)", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    Text(
                        text = "$${String.format("%.2f", currentUser?.balance ?: 0.0)} USD",
                        color = OrangePrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text("কল রেট: $0.18/মিনিট বিশ্বের সকল দেশে", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // List of drawer controls matching Zoiper
            val menuItems = listOf(
                Icons.Default.Settings to "Settings",
                Icons.Default.Mic to "Voice Quality Manager",
                Icons.Default.Warning to "System Warnings",
                Icons.Default.CardMembership to "Premium Features",
                Icons.Default.Business to "Enterprise Services"
            )

            Column(modifier = Modifier.weight(1f)) {
                menuItems.forEach { (icon, name) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = name, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(name, color = Color.White, fontSize = 14.sp)
                    }
                }

                // If user is designated Admin, show Admin Panel access button (Bengal instructions)
                if (currentUser?.isAdmin == true) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(OrangePrimary.copy(alpha = 0.25f))
                            .clickable {
                                viewModel.toggleSideMenu(false)
                                viewModel.toggleAdminPanel(true)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = "Admin Area", tint = OrangePrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("এডমিন প্যানেল", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("ইউজার অ্যান্ড ব্যালেন্স যোগ করুন", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Bottom logout area
            Divider(color = Color.White.copy(alpha = 0.1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.logout() }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Logout, contentDescription = "Logout", tint = Color.Red.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.width(16.dp))
                Text("লগ আউট (Logout ${currentUser?.username})", color = Color.Red.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

// --- Custom Numeric Orange Keypad Overlay (Screenshot 5 Style) ---
@Composable
fun CustomKeypadOverlay(viewModel: DialerViewModel, onClose: () -> Unit) {
    val currentInput by viewModel.keypadInput.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClose)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clickable(enabled = false) { } // prevent misclicks closing
                .background(
                    color = OrangePrimary,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Action Row (Backspace icon 'x' right corner context)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(32.dp))
                }

                // Numeric View Monitor Screen
                Text(
                    text = currentInput,
                    color = Color.White,
                    fontSize = if (currentInput.length > 12) 22.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { viewModel.onKeypadBackspace() },
                    modifier = Modifier.testTag("backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Backspace,
                        contentDescription = "Backspace",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4x3 Grid button layout
            val keys = listOf(
                listOf("1" to " ", "2" to "A B C", "3" to "D E F"),
                listOf("4" to "G H I", "5" to "J K L", "6" to "M N O"),
                listOf("7" to "P Q R S", "8" to "T U V", "9" to "W X Y Z"),
                listOf("*" to "", "0" to "+", "#" to "")
            )

            keys.forEach { rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowKeys.forEach { (number, alphabets) ->
                        KeypadButton(
                            numVal = number,
                            subVal = alphabets,
                            onClick = { viewModel.onKeypadPress(number.first()) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dialer Call Ring Button (centered orange-dark bottom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Button 1: SIM call native
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable { viewModel.startNativeSIMCall(currentInput) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CellTower,
                        contentDescription = "Cell SIM call",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(32.dp))

                // Button 2: Primary VoIP Calling action (Decrements DB balance dynamically)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { viewModel.startVoIPCall(currentInput) }
                        .testTag("voip_call_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "VoIP Call Trigger",
                        tint = OrangePrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(32.dp))

                // Clear keypad shortcut
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable { viewModel.clearKeypadInput() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear all",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun KeypadButton(numVal: String, subVal: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = numVal,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            if (subVal.isNotEmpty()) {
                Text(
                    text = subVal,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

// --- VoIP Running/Simulating Call Modal Screen ---
@Composable
fun VoIPCallScreen(viewModel: DialerViewModel) {
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    if (activeCall == null) return

    val numSec = activeCall!!.secondsElapsed
    val formattedDuration = remember(numSec) {
        val mins = numSec / 60
        val secs = numSec % 60
        String.format("%02d:%02d", mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDark)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 48.dp)
        ) {
            // Profile & Contact Header Area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(OrangePrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = OrangePrimary,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = activeCall!!.phoneNumber,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = if (activeCall!!.isConnected) "কনেক্টিং... (Connected)" else "রিং হচ্ছে... (Ringing...)",
                    color = if (activeCall!!.isConnected) StatusGreen else Color.LightGray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Realtime Live Session Tickers
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formattedDuration,
                    color = Color.White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Thin
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Realtime dynamic balance subtract calculations card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Call Cost: ", color = Color.LightGray, fontSize = 13.sp)
                            Text(
                                text = "$${String.format("%.3f", activeCall!!.accumulatedCost)} USD",
                                color = OrangePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            Text("User Balance: ", color = Color.LightGray, fontSize = 12.sp)
                            Text(
                                text = "$${String.format("%.3f", currentUser?.balance ?: 0.0)} USD",
                                color = StatusGreen,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Call Actions Row (Mute, Speaker, Hangup)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute Toggle Button
                    IconButton(
                        onClick = { viewModel.toggleCallMute() },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (activeCall!!.isMuted) Color.White else Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = if (activeCall!!.isMuted) Icons.Default.MicNone else Icons.Default.MicOff,
                            contentDescription = "Mute Toggle",
                            tint = if (activeCall!!.isMuted) SlateDark else Color.White
                        )
                    }

                    // Speaker Volume Toggle Button
                    IconButton(
                        onClick = { viewModel.toggleCallSpeaker() },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (activeCall!!.isSpeakerOn) Color.White else Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = if (activeCall!!.isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                            contentDescription = "Speaker Toggle",
                            tint = if (activeCall!!.isSpeakerOn) SlateDark else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Big Red hang up floating button
                FloatingActionButton(
                    onClick = { viewModel.hangUpvoIPCall("Call ended.") },
                    containerColor = Color.Red,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("hang_up_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Hang Up call",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

// --- Dynamic Dialogue windows ---

@Composable
fun AddContactDialog(viewModel: DialerViewModel, onClose: () -> Unit) {
    val name by viewModel.contactNameInput.collectAsStateWithLifecycle()
    val phone by viewModel.contactPhoneInput.collectAsStateWithLifecycle()
    val email by viewModel.contactEmailInput.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("নতুন কন্টাক্ট সেভ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { viewModel.contactNameInput.value = it },
                    label = { Text("নাম (Name)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary)
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { viewModel.contactPhoneInput.value = it },
                    label = { Text("ফোন নম্বর (Phone)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary)
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { viewModel.contactEmailInput.value = it },
                    label = { Text("ইমেইল (ঐচ্ছিক)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveContact()
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
            ) {
                Text("সেভ করুন (Save)", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("বাতিল (Cancel)", color = TextLight)
            }
        }
    )
}

@Composable
fun NewChatDialog(viewModel: DialerViewModel, onClose: () -> Unit) {
    var queryNum by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("নতুন মেসেজ চ্যাট", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = queryNum,
                onValueChange = { queryNum = it },
                label = { Text("নম্বর বা নাম লিখুন (Number/Name)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary)
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (queryNum.trim().isNotEmpty()) {
                        viewModel.openChat(queryNum.trim())
                    }
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
            ) {
                Text("শুরু করুন (Start)", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onClose) {
                Text("বাতিল (Cancel)", color = TextLight)
            }
        }
    )
}

// Immersive conversations chat screen (Tab 3 detail overlay)
@Composable
fun ChatConversationWindow(viewModel: DialerViewModel, onBack: () -> Unit) {
    val contactName by viewModel.activeChatContact.collectAsStateWithLifecycle()
    val activeChatList by viewModel.currentChatConversation.collectAsStateWithLifecycle()
    val chatText by viewModel.currentChatMessageText.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
    ) {
        // Inner header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(OrangePrimary)
                .statusBarsPadding()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back to list",
                    tint = Color.White
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contactName?.firstOrNull()?.uppercase() ?: "?",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contactName ?: "Conversation",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "SIP Chat is active",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }

            IconButton(onClick = { viewModel.startVoIPCall(contactName ?: "") }) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Start VoIP call",
                    tint = Color.White
                )
            }
        }

        // List of chat balloon feeds
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(LightBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(activeChatList) { msg ->
                val alignEnd = msg.isSent
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (alignEnd) 12.dp else 0.dp,
                            bottomEnd = if (alignEnd) 0.dp else 12.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (alignEnd) OrangePrimary else Color.White
                        ),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = msg.messageText,
                                color = if (alignEnd) Color.White else TextDark,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp)),
                                color = if (alignEnd) Color.White.copy(alpha = 0.6f) else TextLight.copy(alpha = 0.6f),
                                fontSize = 9.sp,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatText,
                onValueChange = { viewModel.currentChatMessageText.value = it },
                placeholder = { Text("মেসেজ লিখুন...", fontSize = 14.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrangePrimary,
                    focusedLabelColor = OrangePrimary
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_text")
            )

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = {
                    viewModel.sendChatMessage()
                    focusManager.clearFocus()
                },
                modifier = Modifier
                    .background(OrangePrimary, CircleShape)
                    .size(46.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// --- Admin Control Panel Screens (Creates Users and Adds Balance dynamically) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(viewModel: DialerViewModel, onClose: () -> Unit) {
    val usersList by viewModel.allUsers.collectAsStateWithLifecycle()

    val newUser by viewModel.adminNewUsername.collectAsStateWithLifecycle()
    val newPass by viewModel.adminNewPassword.collectAsStateWithLifecycle()
    val newIsAdmin by viewModel.adminNewIsAdmin.collectAsStateWithLifecycle()

    val balanceAmount by viewModel.adminBalanceAddAmount.collectAsStateWithLifecycle()

    var activeDepositTarget by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Orange Call অ্যাডমিন প্যানেল", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Close", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OrangePrimary)
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(LightBg)
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Dashboard instructions Bengali
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceBg),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "অ্যাডমিন প্যানেল কন্ট্রোল",
                            fontWeight = FontWeight.Bold,
                            color = OrangePrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "এখানে আপনি নতুন গ্রাহক অ্যাকাউন্ট খুলতে পারবেন এবং অ্যাডমিন ব্যালেন্স ম্যানেজার দ্বারা যেকোনো অ্যাকাউন্টে রিয়েল-টাইম কলিং ব্যালেন্স জমা করতে পারবেন।",
                            fontSize = 13.sp,
                            color = TextLight,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Section 2: Create User Form
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceBg),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "১. নতুন ইউজার রেজিস্টার",
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            fontSize = 15.sp
                        )

                        OutlinedTextField(
                            value = newUser,
                            onValueChange = { viewModel.adminNewUsername.value = it },
                            label = { Text("Username") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = newPass,
                            onValueChange = { viewModel.adminNewPassword.value = it },
                            label = { Text("Password") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = newIsAdmin,
                                onCheckedChange = { viewModel.adminNewIsAdmin.value = it },
                                colors = CheckboxDefaults.colors(checkedColor = OrangePrimary)
                            )
                            Text("Make System Administrator Control Role", color = TextDark, fontSize = 13.sp)
                        }

                        Button(
                            onClick = { viewModel.adminCreateUser() },
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("নতুন অ্যাকাউন্ট তৈরি করুন", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // Section 3: User list with Balance Modification inline forms
            item {
                Text(
                    text = "২. ইউজার লিস্ট ও কল ব্যালান্স ম্যানেজার",
                    fontWeight = FontWeight.Bold,
                    color = TextLight,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(usersList) { user ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (user.isAdmin) OrangeDark else SecondaryOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (user.isAdmin) Icons.Default.Security else Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (user.isAdmin) Color.White else OrangePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = user.username,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TextDark
                                    )
                                    Text(
                                        text = if (user.isAdmin) "roles: Admin" else "roles: Standard",
                                        fontSize = 11.sp,
                                        color = TextLight
                                    )
                                }
                            }

                            // Dynamic balance badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StatusGreen.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$${String.format("%.2f", user.balance)}",
                                    color = StatusGreen,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (activeDepositTarget == user.username) {
                            // Inline deposit expand action
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = balanceAmount,
                                    onValueChange = { viewModel.adminBalanceAddAmount.value = it },
                                    label = { Text("ব্যালেন্স লিখুন ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = OrangePrimary, focusedLabelColor = OrangePrimary),
                                    modifier = Modifier.weight(1f)
                                )

                                Button(
                                    onClick = {
                                        viewModel.adminAddBalance(user.username)
                                        activeDepositTarget = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("জমা (Add)", color = Color.White)
                                }

                                TextButton(onClick = { activeDepositTarget = null }) {
                                    Text("বাতিল", color = TextLight)
                                }
                            }
                        } else {
                            // Trigger deposit expansion
                            Button(
                                onClick = {
                                    activeDepositTarget = user.username
                                    viewModel.adminBalanceAddAmount.value = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AddCard, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ব্যালেন্স রিচার্জ করুন (Add balance)", color = OrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
