package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.osStatusColor
import com.example.ui.components.MercosulPlateBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SteelBlue
import com.example.util.Formatters

@Composable
fun CustomerMasterListItem(
  customer: CustomerEntity,
  vehicleCount: Int,
  ordersCount: Int,
  selected: Boolean,
  onClick: () -> Unit
) {
  val accent = if (customer.isCompany) SteelBlue else MaterialTheme.colorScheme.primary
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("customer_master_item_${customer.id}")
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        modifier = Modifier.size(40.dp)
      ) {
        Icon(
          imageVector = if (customer.isCompany) Icons.Filled.Business else Icons.Filled.Person,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.padding(9.dp)
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = customer.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          StatusPill(label = if (customer.isCompany) "PJ" else "PF", color = accent)
        }
        Text(
          text = Formatters.formatPhone(customer.phone),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "$vehicleCount veículo(s) • $ordersCount OS",
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
fun CustomerDetailPane(
  customer: CustomerEntity,
  vehicles: List<VehicleEntity>,
  serviceOrders: List<ServiceOrderFull>,
  isDark: Boolean,
  onWhatsAppReport: () -> Unit,
  onEditCustomer: () -> Unit,
  onDeleteCustomer: () -> Unit,
  onAddVehicle: () -> Unit,
  onEditVehicle: (VehicleEntity) -> Unit,
  onDeleteVehicle: (VehicleEntity) -> Unit,
  onOpenOrder: (Long) -> Unit,
  onOpenVehicleReport: () -> Unit
) {
  val accent = if (customer.isCompany) SteelBlue else MaterialTheme.colorScheme.primary
  val custOrders = remember(serviceOrders, customer.id) {
    serviceOrders.filter { it.order.customerId == customer.id }.sortedByDescending { it.order.entryDate }
  }
  val totalSpent = remember(custOrders) {
    custOrders.sumOf { it.total }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item(key = "detail_header") {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = accent.copy(alpha = 0.14f),
              modifier = Modifier.size(52.dp)
            ) {
              Icon(
                imageVector = if (customer.isCompany) Icons.Filled.Business else Icons.Filled.Person,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.padding(13.dp)
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = customer.name,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false)
                )
                StatusPill(label = if (customer.isCompany) "Empresa (PJ)" else "Pessoa Física (PF)", color = accent)
              }
              if (customer.document.isNotBlank()) {
                Text(
                  text = Formatters.formatDocument(customer.document),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.weight(1f)
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text("Veículos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${vehicles.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
              }
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.weight(1f)
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text("Ordens de Serviço", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${custOrders.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
              }
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = EmeraldOk.copy(alpha = 0.10f),
              modifier = Modifier.weight(1.3f)
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text("Histórico Total", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                Text(Formatters.brl(totalSpent), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = EmeraldOk)
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CustomerInfoRow(Icons.Filled.Phone, Formatters.formatPhone(customer.phone))
            if (customer.email.isNotBlank()) CustomerInfoRow(Icons.Filled.Email, customer.email)
            if (customer.address.isNotBlank()) CustomerInfoRow(Icons.Filled.LocationOn, customer.address)
            if (customer.notes.isNotBlank()) CustomerInfoRow(Icons.Filled.Notes, customer.notes)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = onWhatsAppReport,
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Relatório WA", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
              onClick = onEditCustomer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(48.dp)
            ) {
              Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Editar")
            }
            IconButton(onClick = onDeleteCustomer) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir cliente", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }

    item(key = "vehicles_section_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Veículos (${vehicles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (vehicles.isNotEmpty()) {
            TextButton(onClick = onOpenVehicleReport) {
              Text("Resumo WA", color = EmeraldOk)
            }
          }
          OutlinedButton(onClick = onAddVehicle, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Novo Veículo")
          }
        }
      }
    }

    if (vehicles.isEmpty()) {
      item(key = "vehicles_empty") {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Nenhum veículo cadastrado para este cliente ainda.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
          )
        }
      }
    } else {
      items(vehicles, key = { it.id }) { v ->
        val vOrders = custOrders.filter { it.order.vehicleId == v.id }
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              MercosulPlateBadge(plate = v.plate)
              Column(modifier = Modifier.weight(1f)) {
                Text("${v.brand} ${v.model} (${v.year})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  "${v.color} • ${v.fuelType} • ${Formatters.km(v.currentKm)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (v.chassis.isNotBlank() || v.renavam.isNotBlank()) {
                  Text(
                    buildString {
                      if (v.chassis.isNotBlank()) append("Chassi: ${v.chassis}")
                      if (v.chassis.isNotBlank() && v.renavam.isNotBlank()) append(" • ")
                      if (v.renavam.isNotBlank()) append("RENAVAM: ${v.renavam}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              IconButton(onClick = { onEditVehicle(v) }) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar veículo", tint = MaterialTheme.colorScheme.secondary)
              }
              IconButton(onClick = { onDeleteVehicle(v) }) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir veículo", tint = MaterialTheme.colorScheme.error)
              }
            }

            if (vOrders.isNotEmpty()) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Text(
                "Histórico de OS (${vOrders.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
              vOrders.take(5).forEach { full ->
                val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenOrder(full.order.id) }
                ) {
                  Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        "OS #${full.order.orderNumber} • ${Formatters.shortDate(full.order.entryDate)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                      )
                      StatusPill(label = st.shortLabel, color = osStatusColor(st, isDark))
                    }
                    Text(
                      "KM: ${Formatters.km(full.order.entryKm)} • Total: ${Formatters.brl(full.total)}",
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.SemiBold
                    )
                    val replacedParts = full.items.filter { it.itemType == OsItemType.PECA.name }
                    if (replacedParts.isNotEmpty()) {
                      Text(
                        "Peças: ${replacedParts.joinToString(", ") { it.description }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerInfoRow(icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(16.dp)
    )
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
  }
}
