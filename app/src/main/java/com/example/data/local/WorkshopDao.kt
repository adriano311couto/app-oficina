package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkshopDao {
  // Workshops (Multi-Tenant)
  @Query("SELECT * FROM workshops ORDER BY tradeName COLLATE NOCASE ASC")
  fun observeWorkshops(): Flow<List<WorkshopEntity>>

  @Query("SELECT * FROM workshops ORDER BY tradeName COLLATE NOCASE ASC")
  suspend fun getWorkshopsSnapshot(): List<WorkshopEntity>

  @Query("SELECT * FROM workshops WHERE id = :id LIMIT 1")
  suspend fun getWorkshopById(id: Long): WorkshopEntity?

  @Query("SELECT * FROM workshops WHERE id = :id LIMIT 1")
  fun observeWorkshopById(id: Long): Flow<WorkshopEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWorkshop(workshop: WorkshopEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertWorkshopIgnore(workshop: WorkshopEntity): Long

  @Update
  suspend fun updateWorkshop(workshop: WorkshopEntity)

  @Delete
  suspend fun deleteWorkshop(workshop: WorkshopEntity)

  // Users / Employees (Auth & RBAC)
  @Query("SELECT * FROM users ORDER BY fullName COLLATE NOCASE ASC")
  fun observeUsers(): Flow<List<UserEntity>>

  @Query("SELECT * FROM users ORDER BY fullName COLLATE NOCASE ASC")
  suspend fun getUsersSnapshot(): List<UserEntity>

  @Query("SELECT * FROM users WHERE workshopId = :workshopId ORDER BY fullName COLLATE NOCASE ASC")
  fun observeUsersByWorkshop(workshopId: Long): Flow<List<UserEntity>>

  @Query("SELECT * FROM users WHERE workshopId = :workshopId")
  suspend fun getUsersByWorkshopSnapshot(workshopId: Long): List<UserEntity>

  @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
  suspend fun getUserByUsername(username: String): UserEntity?

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  suspend fun getUserById(id: Long): UserEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUser(user: UserEntity): Long

  @Update
  suspend fun updateUser(user: UserEntity)

  @Delete
  suspend fun deleteUser(user: UserEntity)

  @Query("DELETE FROM users WHERE workshopId = :workshopId")
  suspend fun deleteUsersByWorkshop(workshopId: Long)

  // Customers
  @Query("SELECT * FROM customers WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  fun observeCustomersByWorkshop(workshopId: Long): Flow<List<CustomerEntity>>

  @Query("SELECT * FROM customers WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  suspend fun getCustomersByWorkshop(workshopId: Long): List<CustomerEntity>

  @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
  fun observeAllCustomers(): Flow<List<CustomerEntity>>

  @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
  suspend fun getCustomersSnapshot(): List<CustomerEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomer(customer: CustomerEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCustomerIgnore(customer: CustomerEntity): Long

  @Update
  suspend fun updateCustomer(customer: CustomerEntity)

  @Delete
  suspend fun deleteCustomer(customer: CustomerEntity)

  @Query("DELETE FROM customers WHERE workshopId = :workshopId")
  suspend fun clearCustomersByWorkshop(workshopId: Long)

  // Vehicles
  @Query("SELECT * FROM vehicles WHERE workshopId = :workshopId ORDER BY plate ASC")
  fun observeVehiclesByWorkshop(workshopId: Long): Flow<List<VehicleEntity>>

  @Query("SELECT * FROM vehicles WHERE workshopId = :workshopId ORDER BY plate ASC")
  suspend fun getVehiclesByWorkshop(workshopId: Long): List<VehicleEntity>

  @Query("SELECT * FROM vehicles ORDER BY plate ASC")
  fun observeAllVehicles(): Flow<List<VehicleEntity>>

  @Query("SELECT * FROM vehicles ORDER BY plate ASC")
  suspend fun getVehiclesSnapshot(): List<VehicleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVehicle(vehicle: VehicleEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertVehicleIgnore(vehicle: VehicleEntity): Long

  @Update
  suspend fun updateVehicle(vehicle: VehicleEntity)

  @Delete
  suspend fun deleteVehicle(vehicle: VehicleEntity)

  @Query("DELETE FROM vehicles WHERE customerId = :customerId")
  suspend fun deleteVehiclesForCustomer(customerId: Long)

  @Query("DELETE FROM vehicles WHERE workshopId = :workshopId")
  suspend fun clearVehiclesByWorkshop(workshopId: Long)

  // Parts
  @Query("SELECT * FROM parts WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  fun observePartsByWorkshop(workshopId: Long): Flow<List<PartEntity>>

  @Query("SELECT * FROM parts WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  suspend fun getPartsByWorkshop(workshopId: Long): List<PartEntity>

  @Query("SELECT * FROM parts ORDER BY name COLLATE NOCASE ASC")
  fun observeAllParts(): Flow<List<PartEntity>>

  @Query("SELECT * FROM parts WHERE id = :id LIMIT 1")
  suspend fun getPartById(id: Long): PartEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPart(part: PartEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertPartIgnore(part: PartEntity): Long

  @Update
  suspend fun updatePart(part: PartEntity)

  @Delete
  suspend fun deletePart(part: PartEntity)

  @Query("DELETE FROM parts WHERE workshopId = :workshopId")
  suspend fun clearPartsByWorkshop(workshopId: Long)

  // Stock Movements
  @Query("SELECT * FROM stock_movements WHERE workshopId = :workshopId ORDER BY timestamp DESC")
  fun observeStockMovementsByWorkshop(workshopId: Long): Flow<List<StockMovementEntity>>

  @Query("SELECT * FROM stock_movements WHERE workshopId = :workshopId ORDER BY timestamp DESC")
  suspend fun getStockMovementsByWorkshop(workshopId: Long): List<StockMovementEntity>

  @Query("SELECT * FROM stock_movements ORDER BY timestamp DESC")
  fun observeAllStockMovements(): Flow<List<StockMovementEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStockMovement(movement: StockMovementEntity): Long

  @Query("DELETE FROM stock_movements WHERE workshopId = :workshopId")
  suspend fun clearStockMovementsByWorkshop(workshopId: Long)

  // Mechanics
  @Query("SELECT * FROM mechanics WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  fun observeMechanicsByWorkshop(workshopId: Long): Flow<List<MechanicEntity>>

  @Query("SELECT * FROM mechanics WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  suspend fun getMechanicsByWorkshop(workshopId: Long): List<MechanicEntity>

  @Query("SELECT * FROM mechanics ORDER BY name COLLATE NOCASE ASC")
  fun observeAllMechanics(): Flow<List<MechanicEntity>>

  @Query("SELECT * FROM mechanics ORDER BY name COLLATE NOCASE ASC")
  suspend fun getMechanicsSnapshot(): List<MechanicEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMechanic(mechanic: MechanicEntity): Long

  @Update
  suspend fun updateMechanic(mechanic: MechanicEntity)

  @Delete
  suspend fun deleteMechanic(mechanic: MechanicEntity)

  @Query("DELETE FROM mechanics WHERE workshopId = :workshopId")
  suspend fun clearMechanicsByWorkshop(workshopId: Long)

  // Service Orders
  @Query("SELECT * FROM service_orders WHERE workshopId = :workshopId ORDER BY updatedAt DESC")
  fun observeServiceOrdersByWorkshop(workshopId: Long): Flow<List<ServiceOrderEntity>>

  @Query("SELECT * FROM service_orders ORDER BY updatedAt DESC")
  fun observeAllServiceOrders(): Flow<List<ServiceOrderEntity>>

  @Query("SELECT * FROM service_orders WHERE workshopId = :workshopId ORDER BY updatedAt DESC")
  suspend fun getServiceOrdersByWorkshop(workshopId: Long): List<ServiceOrderEntity>

  @Query("SELECT * FROM service_orders ORDER BY updatedAt DESC")
  suspend fun getServiceOrdersSnapshot(): List<ServiceOrderEntity>

  @Query("SELECT MAX(orderNumber) FROM service_orders WHERE workshopId = :workshopId")
  suspend fun getMaxOrderNumber(workshopId: Long): Int?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServiceOrder(order: ServiceOrderEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertServiceOrderIgnore(order: ServiceOrderEntity): Long

  @Update
  suspend fun updateServiceOrder(order: ServiceOrderEntity)

  @Query("UPDATE service_orders SET photoUrisJson = :photoUrisJson, updatedAt = :updatedAt WHERE id = :orderId")
  suspend fun updateServiceOrderPhotos(orderId: Long, photoUrisJson: String, updatedAt: Long)

  @Delete
  suspend fun deleteServiceOrder(order: ServiceOrderEntity)

  @Query("DELETE FROM service_orders WHERE workshopId = :workshopId")
  suspend fun clearServiceOrdersByWorkshop(workshopId: Long)

  // Service Order Items
  @Query("SELECT * FROM service_order_items WHERE workshopId = :workshopId ORDER BY id ASC")
  fun observeServiceOrderItemsByWorkshop(workshopId: Long): Flow<List<ServiceOrderItemEntity>>

  @Query("SELECT * FROM service_order_items ORDER BY id ASC")
  fun observeAllServiceOrderItems(): Flow<List<ServiceOrderItemEntity>>

  @Query("SELECT * FROM service_order_items WHERE orderId = :orderId ORDER BY id ASC")
  suspend fun getItemsForOrder(orderId: Long): List<ServiceOrderItemEntity>

  @Query("SELECT * FROM service_order_items WHERE workshopId = :workshopId ORDER BY id ASC")
  suspend fun getServiceOrderItemsByWorkshop(workshopId: Long): List<ServiceOrderItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertServiceOrderItems(items: List<ServiceOrderItemEntity>)

  @Query("DELETE FROM service_order_items WHERE orderId = :orderId")
  suspend fun deleteItemsForOrder(orderId: Long)

  @Query("DELETE FROM service_order_items WHERE workshopId = :workshopId")
  suspend fun clearServiceOrderItemsByWorkshop(workshopId: Long)

  // Financial Transactions
  @Query("SELECT * FROM financial_transactions WHERE workshopId = :workshopId ORDER BY dueDate DESC, timestamp DESC")
  fun observeTransactionsByWorkshop(workshopId: Long): Flow<List<FinancialTransactionEntity>>

  @Query("SELECT * FROM financial_transactions ORDER BY dueDate DESC, timestamp DESC")
  fun observeAllTransactions(): Flow<List<FinancialTransactionEntity>>

  @Query("SELECT * FROM financial_transactions WHERE workshopId = :workshopId ORDER BY dueDate DESC, timestamp DESC")
  suspend fun getTransactionsByWorkshop(workshopId: Long): List<FinancialTransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(tx: FinancialTransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertTransactionIgnore(tx: FinancialTransactionEntity): Long

  @Update
  suspend fun updateTransaction(tx: FinancialTransactionEntity)

  @Delete
  suspend fun deleteTransaction(tx: FinancialTransactionEntity)

  @Query("DELETE FROM financial_transactions WHERE workshopId = :workshopId")
  suspend fun clearTransactionsByWorkshop(workshopId: Long)

  // Appointments
  @Query("SELECT * FROM appointments WHERE workshopId = :workshopId ORDER BY dateTime ASC")
  fun observeAppointmentsByWorkshop(workshopId: Long): Flow<List<AppointmentEntity>>

  @Query("SELECT * FROM appointments WHERE workshopId = :workshopId ORDER BY dateTime ASC")
  suspend fun getAppointmentsByWorkshop(workshopId: Long): List<AppointmentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAppointment(appointment: AppointmentEntity): Long

  @Update
  suspend fun updateAppointment(appointment: AppointmentEntity)

  @Delete
  suspend fun deleteAppointment(appointment: AppointmentEntity)

  @Query("DELETE FROM appointments WHERE workshopId = :workshopId")
  suspend fun clearAppointmentsByWorkshop(workshopId: Long)

  // Global app preferences (themeMode, lastLoggedUserId)
  @Query("SELECT * FROM workshop_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<WorkshopSettingsEntity?>

  @Query("SELECT * FROM workshop_settings WHERE id = 1 LIMIT 1")
  suspend fun getSettings(): WorkshopSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveSettings(settings: WorkshopSettingsEntity)

  // Rescue Orders (OS de Socorro)
  @Query("SELECT * FROM rescue_orders WHERE workshopId = :workshopId ORDER BY updatedAt DESC")
  fun observeRescueOrdersByWorkshop(workshopId: Long): Flow<List<RescueOrderEntity>>

  @Query("SELECT MAX(rescueNumber) FROM rescue_orders WHERE workshopId = :workshopId")
  suspend fun getMaxRescueNumber(workshopId: Long): Int?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRescueOrder(order: RescueOrderEntity): Long

  @Update
  suspend fun updateRescueOrder(order: RescueOrderEntity)

  @Delete
  suspend fun deleteRescueOrder(order: RescueOrderEntity)

  @Query("DELETE FROM rescue_orders WHERE workshopId = :workshopId")
  suspend fun clearRescueOrdersByWorkshop(workshopId: Long)

  // Teams / Sectors
  @Query("SELECT * FROM teams ORDER BY name COLLATE NOCASE ASC")
  fun observeAllTeams(): Flow<List<TeamEntity>>

  @Query("SELECT * FROM teams WHERE workshopId = :workshopId ORDER BY name COLLATE NOCASE ASC")
  fun observeTeamsByWorkshop(workshopId: Long): Flow<List<TeamEntity>>

  @Query("SELECT * FROM teams")
  suspend fun getTeamsSnapshot(): List<TeamEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTeam(team: TeamEntity): Long

  @Update
  suspend fun updateTeam(team: TeamEntity)

  @Delete
  suspend fun deleteTeam(team: TeamEntity)

  // Approval Requests
  @Query("SELECT * FROM approval_requests ORDER BY CASE WHEN status = 'PENDENTE' THEN 0 ELSE 1 END, createdAt DESC")
  fun observeAllApprovalRequests(): Flow<List<ApprovalRequestEntity>>

  @Query("SELECT * FROM approval_requests")
  suspend fun getApprovalRequestsSnapshot(): List<ApprovalRequestEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertApprovalRequest(request: ApprovalRequestEntity): Long

  @Update
  suspend fun updateApprovalRequest(request: ApprovalRequestEntity)

  // Immutable Audit Logs (append-only: NO update or delete methods)
  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 500")
  fun observeAuditLogs(): Flow<List<AuditLogEntity>>

  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
  suspend fun getAuditLogsSnapshot(): List<AuditLogEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAuditLog(log: AuditLogEntity): Long
}

