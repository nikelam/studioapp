package com.example.data.repository

import android.content.Context
import com.example.data.local.StudioDao
import com.example.data.local.StudioDatabase
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.ClientRecord
import com.example.data.model.ClientTier
import com.example.data.model.EquipmentCategory
import com.example.data.model.EquipmentItem
import com.example.data.model.EquipmentStatus
import com.example.data.model.FinanceTransaction
import com.example.data.model.PaymentStatus
import com.example.data.model.RoomCategory
import com.example.data.model.RoomStatus
import com.example.data.model.ServiceType
import com.example.data.model.StudioRoom
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class StudioRepository(
    private val dao: StudioDao
) {
    constructor(context: Context) : this(
        StudioDatabase.getInstance(context).studioDao()
    )

    fun observeBookings(): Flow<List<Booking>> = dao.observeBookings()

    fun observeRooms(): Flow<List<StudioRoom>> = dao.observeRooms()

    fun observeEquipment(): Flow<List<EquipmentItem>> = dao.observeEquipment()

    fun observeClients(): Flow<List<ClientRecord>> = dao.observeClients()

    fun observeTransactions(): Flow<List<FinanceTransaction>> = dao.observeTransactions()

    // --- BOOKINGS ---

    suspend fun createBooking(booking: Booking): Result<Unit> = runSafe {
        val validated = validateAndSanitizeBooking(
            booking = booking,
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis()
        )
        dao.insertBooking(validated)
    }

    suspend fun updateBooking(booking: Booking): Result<Unit> = runSafe {
        require(booking.id.isNotBlank()) { "Thiếu mã lịch hẹn để cập nhật." }
        val now = System.currentTimeMillis()
        val validated = validateAndSanitizeBooking(
            booking = booking,
            id = booking.id,
            createdAt = booking.createdAt.takeIf { it > 0L } ?: now
        ).copy(updatedAt = now)
        dao.updateBooking(validated)
    }

    suspend fun updateBookingStatus(bookingId: String, status: BookingStatus): Result<Unit> = runSafe {
        require(bookingId.isNotBlank()) { "Mã lịch hẹn không hợp lệ." }
        dao.updateBookingStatus(bookingId, status.value, System.currentTimeMillis())
    }

    suspend fun deleteBooking(bookingId: String): Result<Unit> = runSafe {
        require(bookingId.isNotBlank()) { "Thiếu mã lịch hẹn để xoá." }
        dao.deleteBookingById(bookingId)
    }

    private fun validateAndSanitizeBooking(
        booking: Booking,
        id: String,
        createdAt: Long
    ): Booking {
        val title = booking.title.trim()
        val clientName = booking.clientName.trim()
        val roomName = booking.roomName.trim()
        val dateText = booking.dateText.trim()
        val timeSlot = booking.timeSlot.trim()
        require(title.length in 1..100) { "Tên lịch hẹn phải từ 1–100 ký tự." }
        require(clientName.length in 1..80) { "Tên khách hàng phải từ 1–80 ký tự." }
        require(roomName.length in 1..80) { "Tên phòng studio phải từ 1–80 ký tự." }
        require(dateText.length in 1..20) { "Ngày hẹn không hợp lệ." }
        require(timeSlot.length in 1..30) { "Khung giờ không hợp lệ." }
        require(booking.totalAmount in 0L..10_000_000_000L) { "Tổng chi phí không hợp lệ." }
        require(booking.depositAmount in 0L..booking.totalAmount) { "Tiền cọc không được vượt quá tổng chi phí." }

        val now = System.currentTimeMillis()
        return booking.copy(
            id = id,
            title = title,
            clientName = clientName,
            clientPhone = booking.clientPhone.trim().take(30),
            roomName = roomName,
            serviceType = ServiceType.fromRaw(booking.serviceType).value,
            dateText = dateText,
            timeSlot = timeSlot,
            paymentStatus = PaymentStatus.fromRaw(booking.paymentStatus).value,
            status = BookingStatus.fromRaw(booking.status).value,
            notes = booking.notes.trim().take(500),
            createdAt = createdAt,
            updatedAt = now
        )
    }

    // --- ROOMS ---

    suspend fun createRoom(room: StudioRoom): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.insertRoom(validateAndSanitizeRoom(room, UUID.randomUUID().toString(), now, now))
    }

    suspend fun updateRoom(room: StudioRoom): Result<Unit> = runSafe {
        require(room.id.isNotBlank()) { "Thiếu mã phòng." }
        val now = System.currentTimeMillis()
        dao.updateRoom(
            validateAndSanitizeRoom(
                room = room,
                id = room.id,
                createdAt = room.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun updateRoomStatus(roomId: String, status: RoomStatus): Result<Unit> = runSafe {
        require(roomId.isNotBlank()) { "Mã phòng không hợp lệ." }
        dao.updateRoomStatus(roomId, status.value, System.currentTimeMillis())
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> = runSafe {
        require(roomId.isNotBlank()) { "Thiếu mã phòng để xoá." }
        dao.deleteRoomById(roomId)
    }

    private fun validateAndSanitizeRoom(
        room: StudioRoom,
        id: String,
        createdAt: Long,
        updatedAt: Long
    ): StudioRoom {
        val name = room.name.trim()
        require(name.length in 1..80) { "Tên phòng phải từ 1–80 ký tự." }
        require(room.hourlyRate in 0L..1_000_000_000L) { "Giá thuê/giờ không hợp lệ." }
        require(room.areaSqm in 0L..10_000L) { "Diện tích phòng không hợp lệ." }
        val cleanAmenities = room.amenities.map { it.trim() }.filter { it.isNotEmpty() }.take(10)

        return room.copy(
            id = id,
            name = name,
            category = RoomCategory.fromRaw(room.category).value,
            status = RoomStatus.fromRaw(room.status).value,
            amenities = cleanAmenities,
            notes = room.notes.trim().take(500),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    // --- EQUIPMENT ---

    suspend fun createEquipment(item: EquipmentItem): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.insertEquipment(validateAndSanitizeEquipment(item, UUID.randomUUID().toString(), now, now))
    }

    suspend fun updateEquipment(item: EquipmentItem): Result<Unit> = runSafe {
        require(item.id.isNotBlank()) { "Thiếu mã thiết bị." }
        val now = System.currentTimeMillis()
        dao.updateEquipment(
            validateAndSanitizeEquipment(
                item = item,
                id = item.id,
                createdAt = item.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun updateEquipmentStatus(equipmentId: String, status: EquipmentStatus): Result<Unit> = runSafe {
        require(equipmentId.isNotBlank()) { "Mã thiết bị không hợp lệ." }
        dao.updateEquipmentStatus(equipmentId, status.value, System.currentTimeMillis())
    }

    suspend fun deleteEquipment(equipmentId: String): Result<Unit> = runSafe {
        require(equipmentId.isNotBlank()) { "Thiếu mã thiết bị để xoá." }
        dao.deleteEquipmentById(equipmentId)
    }

    private fun validateAndSanitizeEquipment(
        item: EquipmentItem,
        id: String,
        createdAt: Long,
        updatedAt: Long
    ): EquipmentItem {
        val name = item.name.trim()
        require(name.length in 1..80) { "Tên thiết bị phải từ 1–80 ký tự." }
        require(item.dailyRate in 0L..1_000_000_000L) { "Giá thuê thiết bị không hợp lệ." }
        require(item.quantity in 1L..1_000L) { "Số lượng phải từ 1 đến 1000." }

        return item.copy(
            id = id,
            name = name,
            category = EquipmentCategory.fromRaw(item.category).value,
            serialCode = item.serialCode.trim().take(40),
            status = EquipmentStatus.fromRaw(item.status).value,
            notes = item.notes.trim().take(500),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    // --- CLIENTS ---

    suspend fun createClient(client: ClientRecord): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.insertClient(validateAndSanitizeClient(client, UUID.randomUUID().toString(), now, now))
    }

    suspend fun updateClient(client: ClientRecord): Result<Unit> = runSafe {
        require(client.id.isNotBlank()) { "Thiếu mã khách hàng." }
        val now = System.currentTimeMillis()
        dao.updateClient(
            validateAndSanitizeClient(
                client = client,
                id = client.id,
                createdAt = client.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteClient(clientId: String): Result<Unit> = runSafe {
        require(clientId.isNotBlank()) { "Thiếu mã khách hàng để xoá." }
        dao.deleteClientById(clientId)
    }

    private fun validateAndSanitizeClient(
        client: ClientRecord,
        id: String,
        createdAt: Long,
        updatedAt: Long
    ): ClientRecord {
        val name = client.name.trim()
        require(name.length in 1..80) { "Tên khách hàng phải từ 1–80 ký tự." }

        return client.copy(
            id = id,
            name = name,
            phone = client.phone.trim().take(30),
            email = client.email.trim().take(120),
            tier = ClientTier.fromRaw(client.tier).value,
            notes = client.notes.trim().take(500),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    // --- TRANSACTIONS ---

    suspend fun createTransaction(transaction: FinanceTransaction): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.insertTransaction(
            validateAndSanitizeTransaction(
                transaction = transaction,
                id = UUID.randomUUID().toString(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateTransaction(transaction: FinanceTransaction): Result<Unit> = runSafe {
        require(transaction.id.isNotBlank()) { "Thiếu mã giao dịch." }
        val now = System.currentTimeMillis()
        dao.updateTransaction(
            validateAndSanitizeTransaction(
                transaction = transaction,
                id = transaction.id,
                createdAt = transaction.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> = runSafe {
        require(transactionId.isNotBlank()) { "Thiếu mã giao dịch để xoá." }
        dao.deleteTransactionById(transactionId)
    }

    private fun validateAndSanitizeTransaction(
        transaction: FinanceTransaction,
        id: String,
        createdAt: Long,
        updatedAt: Long
    ): FinanceTransaction {
        val title = transaction.title.trim()
        val dateText = transaction.dateText.trim()
        require(title.length in 1..100) { "Nội dung thu chi phải từ 1–100 ký tự." }
        require(transaction.amount in 1L..10_000_000_000L) { "Số tiền phải lớn hơn 0." }
        require(dateText.length in 1..20) { "Ngày giao dịch không hợp lệ." }

        return transaction.copy(
            id = id,
            title = title,
            type = TransactionType.fromRaw(transaction.type).value,
            category = TransactionCategory.fromRaw(transaction.category).value,
            dateText = dateText,
            notes = transaction.notes.trim().take(500),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private inline fun runSafe(block: () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
