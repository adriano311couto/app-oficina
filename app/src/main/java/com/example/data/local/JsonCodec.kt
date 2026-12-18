package com.example.data.local

import com.example.data.model.ChecklistItem
import com.example.data.model.ChecklistState
import com.example.data.model.DamageMarker
import com.example.data.model.DamageType
import com.example.data.model.DefaultChecklistTemplates
import org.json.JSONArray
import org.json.JSONObject

object JsonCodec {
  fun encodeChecklist(items: List<ChecklistItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
      arr.put(
        JSONObject()
          .put("id", item.id)
          .put("label", item.label)
          .put("category", item.category)
          .put("state", item.state.name)
          .put("note", item.note)
      )
    }
    return arr.toString()
  }

  fun decodeChecklist(json: String): List<ChecklistItem> {
    if (json.isBlank() || json == "[]") return DefaultChecklistTemplates.createDefault()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val stateName = obj.optString("state", ChecklistState.NA.name)
          val state = runCatching { ChecklistState.valueOf(stateName) }.getOrDefault(ChecklistState.NA)
          add(
            ChecklistItem(
              id = obj.optString("id", "item_$i"),
              label = obj.optString("label", "Item"),
              category = obj.optString("category", "Geral"),
              state = state,
              note = obj.optString("note", "")
            )
          )
        }
      }.ifEmpty { DefaultChecklistTemplates.createDefault() }
    }.getOrDefault(DefaultChecklistTemplates.createDefault())
  }

  fun encodeDamages(items: List<DamageMarker>): String {
    val arr = JSONArray()
    items.forEach { d ->
      arr.put(
        JSONObject()
          .put("id", d.id)
          .put("x", d.xFraction.toDouble())
          .put("y", d.yFraction.toDouble())
          .put("zone", d.zoneLabel)
          .put("type", d.type.name)
          .put("note", d.note)
      )
    }
    return arr.toString()
  }

  fun decodeDamages(json: String): List<DamageMarker> {
    if (json.isBlank() || json == "[]") return emptyList()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val type = runCatching { DamageType.valueOf(obj.optString("type")) }.getOrDefault(DamageType.RISCO)
          add(
            DamageMarker(
              id = obj.optString("id", "dmg_$i"),
              xFraction = obj.optDouble("x", 0.5).toFloat(),
              yFraction = obj.optDouble("y", 0.5).toFloat(),
              zoneLabel = obj.optString("zone", "Carroceria"),
              type = type,
              note = obj.optString("note", "")
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeStringList(items: List<String>): String {
    val arr = JSONArray()
    items.forEach { arr.put(it) }
    return arr.toString()
  }

  fun decodeStringList(json: String): List<String> {
    if (json.isBlank() || json == "[]") return emptyList()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) add(arr.getString(i))
      }
    }.getOrDefault(emptyList())
  }

  fun buildBackupJson(
    settings: WorkshopSettingsEntity,
    customers: List<CustomerEntity>,
    vehicles: List<VehicleEntity>,
    mechanics: List<MechanicEntity>,
    parts: List<PartEntity>,
    orders: List<ServiceOrderEntity>,
    orderItems: List<ServiceOrderItemEntity>,
    transactions: List<FinancialTransactionEntity>,
    appointments: List<AppointmentEntity>,
    workshop: WorkshopEntity? = null,
    users: List<UserEntity> = emptyList()
  ): String {
    val root = JSONObject()
    root.put("app", "AutoGest Multi-Oficinas")
    root.put("exportedAt", System.currentTimeMillis())
    if (workshop != null) {
      root.put(
        "workshop",
        JSONObject()
          .put("id", workshop.id)
          .put("tradeName", workshop.tradeName)
          .put("plan", workshop.plan)
          .put("active", workshop.active)
      )
    }
    if (users.isNotEmpty()) {
      root.put(
        "employees",
        JSONArray().apply {
          users.forEach {
            put(
              JSONObject()
                .put("id", it.id)
                .put("fullName", it.fullName)
                .put("username", it.username)
                .put("role", it.role)
                .put("active", it.active)
            )
          }
        }
      )
    }
    root.put(
      "settings",
      JSONObject()
        .put("tradeName", settings.tradeName)
        .put("legalName", settings.legalName)
        .put("cnpj", settings.cnpj)
        .put("address", settings.address)
        .put("phone", settings.phone)
        .put("defaultLaborRate", settings.defaultLaborRate)
        .put("defaultWarrantyDays", settings.defaultWarrantyDays)
        .put("defaultWarrantyText", settings.defaultWarrantyText)
    )
    root.put(
      "customers",
      JSONArray().apply {
        customers.forEach {
          put(
            JSONObject()
              .put("id", it.id)
              .put("isCompany", it.isCompany)
              .put("name", it.name)
              .put("document", it.document)
              .put("phone", it.phone)
              .put("email", it.email)
          )
        }
      }
    )
    root.put(
      "vehicles",
      JSONArray().apply {
        vehicles.forEach {
          put(
            JSONObject()
              .put("id", it.id)
              .put("customerId", it.customerId)
              .put("plate", it.plate)
              .put("brand", it.brand)
              .put("model", it.model)
              .put("year", it.year)
              .put("currentKm", it.currentKm)
          )
        }
      }
    )
    root.put(
      "mechanics",
      JSONArray().apply {
        mechanics.forEach {
          put(
            JSONObject()
              .put("id", it.id)
              .put("name", it.name)
              .put("cpf", it.cpf)
              .put("phone", it.phone)
              .put("specialty", it.specialty)
              .put("commissionPercent", it.commissionPercent)
              .put("hourlyRate", it.hourlyRate)
              .put("active", it.active)
          )
        }
      }
    )
    root.put(
      "parts",
      JSONArray().apply {
        parts.forEach {
          put(
            JSONObject()
              .put("sku", it.sku)
              .put("name", it.name)
              .put("category", it.category)
              .put("costPrice", it.costPrice)
              .put("salePrice", it.salePrice)
              .put("currentStock", it.currentStock)
              .put("minStock", it.minStock)
          )
        }
      }
    )
    root.put(
      "serviceOrders",
      JSONArray().apply {
        orders.forEach {
          put(
            JSONObject()
              .put("orderNumber", it.orderNumber)
              .put("customerId", it.customerId)
              .put("vehicleId", it.vehicleId)
              .put("mechanicId", it.mechanicId ?: JSONObject.NULL)
              .put("status", it.status)
              .put("entryKm", it.entryKm)
              .put("customerComplaint", it.customerComplaint)
              .put("technicalDiagnosis", it.technicalDiagnosis)
              .put("totalItems", orderItems.count { item -> item.orderId == it.id })
          )
        }
      }
    )
    root.put(
      "transactions",
      JSONArray().apply {
        transactions.forEach {
          put(
            JSONObject()
              .put("type", it.type)
              .put("category", it.category)
              .put("description", it.description)
              .put("amount", it.amount)
              .put("paymentMethod", it.paymentMethod)
              .put("status", it.status)
          )
        }
      }
    )
    root.put(
      "appointments",
      JSONArray().apply {
        appointments.forEach {
          put(
            JSONObject()
              .put("serviceType", it.serviceType)
              .put("dateTime", it.dateTime)
              .put("status", it.status)
              .put("notes", it.notes)
          )
        }
      }
    )
    return root.toString(2)
  }
}
