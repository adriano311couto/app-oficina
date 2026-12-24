package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workshops")
data class WorkshopEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val tradeName: String,
  val legalName: String = "",
  val cnpj: String = "",
  val address: String = "",
  val phone: String = "",
  val email: String = "",
  val logoUri: String = "",
  val plan: String = "Profissional", // Básico, Profissional, Enterprise
  val active: Boolean = true,
  val defaultLaborRate: Double = 160.0,
  val defaultWarrantyDays: Int = 90,
  val defaultWarrantyText: String =
    "Garantia legal de 90 dias para mão de obra e peças fornecidas pela oficina, conforme Art. 26 do CDC. Não cobre desgaste natural ou mau uso.",
  val monthlyFee: Double = 80.0,
  val subscriptionDueDate: Long = System.currentTimeMillis() + 30L * 86_400_000L,
  val lastRenewedAt: Long = System.currentTimeMillis(),
  val createdAt: Long = System.currentTimeMillis(),
  val isHeadquarters: Boolean = false,
  val subscriptionStatus: String = "ATIVO", // TRIAL | ATIVO | BLOQUEADO | CANCELADO
  val trialStartDate: Long = 0L,
  val termsAcceptedAt: Long = 0L,
  val everActivatedContract: Boolean = true
) {
  fun parsedSubscriptionStatus(): com.example.data.model.SubscriptionStatus =
    com.example.data.model.SubscriptionStatus.fromRaw(subscriptionStatus)

  fun isTrial(): Boolean = subscriptionStatus == com.example.data.model.SubscriptionStatus.TRIAL.name

  fun isBlockedOrCanceled(): Boolean =
    subscriptionStatus == com.example.data.model.SubscriptionStatus.BLOQUEADO.name ||
      subscriptionStatus == com.example.data.model.SubscriptionStatus.CANCELADO.name

  fun isTrialExpiredContext(): Boolean = trialStartDate > 0L && !everActivatedContract

  fun hoursUntilDue(now: Long = System.currentTimeMillis()): Long {
    val diff = subscriptionDueDate - now
    val hourMs = 3_600_000L
    return if (diff >= 0L) (diff + hourMs - 1L) / hourMs else diff / hourMs
  }

  fun daysUntilDue(now: Long = System.currentTimeMillis()): Long {
    val diff = subscriptionDueDate - now
    val dayMs = 86_400_000L
    return if (diff >= 0L) {
      (diff + dayMs - 1L) / dayMs
    } else {
      diff / dayMs
    }
  }

  fun isSubscriptionExpired(now: Long = System.currentTimeMillis()): Boolean =
    subscriptionDueDate > 0L && now > subscriptionDueDate

  fun isExpiringWithin48h(now: Long = System.currentTimeMillis()): Boolean {
    if (isBlockedOrCanceled()) return false
    val hours = hoursUntilDue(now)
    return hours in 0L..48L
  }

  fun invoiceCode(): String = "FAT-${id.toString().padStart(4, '0')}"

  fun subscriptionStatusLabel(now: Long = System.currentTimeMillis()): String {
    if (subscriptionStatus == com.example.data.model.SubscriptionStatus.CANCELADO.name) return "Cancelado"
    if (subscriptionStatus == com.example.data.model.SubscriptionStatus.BLOQUEADO.name) {
      return if (isTrialExpiredContext()) "Teste expirado" else "Bloqueado"
    }
    val days = daysUntilDue(now)
    val hours = hoursUntilDue(now)
    return when {
      isSubscriptionExpired(now) -> if (days < 0) "Vencida há ${-days} dia(s)" else "Vencida hoje"
      hours <= 48L -> if (hours <= 24L) "Expira em ${hours.coerceAtLeast(1)}h" else "Expira em $days dias"
      days == 0L -> "Vence hoje"
      days == 1L -> "Vence amanhã"
      else -> if (isTrial()) "Teste: $days dias" else "Vence em $days dias"
    }
  }

  fun toSettingsProjection(themeMode: String = "SYSTEM"): WorkshopSettingsEntity =
    WorkshopSettingsEntity(
      id = 1,
      tradeName = tradeName,
      legalName = legalName,
      cnpj = cnpj,
      address = address,
      phone = phone,
      logoUri = logoUri,
      defaultLaborRate = defaultLaborRate,
      defaultWarrantyDays = defaultWarrantyDays,
      defaultWarrantyText = defaultWarrantyText,
      themeMode = themeMode,
      seededOnce = true
    )
}

@Entity(
  tableName = "users",
  indices = [
    Index("workshopId"),
    Index("teamId"),
    Index("username")
  ]
)
data class UserEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long? = null, // null apenas para SUPER_ADMIN
  val fullName: String,
  val username: String, // armazenado em lowercase sem espaços
  val email: String = "",
  val phone: String = "",
  val role: String, // UserRole name
  val passwordSalt: String,
  val passwordHash: String,
  val active: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
  val cpf: String = "",
  val employeeCode: String = "",
  val jobTitle: String = "",
  val teamId: Long? = null,
  val mustChangePassword: Boolean = false,
  val sessionVersion: Int = 1,
  val maxDiscountPercent: Double = 5.0,
  val canViewFinancials: Boolean = true,
  val permissionsJson: String = "",
  val lastLoginAt: Long? = null
)

@Entity(
  tableName = "customers",
  indices = [Index("workshopId")]
)
data class CustomerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val isCompany: Boolean = false,
  val name: String,
  val document: String, // CPF ou CNPJ
  val phone: String,
  val email: String = "",
  val address: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "vehicles",
  indices = [Index("workshopId"), Index("customerId")]
)
data class VehicleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val customerId: Long,
  val plate: String,
  val brand: String,
  val model: String,
  val year: String,
  val color: String,
  val fuelType: String,
  val chassis: String = "",
  val renavam: String = "",
  val currentKm: Int = 0,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "parts",
  indices = [Index("workshopId")]
)
data class PartEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val sku: String,
  val name: String,
  val category: String,
  val brandApplication: String,
  val unit: String = "UN",
  val costPrice: Double,
  val salePrice: Double,
  val currentStock: Double,
  val minStock: Double,
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "stock_movements",
  indices = [Index("workshopId"), Index("partId"), Index("serviceOrderId")]
)
data class StockMovementEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val partId: Long,
  val moveType: String, // StockMoveType name
  val quantity: Double,
  val note: String = "",
  val serviceOrderId: Long? = null,
  val timestamp: Long = System.currentTimeMillis(),
  val performedByName: String = ""
)

@Entity(
  tableName = "mechanics",
  indices = [Index("workshopId")]
)
data class MechanicEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val name: String,
  val cpf: String = "",
  val phone: String,
  val specialty: String = "Revisão Geral",
  val commissionPercent: Double = 30.0,
  val hourlyRate: Double = 0.0,
  val active: Boolean = true,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "service_orders",
  indices = [Index("workshopId"), Index("customerId"), Index("vehicleId"), Index("mechanicId")]
)
data class ServiceOrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val orderNumber: Int,
  val customerId: Long,
  val vehicleId: Long,
  val mechanicId: Long? = null,
  val status: String, // OsStatus name
  val entryKm: Int = 0,
  val fuelLevelPercent: Int = 50,
  val entryDate: Long = System.currentTimeMillis(),
  val estimatedDelivery: Long = System.currentTimeMillis() + 86_400_000L,
  val customerComplaint: String = "",
  val technicalDiagnosis: String = "",
  val checklistJson: String = "[]",
  val damagesJson: String = "[]",
  val photoUrisJson: String = "[]",
  val generalDiscount: Double = 0.0,
  val notes: String = "",
  val warrantyDays: Int = 90,
  val warrantyText: String = "",
  val excludeClientPartWarranty: Boolean = true,
  val stockDeducted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "service_order_items",
  indices = [Index("workshopId"), Index("orderId"), Index("partId")]
)
data class ServiceOrderItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val orderId: Long,
  val itemType: String, // OsItemType name (SERVICO / PECA)
  val partId: Long? = null,
  val suppliedByCustomer: Boolean = false,
  val description: String,
  val quantity: Double = 1.0,
  val unitPrice: Double = 0.0,
  val discount: Double = 0.0
) {
  val subtotal: Double
    get() = ((quantity * unitPrice) - discount).coerceAtLeast(0.0)
}

@Entity(
  tableName = "financial_transactions",
  indices = [Index("workshopId"), Index("serviceOrderId")]
)
data class FinancialTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val type: String, // TransactionType name
  val category: String,
  val description: String,
  val amount: Double,
  val paymentMethod: String, // PaymentMethod name
  val status: String, // TransactionStatus name
  val serviceOrderId: Long? = null,
  val dueDate: Long = System.currentTimeMillis(),
  val paidDate: Long? = null,
  val timestamp: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "appointments",
  indices = [Index("workshopId"), Index("customerId"), Index("vehicleId")]
)
data class AppointmentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val customerId: Long? = null,
  val vehicleId: Long? = null,
  val customerNameFallback: String = "",
  val vehicleDescFallback: String = "",
  val serviceType: String,
  val dateTime: Long,
  val status: String, // AppointmentStatus name
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workshop_settings")
data class WorkshopSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val tradeName: String = "AutoGest Centro Automotivo",
  val legalName: String = "AutoGest Serviços Mecânicos Ltda",
  val cnpj: String = "42.815.930/0001-64",
  val address: String = "Av. dos Bandeirantes, 1450 - São Paulo/SP",
  val phone: String = "(11) 98765-4321",
  val logoUri: String = "",
  val defaultLaborRate: Double = 160.0,
  val defaultWarrantyDays: Int = 90,
  val defaultWarrantyText: String =
    "Garantia legal de 90 dias para mão de obra e peças fornecidas pela oficina, conforme Art. 26 do CDC. Não cobre desgaste natural ou mau uso.",
  val themeMode: String = "SYSTEM", // ThemeMode name
  val seededOnce: Boolean = true,
  val lastLoggedUserId: Long? = null,
  val lastLoggedSessionVersion: Int = 1,
  val lastKnownServerTimeMs: Long = 0L,
  val lastKnownElapsedRealtimeMs: Long = 0L,
  val platformAdminWhatsapp: String = "5511987654321"
)

data class ServiceOrderFull(
  val order: ServiceOrderEntity,
  val customer: CustomerEntity?,
  val vehicle: VehicleEntity?,
  val mechanic: MechanicEntity? = null,
  val items: List<ServiceOrderItemEntity>
) {
  val itemsSubtotal: Double get() = items.sumOf { it.subtotal }
  val total: Double get() = (itemsSubtotal - order.generalDiscount).coerceAtLeast(0.0)
  val laborTotal: Double get() = items.filter { it.itemType == "SERVICO" }.sumOf { it.subtotal }
  val partsTotal: Double get() = items.filter { it.itemType == "PECA" }.sumOf { it.subtotal }
  val mechanicCommission: Double
    get() = mechanic?.let { laborTotal * (it.commissionPercent.coerceIn(0.0, 100.0) / 100.0) } ?: 0.0
}

enum class RescueOrderStatus(val label: String, val shortLabel: String) {
  ABERTA("Aberta / Aguardando", "Aberta"),
  EM_ATENDIMENTO("Em Atendimento", "Em Campo"),
  CONCLUIDA("Concluída", "Concluída"),
  CANCELADA("Cancelada", "Cancelada")
}

data class RescuePartItem(
  val description: String,
  val quantity: Double = 1.0,
  val unitPrice: Double = 0.0
) {
  val subtotal: Double
    get() = (quantity * unitPrice).coerceAtLeast(0.0)
}

object RescuePartCodec {
  fun encode(items: List<RescuePartItem>): String {
    val arr = org.json.JSONArray()
    items.forEach { item ->
      val obj = org.json.JSONObject().apply {
        put("description", item.description.trim())
        put("quantity", item.quantity)
        put("unitPrice", item.unitPrice)
      }
      arr.put(obj)
    }
    return arr.toString()
  }

  fun decode(raw: String): List<RescuePartItem> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = org.json.JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val desc = obj.optString("description").trim()
          if (desc.isBlank()) continue
          add(
            RescuePartItem(
              description = desc,
              quantity = obj.optDouble("quantity", 1.0).coerceAtLeast(0.0),
              unitPrice = obj.optDouble("unitPrice", 0.0).coerceAtLeast(0.0)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

@Entity(
  tableName = "rescue_orders",
  indices = [Index("workshopId")]
)
data class RescueOrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val rescueNumber: Int = 101,
  val customerName: String,
  val customerPhone: String = "",
  val vehicleInfo: String = "",
  val location: String = "",
  val reportedDefect: String,
  val kmOneWay: Double = 0.0,
  val roundTrip: Boolean = true,
  val kmRate: Double = 0.0,
  val partsUsedJson: String = "[]",
  val laborCost: Double = 0.0,
  val status: String = RescueOrderStatus.ABERTA.name,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
) {
  val parts: List<RescuePartItem>
    get() = RescuePartCodec.decode(partsUsedJson)

  val oneWayCost: Double
    get() = (kmOneWay * kmRate).coerceAtLeast(0.0)

  val returnKm: Double
    get() = if (roundTrip) kmOneWay else 0.0

  val returnCost: Double
    get() = if (roundTrip) oneWayCost else 0.0

  val totalKm: Double
    get() = (kmOneWay + returnKm).coerceAtLeast(0.0)

  val displacementTotal: Double
    get() = (totalKm * kmRate).coerceAtLeast(0.0)

  val partsTotal: Double
    get() = parts.sumOf { it.subtotal }

  val grandTotal: Double
    get() = displacementTotal + partsTotal + laborCost.coerceAtLeast(0.0)
}

@Entity(
  tableName = "teams",
  indices = [Index("workshopId")]
)
data class TeamEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val name: String,
  val sector: String = "Mecânica Geral",
  val leaderUserId: Long? = null,
  val baysLabel: String = "",
  val active: Boolean = true,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "approval_requests",
  indices = [Index("workshopId"), Index("relatedOrderId")]
)
data class ApprovalRequestEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long = 1L,
  val type: String, // ApprovalType name
  val title: String,
  val description: String = "",
  val requestedByUserId: Long? = null,
  val requestedByName: String = "",
  val relatedOrderId: Long? = null,
  val requestedValue: Double = 0.0,
  val status: String = "PENDENTE", // ApprovalStatus name
  val reviewedByUserId: Long? = null,
  val reviewedByName: String = "",
  val reviewNote: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val reviewedAt: Long? = null
)

@Entity(
  tableName = "audit_logs",
  indices = [Index("workshopId"), Index("timestamp")]
)
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val workshopId: Long? = null,
  val actorUserId: Long? = null,
  val actorName: String,
  val actorRole: String,
  val action: String,
  val module: String,
  val targetLabel: String = "",
  val details: String = "",
  val deviceInfo: String = "",
  val timestamp: Long = System.currentTimeMillis()
)
