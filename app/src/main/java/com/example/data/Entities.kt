package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val password: String,
    val balance: Double = 0.0,
    val isAdmin: Boolean = false
)

@Entity(tableName = "call_logs")
data class CallLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String, // Associated user
    val phoneNumber: String,
    val direction: String, // "Incoming", "Outgoing", "Missed"
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0,
    val cost: Double = 0.0
)

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String, // Owner user
    val name: String,
    val phoneNumber: String,
    val email: String = "",
    val isFavorite: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String, // Sender or associated account
    val contactNumber: String,
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSent: Boolean = true // true: Outgoing, false: Incoming (simulated responder)
)
