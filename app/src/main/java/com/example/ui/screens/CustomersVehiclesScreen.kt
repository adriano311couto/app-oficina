package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.ServiceOrderFull
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.ThemeMode
import com.example.data.model.osStatusColor
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CustomerWhatsAppReportDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MercosulPlateBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SteelBlue
import com.example.util.CustomerReportType
import com.example.util.Formatters

@Composable
fun CustomersVehiclesScreen(
  customers: List<CustomerEntity>,
  vehicles: List<VehicleEntity>,
  serviceOrders: List<ServiceOrderFull>,
  settings: WorkshopSettingsEntity,
  autoOpenNewCustomer: Boolean,
  onConsumeNewCustomer: () -> Unit,
  onSaveCustomer: (CustomerEntity) -> Unit,
  onDeleteCustomer: (CustomerEntity) -> Unit,
  onSaveVehicle: (VehicleEntity) -> Unit,
  onDeleteVehicle: (VehicleEntity) -> Unit,
  onOpenOrder: (Long) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK.name -> true
    ThemeMode.LIGHT.name -> false
    else -> systemDark
  }

  var query by remember { mutableStateOf("") }
  var filterMode by remember { mutableIntStateOf(0) } // 0 Todos, 1 PF, 2 PJ, 3 Com veículos
  var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
  var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
  var showCustomerDialog by remember { mutableStateOf(false) }
  var customerForNewVehicle by remember { mutableStateOf<CustomerEntity?>(null) }
  var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
  var historyVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
  var reportCustomer by remember { mutableStateOf<Pair<CustomerEntity, CustomerReportType>?>(null) }
  var pendingDeleteCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
  var pendingDeleteVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

  LaunchedEffect(autoOpenNewCustomer) {
    if (autoOpenNewCustomer) {
      editingCustomer = null
      showCustomerDialog = true
      onConsumeNewCustomer()
    }
  }

  val vehiclesByCustomer = remember(vehicles) { vehicles.groupBy { it.customerId } }
  val ordersByCustomer = remember(serviceOrders) { serviceOrders.groupBy { it.order.customerId } }
  val pfCount = remember(customers) { customers.count { !it.isCompany } }
  val pjCount = remember(customers) { customers.count { it.isCompany } }
  val withVehicleCount = remember(customers, vehiclesByCustomer) {
    customers.count { vehiclesByCustomer[it.id].orEmpty().isNotEmpty() }
  }

  val filtered = remember(customers, vehiclesByCustomer, query, filterMode) {
    val q = query.trim().lowercase()
    customers.filter { c ->
      val cVehicles = vehiclesByCustomer[c.id].orEmpty()
      val matchesFilter = when (filterMode) {
        1 -> !c.isCompany
        2 -> c.isCompany
        3 -> cVehicles.isNotEmpty()
        else -> true
      }
      val matchesQuery = q.isBlank() ||
        c.name.lowercase().contains(q) ||
        c.phone.contains(q) ||
        c.document.lowercase().contains(q) ||
        cVehicles.any { v ->
          v.plate.lowercase().contains(q) ||
            v.model.lowercase().contains(q) ||
            v.brand.lowercase().contains(q)
        }
      matchesFilter && matchesQuery
    }
  }

  val activeSelectedCustomer = remember(filtered, selectedCustomerId) {
    filtered.firstOrNull { it.id == selectedCustomerId } ?: filtered.firstOrNull()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingCustomer = null
          showCustomerDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_new_customer")
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Novo cliente")
      }
    }
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      val useListDetail = maxWidth >= 840.dp

      Column(modifier = Modifier.fillMaxSize()) {
        // Shared header + search + adaptive filters
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("Clientes e Veículos", style = MaterialTheme.typography.headlineMedium)
              Text(
                "${customers.size} clientes • ${vehicles.size} veículos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar nome, telefone, placa ou modelo") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("customer_search_input"),
            shape = MaterialTheme.shapes.medium
          )
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = filterMode == 0,
              onClick = { filterMode = 0 },
              label = { Text("Todos (${customers.size})") },
              modifier = Modifier.testTag("customers_filter_all")
            )
            FilterChip(
              selected = filterMode == 1,
              onClick = { filterMode = 1 },
              label = { Text("PF ($pfCount)") },
              modifier = Modifier.testTag("customers_filter_pf")
            )
            FilterChip(
              selected = filterMode == 2,
              onClick = { filterMode = 2 },
              label = { Text("PJ ($pjCount)") },
              modifier = Modifier.testTag("customers_filter_pj")
            )
            FilterChip(
              selected = filterMode == 3,
              onClick = { filterMode = 3 },
              label = { Text("Com Veículos ($withVehicleCount)") },
              modifier = Modifier.testTag("customers_filter_vehicles")
            )
          }
        }

        if (filtered.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Filled.People,
            title = "Nenhum cliente encontrado",
            description = "Cadastre clientes PF ou PJ e vincule seus veículos com histórico de revisões.",
            actionLabel = "+ Novo Cliente",
            onAction = {
              editingCustomer = null
              showCustomerDialog = true
            },
            modifier = Modifier.padding(16.dp)
          )
        } else if (useListDetail) {
          // Canonical List-Detail Adaptive Layout (Tablet landscape / Desktop >= 840.dp)
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
              modifier = Modifier
                .weight(0.40f)
                .fillMaxHeight()
                .testTag("customers_master_list"),
              contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              items(filtered, key = { it.id }) { customer ->
                val isSelected = activeSelectedCustomer?.id == customer.id
                val custVehicles = vehiclesByCustomer[customer.id].orEmpty()
                val custOrdersCount = ordersByCustomer[customer.id].orEmpty().size
                CustomerMasterListItem(
                  customer = customer,
                  vehicleCount = custVehicles.size,
                  ordersCount = custOrdersCount,
                  selected = isSelected,
                  onClick = { selectedCustomerId = customer.id }
                )
              }
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
              modifier = Modifier
                .weight(0.60f)
                .fillMaxHeight()
                .testTag("customers_detail_pane")
            ) {
              activeSelectedCustomer?.let { selected ->
                CustomerDetailPane(
                  customer = selected,
                  vehicles = vehiclesByCustomer[selected.id].orEmpty(),
                  serviceOrders = serviceOrders,
                  isDark = isDark,
                  onWhatsAppReport = { reportCustomer = selected to CustomerReportType.HISTORICO_COMPLETO },
                  onEditCustomer = {
                    editingCustomer = selected
                    showCustomerDialog = true
                  },
                  onDeleteCustomer = { pendingDeleteCustomer = selected },
                  onAddVehicle = {
                    editingVehicle = null
                    customerForNewVehicle = selected
                  },
                  onEditVehicle = { v ->
                    customerForNewVehicle = selected
                    editingVehicle = v
                  },
                  onDeleteVehicle = { v -> pendingDeleteVehicle = v },
                  onOpenOrder = onOpenOrder,
                  onOpenVehicleReport = {
                    reportCustomer = selected to CustomerReportType.VEICULOS_MANUTENCAO
                  }
                )
              }
            }
          }
        } else {
          // Original Mobile/Compact Single-Pane Cards (< 840.dp) — 100% preserved
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(filtered, key = { it.id }) { customer ->
              val custVehicles = vehiclesByCustomer[customer.id].orEmpty()
              val custOrdersCount = ordersByCustomer[customer.id].orEmpty().size
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                      shape = MaterialTheme.shapes.small,
                      color = if (customer.isCompany) SteelBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                      modifier = Modifier.size(42.dp)
                    ) {
                      Icon(
                        imageVector = if (customer.isCompany) Icons.Filled.Business else Icons.Filled.Person,
                        contentDescription = null,
                        tint = if (customer.isCompany) SteelBlue else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                          customer.name,
                          style = MaterialTheme.typography.titleSmall,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                          label = if (customer.isCompany) "PJ" else "PF",
                          color = if (customer.isCompany) SteelBlue else MaterialTheme.colorScheme.primary
                        )
                      }
                      Text(
                        "${Formatters.formatPhone(customer.phone)} • ${Formatters.formatDocument(customer.document)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        "$custOrdersCount OS registrada(s)" + if (customer.email.isNotBlank()) " • ${customer.email}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                    Row {
                      IconButton(
                        onClick = { reportCustomer = customer to CustomerReportType.HISTORICO_COMPLETO },
                        modifier = Modifier.testTag("customer_wa_report_${customer.id}")
                      ) {
                        Icon(Icons.Filled.Chat, contentDescription = "Relatório WhatsApp", tint = EmeraldOk)
                      }
                      IconButton(onClick = {
                        editingCustomer = customer
                        showCustomerDialog = true
                      }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar cliente", tint = MaterialTheme.colorScheme.secondary)
                      }
                      IconButton(onClick = { pendingDeleteCustomer = customer }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir cliente", tint = MaterialTheme.colorScheme.error)
                      }
                    }
                  }

                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text("Veículos (${custVehicles.size})", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                      TextButton(
                        onClick = { reportCustomer = customer to CustomerReportType.HISTORICO_COMPLETO }
                      ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Relatório WA", color = EmeraldOk)
                      }
                      TextButton(onClick = {
                        editingVehicle = null
                        customerForNewVehicle = customer
                      }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Veículo")
                      }
                    }
                  }

                  custVehicles.forEach { v ->
                    val vOrders = serviceOrders.filter { it.order.vehicleId == v.id }
                    Surface(
                      shape = MaterialTheme.shapes.small,
                      color = MaterialTheme.colorScheme.surfaceContainerLow,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                      ) {
                        MercosulPlateBadge(plate = v.plate)
                        Column(modifier = Modifier.weight(1f)) {
                          Text("${v.brand} ${v.model} (${v.year})", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                          Text("${v.color} • ${v.fuelType} • ${Formatters.km(v.currentKm)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          Text("${vOrders.size} OS no histórico", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { historyVehicle = v }) {
                          Icon(Icons.Filled.History, contentDescription = "Histórico do veículo", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                          customerForNewVehicle = customer
                          editingVehicle = v
                        }) {
                          Icon(Icons.Filled.Edit, contentDescription = "Editar veículo", tint = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = { pendingDeleteVehicle = v }) {
                          Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir veículo", tint = MaterialTheme.colorScheme.error)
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
  }

  if (showCustomerDialog) {
    CustomerFormDialog(
      existing = editingCustomer,
      onSave = {
        onSaveCustomer(it)
        showCustomerDialog = false
      },
      onDismiss = { showCustomerDialog = false }
    )
  }

  customerForNewVehicle?.let { owner ->
    VehicleFormDialog(
      ownerName = owner.name,
      customerId = owner.id,
      existing = editingVehicle,
      onSave = {
        onSaveVehicle(it)
        customerForNewVehicle = null
        editingVehicle = null
      },
      onDismiss = {
        customerForNewVehicle = null
        editingVehicle = null
      }
    )
  }

  historyVehicle?.let { v ->
    val vOrders = serviceOrders.filter { it.order.vehicleId == v.id }.sortedByDescending { it.order.entryDate }
    AlertDialog(
      onDismissRequest = { historyVehicle = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Histórico • ${Formatters.formatPlate(v.plate)}")
        }
      },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("${v.brand} ${v.model} (${v.year}) • KM atual: ${Formatters.km(v.currentKm)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (vOrders.isEmpty()) {
            Text("Nenhuma OS registrada para este veículo ainda.", style = MaterialTheme.typography.bodyMedium)
          } else {
            vOrders.forEach { full ->
              val st = runCatching { OsStatus.valueOf(full.order.status) }.getOrDefault(OsStatus.ORCAMENTO)
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable {
                  historyVehicle = null
                  onOpenOrder(full.order.id)
                }
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("OS #${full.order.orderNumber} • ${Formatters.shortDate(full.order.entryDate)}", style = MaterialTheme.typography.labelLarge)
                    StatusPill(label = st.shortLabel, color = osStatusColor(st, isDark))
                  }
                  Text("KM visita: ${Formatters.km(full.order.entryKm)} • Total: ${Formatters.brl(full.total)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                  val replacedParts = full.items.filter { it.itemType == OsItemType.PECA.name }
                  if (replacedParts.isNotEmpty()) {
                    Text(
                      "Peças: ${replacedParts.joinToString(", ") { it.description }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        val owner = customers.firstOrNull { it.id == v.customerId }
        if (owner != null) {
          Button(onClick = {
            historyVehicle = null
            reportCustomer = owner to CustomerReportType.VEICULOS_MANUTENCAO
          }) {
            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("WhatsApp")
          }
        } else {
          TextButton(onClick = { historyVehicle = null }) { Text("Fechar") }
        }
      },
      dismissButton = {
        TextButton(onClick = { historyVehicle = null }) { Text("Fechar") }
      }
    )
  }

  reportCustomer?.let { (customer, initialType) ->
    CustomerWhatsAppReportDialog(
      customer = customer,
      vehicles = vehiclesByCustomer[customer.id].orEmpty(),
      allOrders = serviceOrders,
      settings = settings,
      initialReportType = initialType,
      onDismiss = { reportCustomer = null }
    )
  }

  pendingDeleteCustomer?.let { c ->
    ConfirmDeleteDialog(
      title = "Excluir cliente?",
      message = "Deseja excluir ${c.name} e todos os veículos vinculados?",
      onConfirm = {
        onDeleteCustomer(c)
        pendingDeleteCustomer = null
      },
      onDismiss = { pendingDeleteCustomer = null }
    )
  }

  pendingDeleteVehicle?.let { v ->
    ConfirmDeleteDialog(
      title = "Excluir veículo ${Formatters.formatPlate(v.plate)}?",
      message = "O veículo ${v.brand} ${v.model} será removido do cadastro do cliente.",
      onConfirm = {
        onDeleteVehicle(v)
        pendingDeleteVehicle = null
      },
      onDismiss = { pendingDeleteVehicle = null }
    )
  }
}

@Composable
private fun CustomerFormDialog(
  existing: CustomerEntity?,
  onSave: (CustomerEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var isCompany by remember { mutableStateOf(existing?.isCompany ?: false) }
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var document by remember { mutableStateOf(existing?.document.orEmpty()) }
  var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var address by remember { mutableStateOf(existing?.address.orEmpty()) }
  var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Novo Cliente" else "Editar Cliente") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = !isCompany, onClick = { isCompany = false }, label = { Text("Pessoa Física (CPF)") })
          FilterChip(selected = isCompany, onClick = { isCompany = true }, label = { Text("Empresa (CNPJ)") })
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (isCompany) "Razão Social *" else "Nome Completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = document, onValueChange = { document = it }, label = { Text(if (isCompany) "CNPJ" else "CPF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefone / WhatsApp *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Endereço") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observações") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isBlank() || phone.isBlank()) {
          error = "Preencha nome e telefone/WhatsApp."
        } else {
          onSave(
            (existing ?: CustomerEntity(name = "", document = "", phone = "")).copy(
              isCompany = isCompany,
              name = name.trim(),
              document = document.trim(),
              phone = phone.trim(),
              email = email.trim(),
              address = address.trim(),
              notes = notes.trim()
            )
          )
        }
      }) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}

@Composable
private fun VehicleFormDialog(
  ownerName: String,
  customerId: Long,
  existing: VehicleEntity?,
  onSave: (VehicleEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var plate by remember { mutableStateOf(existing?.plate.orEmpty()) }
  var brand by remember { mutableStateOf(existing?.brand.orEmpty()) }
  var model by remember { mutableStateOf(existing?.model.orEmpty()) }
  var year by remember { mutableStateOf(existing?.year ?: "2022") }
  var color by remember { mutableStateOf(existing?.color ?: "Prata") }
  var fuel by remember { mutableStateOf(existing?.fuelType ?: "Flex") }
  var chassis by remember { mutableStateOf(existing?.chassis.orEmpty()) }
  var renavam by remember { mutableStateOf(existing?.renavam.orEmpty()) }
  var km by remember { mutableStateOf((existing?.currentKm ?: 0).toString()) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Novo Veículo • $ownerName" else "Editar Veículo") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = plate, onValueChange = { plate = it.uppercase() }, label = { Text("Placa (Mercosul/Antiga) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Marca *") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Modelo *") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = year, onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Ano") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = color, onValueChange = { color = it }, label = { Text("Cor") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = fuel, onValueChange = { fuel = it }, label = { Text("Combustível") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = km, onValueChange = { km = it.filter { c -> c.isDigit() } }, label = { Text("KM Atual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = chassis, onValueChange = { chassis = it.uppercase() }, label = { Text("Chassi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = renavam, onValueChange = { renavam = it.filter { c -> c.isDigit() } }, label = { Text("RENAVAM") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (plate.isBlank() || brand.isBlank() || model.isBlank()) {
          error = "Informe placa, marca e modelo."
        } else {
          onSave(
            (existing ?: VehicleEntity(customerId = customerId, plate = "", brand = "", model = "", year = "", color = "", fuelType = "")).copy(
              customerId = customerId,
              plate = plate.trim().uppercase(),
              brand = brand.trim(),
              model = model.trim(),
              year = year.trim(),
              color = color.trim(),
              fuelType = fuel.trim(),
              chassis = chassis.trim().uppercase(),
              renavam = renavam.trim(),
              currentKm = km.toIntOrNull() ?: 0
            )
          )
        }
      }) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
