package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    WorkshopEntity::class,
    UserEntity::class,
    CustomerEntity::class,
    VehicleEntity::class,
    PartEntity::class,
    StockMovementEntity::class,
    MechanicEntity::class,
    ServiceOrderEntity::class,
    ServiceOrderItemEntity::class,
    FinancialTransactionEntity::class,
    AppointmentEntity::class,
    WorkshopSettingsEntity::class,
    RescueOrderEntity::class,
    TeamEntity::class,
    ApprovalRequestEntity::class,
    AuditLogEntity::class
  ],
  version = 8,
  exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun workshopDao(): WorkshopDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `mechanics` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `cpf` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `specialty` TEXT NOT NULL,
            `commissionPercent` REAL NOT NULL,
            `hourlyRate` REAL NOT NULL,
            `active` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL("ALTER TABLE `service_orders` ADD COLUMN `mechanicId` INTEGER")
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `workshops` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `tradeName` TEXT NOT NULL,
            `legalName` TEXT NOT NULL,
            `cnpj` TEXT NOT NULL,
            `address` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `email` TEXT NOT NULL,
            `logoUri` TEXT NOT NULL,
            `plan` TEXT NOT NULL,
            `active` INTEGER NOT NULL,
            `defaultLaborRate` REAL NOT NULL,
            `defaultWarrantyDays` INTEGER NOT NULL,
            `defaultWarrantyText` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `users` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `workshopId` INTEGER,
            `fullName` TEXT NOT NULL,
            `username` TEXT NOT NULL,
            `email` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `role` TEXT NOT NULL,
            `passwordSalt` TEXT NOT NULL,
            `passwordHash` TEXT NOT NULL,
            `active` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        val scopedTables = listOf(
          "customers",
          "vehicles",
          "parts",
          "stock_movements",
          "mechanics",
          "service_orders",
          "service_order_items",
          "financial_transactions",
          "appointments"
        )
        scopedTables.forEach { table ->
          db.execSQL("ALTER TABLE `$table` ADD COLUMN `workshopId` INTEGER NOT NULL DEFAULT 1")
        }
        db.execSQL("ALTER TABLE `workshop_settings` ADD COLUMN `lastLoggedUserId` INTEGER")
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `monthlyFee` REAL NOT NULL DEFAULT 80.0")
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `subscriptionDueDate` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `lastRenewedAt` INTEGER NOT NULL DEFAULT 0")
      }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `rescue_orders` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `workshopId` INTEGER NOT NULL DEFAULT 1,
            `rescueNumber` INTEGER NOT NULL,
            `customerName` TEXT NOT NULL,
            `customerPhone` TEXT NOT NULL,
            `vehicleInfo` TEXT NOT NULL,
            `location` TEXT NOT NULL,
            `reportedDefect` TEXT NOT NULL,
            `kmOneWay` REAL NOT NULL,
            `roundTrip` INTEGER NOT NULL,
            `kmRate` REAL NOT NULL,
            `partsUsedJson` TEXT NOT NULL,
            `laborCost` REAL NOT NULL,
            `status` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Non-destructive additive columns for existing production tables
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `isHeadquarters` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `cpf` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `employeeCode` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `jobTitle` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `teamId` INTEGER")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `mustChangePassword` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `sessionVersion` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `maxDiscountPercent` REAL NOT NULL DEFAULT 5.0")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `canViewFinancials` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `permissionsJson` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `users` ADD COLUMN `lastLoginAt` INTEGER")
        db.execSQL("ALTER TABLE `stock_movements` ADD COLUMN `performedByName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `workshop_settings` ADD COLUMN `lastLoggedSessionVersion` INTEGER NOT NULL DEFAULT 1")

        // New enterprise governance tables
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `teams` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `workshopId` INTEGER NOT NULL DEFAULT 1,
            `name` TEXT NOT NULL,
            `sector` TEXT NOT NULL,
            `leaderUserId` INTEGER,
            `baysLabel` TEXT NOT NULL,
            `active` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `approval_requests` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `workshopId` INTEGER NOT NULL DEFAULT 1,
            `type` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `requestedByUserId` INTEGER,
            `requestedByName` TEXT NOT NULL,
            `relatedOrderId` INTEGER,
            `requestedValue` REAL NOT NULL,
            `status` TEXT NOT NULL,
            `reviewedByUserId` INTEGER,
            `reviewedByName` TEXT NOT NULL,
            `reviewNote` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `reviewedAt` INTEGER
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `audit_logs` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `workshopId` INTEGER,
            `actorUserId` INTEGER,
            `actorName` TEXT NOT NULL,
            `actorRole` TEXT NOT NULL,
            `action` TEXT NOT NULL,
            `module` TEXT NOT NULL,
            `targetLabel` TEXT NOT NULL,
            `details` TEXT NOT NULL,
            `deviceInfo` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Non-destructive additive columns for 7-day Trial & Subscription Blocking
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `subscriptionStatus` TEXT NOT NULL DEFAULT 'ATIVO'")
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `trialStartDate` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `termsAcceptedAt` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workshops` ADD COLUMN `everActivatedContract` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `workshop_settings` ADD COLUMN `lastKnownServerTimeMs` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workshop_settings` ADD COLUMN `lastKnownElapsedRealtimeMs` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workshop_settings` ADD COLUMN `platformAdminWhatsapp` TEXT NOT NULL DEFAULT '5511987654321'")
      }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Non-destructive indexes matching @Entity(indices = [...]) defaults
        val indexStatements = listOf(
          "CREATE INDEX IF NOT EXISTS `index_users_workshopId` ON `users` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_users_teamId` ON `users` (`teamId`)",
          "CREATE INDEX IF NOT EXISTS `index_users_username` ON `users` (`username`)",
          "CREATE INDEX IF NOT EXISTS `index_customers_workshopId` ON `customers` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_vehicles_workshopId` ON `vehicles` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_vehicles_customerId` ON `vehicles` (`customerId`)",
          "CREATE INDEX IF NOT EXISTS `index_parts_workshopId` ON `parts` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_stock_movements_workshopId` ON `stock_movements` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_stock_movements_partId` ON `stock_movements` (`partId`)",
          "CREATE INDEX IF NOT EXISTS `index_stock_movements_serviceOrderId` ON `stock_movements` (`serviceOrderId`)",
          "CREATE INDEX IF NOT EXISTS `index_mechanics_workshopId` ON `mechanics` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_orders_workshopId` ON `service_orders` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_orders_customerId` ON `service_orders` (`customerId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_orders_vehicleId` ON `service_orders` (`vehicleId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_orders_mechanicId` ON `service_orders` (`mechanicId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_order_items_workshopId` ON `service_order_items` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_order_items_orderId` ON `service_order_items` (`orderId`)",
          "CREATE INDEX IF NOT EXISTS `index_service_order_items_partId` ON `service_order_items` (`partId`)",
          "CREATE INDEX IF NOT EXISTS `index_financial_transactions_workshopId` ON `financial_transactions` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_financial_transactions_serviceOrderId` ON `financial_transactions` (`serviceOrderId`)",
          "CREATE INDEX IF NOT EXISTS `index_appointments_workshopId` ON `appointments` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_appointments_customerId` ON `appointments` (`customerId`)",
          "CREATE INDEX IF NOT EXISTS `index_appointments_vehicleId` ON `appointments` (`vehicleId`)",
          "CREATE INDEX IF NOT EXISTS `index_rescue_orders_workshopId` ON `rescue_orders` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_teams_workshopId` ON `teams` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_approval_requests_workshopId` ON `approval_requests` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_approval_requests_relatedOrderId` ON `approval_requests` (`relatedOrderId`)",
          "CREATE INDEX IF NOT EXISTS `index_audit_logs_workshopId` ON `audit_logs` (`workshopId`)",
          "CREATE INDEX IF NOT EXISTS `index_audit_logs_timestamp` ON `audit_logs` (`timestamp`)"
        )
        indexStatements.forEach { db.execSQL(it) }
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "autogest_workshop.db"
        )
          .addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8
          )
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
