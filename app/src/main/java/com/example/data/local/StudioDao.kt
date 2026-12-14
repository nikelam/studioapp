package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Booking
import com.example.data.model.ClientRecord
import com.example.data.model.EquipmentItem
import com.example.data.model.FinanceTransaction
import com.example.data.model.StudioRoom
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {

    // --- Bookings ---
    @Query("SELECT * FROM bookings ORDER BY createdAt DESC")
    fun observeBookings(): Flow<List<Booking>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking)

    @Update
    suspend fun updateBooking(booking: Booking)

    @Query("UPDATE bookings SET status = :status, updatedAt = :updatedAt WHERE id = :bookingId")
    suspend fun updateBookingStatus(bookingId: String, status: String, updatedAt: Long)

    @Query("DELETE FROM bookings WHERE id = :bookingId")
    suspend fun deleteBookingById(bookingId: String)

    // --- Rooms ---
    @Query("SELECT * FROM rooms ORDER BY name COLLATE NOCASE ASC")
    fun observeRooms(): Flow<List<StudioRoom>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: StudioRoom)

    @Update
    suspend fun updateRoom(room: StudioRoom)

    @Query("UPDATE rooms SET status = :status, updatedAt = :updatedAt WHERE id = :roomId")
    suspend fun updateRoomStatus(roomId: String, status: String, updatedAt: Long)

    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun deleteRoomById(roomId: String)

    // --- Equipment ---
    @Query("SELECT * FROM equipment ORDER BY name COLLATE NOCASE ASC")
    fun observeEquipment(): Flow<List<EquipmentItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(item: EquipmentItem)

    @Update
    suspend fun updateEquipment(item: EquipmentItem)

    @Query("UPDATE equipment SET status = :status, updatedAt = :updatedAt WHERE id = :equipmentId")
    suspend fun updateEquipmentStatus(equipmentId: String, status: String, updatedAt: Long)

    @Query("DELETE FROM equipment WHERE id = :equipmentId")
    suspend fun deleteEquipmentById(equipmentId: String)

    // --- Clients ---
    @Query("SELECT * FROM clients ORDER BY name COLLATE NOCASE ASC")
    fun observeClients(): Flow<List<ClientRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientRecord)

    @Update
    suspend fun updateClient(client: ClientRecord)

    @Query("DELETE FROM clients WHERE id = :clientId")
    suspend fun deleteClientById(clientId: String)

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<FinanceTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: FinanceTransaction)

    @Update
    suspend fun updateTransaction(transaction: FinanceTransaction)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: String)
}
