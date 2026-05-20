package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- User Queries ---
    @Query("SELECT * FROM users ORDER BY username ASC")
    fun getAllUsersFlow(): Flow<List<User>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsers(): List<User>

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)

    @Query("UPDATE users SET balance = :newBalance WHERE username = :username")
    suspend fun updateUserBalance(username: String, newBalance: Double)

    @Delete
    suspend fun deleteUser(user: User)


    // --- Call Log Queries ---
    @Query("SELECT * FROM call_logs WHERE username = :username ORDER BY timestamp DESC")
    fun getCallLogsByUser(username: String): Flow<List<CallLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(callLog: CallLog)

    @Query("DELETE FROM call_logs WHERE id = :id")
    suspend fun deleteCallLogById(id: Int)


    // --- Contact Queries ---
    @Query("SELECT * FROM contacts WHERE username = :username ORDER BY name ASC")
    fun getContactsByUser(username: String): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE username = :username AND isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteContactsByUser(username: String): Flow<List<Contact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact)

    @Update
    suspend fun updateContact(contact: Contact)

    @Delete
    suspend fun deleteContact(contact: Contact)


    // --- Chat Queries ---
    @Query("SELECT * FROM chat_messages WHERE username = :username ORDER BY timestamp ASC")
    fun getChatMessagesByUser(username: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages WHERE username = :username AND contactNumber = :contactNumber ORDER BY timestamp ASC")
    fun getConversationFlow(username: String, contactNumber: String): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)
}
