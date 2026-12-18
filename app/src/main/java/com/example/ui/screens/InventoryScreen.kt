package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PartEntity
import com.example.data.local.StockMovementEntity
import com.example.data.model.StockMoveType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
fun InventoryScreen(
  parts: List<PartEntity>,
  movements: List<StockMovementEntity>,
  lowStockOnly: Boolean,
  onToggleLowStock: (Boolean) -> Unit,
  onSavePart: (PartEntity) -> Unit,
  onDeletePart: (PartEntity) -> Unit,
  onMoveStock: (Long, StockMoveType, Double, String) -> Unit,
  modifier: Modifier = Modifier
) {
  var query by remember { mutableStateOf("") }
  var showPartDialog by remember { mutableStateOf(false) }
  var editingPart by remember { mutableStateOf<PartEntity?>(null) }
  var movePart by remember { mutableStateOf<PartEntity?>(null) }
  var historyPart by remember { mutableStateOf<PartEntity?>(null) }
  var pendingDelete by remember { mutableStateOf<PartEntity?>(null) }

  val lowCount = remember(parts) { parts.count { it.currentStock <= it.minStock } }
  val totalInventoryValue = remember(parts) { parts.sumOf { it.currentStock * it.costPrice } }

  val filtered = remember(parts, query, lowStockOnly) {
    val q = query.trim().lowercase()
    parts.filter { p ->
      val stockOk = !lowStockOnly || p.currentStock <= p.minStock
      val qOk = q.isBlank() ||
        p.name.lowercase().contains(q) ||
        p.sku.lowercase().contains(q) ||
        p.category.lowercase().contains(q) ||
        p.brandApplication.lowercase().contains(q)
      stockOk && qOk
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingPart = null
          showPartDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("fab_new_part")
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Nova peça")
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text("Peças e Estoque", style = MaterialTheme.typography.headlineMedium)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text("Valor em Estoque", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(Formatters.brl(totalInventoryValue), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
          Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            color = if (lowCount > 0) RubyCrit.copy(alpha = 0.08f) else EmeraldOk.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, if (lowCount > 0) RubyCrit.copy(alpha = 0.35f) else EmeraldOk.copy(alpha = 0.35f))
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text("Alerta Mínimo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("$lowCount item(ns)", style = MaterialTheme.typography.titleMedium, color = if (lowCount > 0) RubyCrit else EmeraldOk)
            }
          }
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Buscar SKU, peça, categoria ou marca") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("inventory_search_input"),
          shape = MaterialTheme.shapes.medium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = !lowStockOnly, onClick = { onToggleLowStock(false) }, label = { Text("Todos (${parts.size})") })
          FilterChip(
            selected = lowStockOnly,
            onClick = { onToggleLowStock(!lowStockOnly) },
            leadingIcon = { Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (lowCount > 0) RubyCrit else EmeraldOk) },
            label = { Text("Estoque Baixo / Zerado ($lowCount)") }
          )
        }
      }

      if (filtered.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Filled.Inventory2,
          title = "Nenhuma peça encontrada",
          description = "Cadastre peças e insumos com SKU, custo, preço de venda e estoque mínimo.",
          actionLabel = "+ Cadastrar Peça",
          onAction = {
            editingPart = null
            showPartDialog = true
          },
          modifier = Modifier.padding(16.dp)
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(filtered, key = { it.id }) { part ->
            val isZero = part.currentStock <= 0.0
            val isLow = !isZero && part.currentStock <= part.minStock
            val stockColor = when {
              isZero -> RubyCrit
              isLow -> AmberWarn
              else -> EmeraldOk
            }
            val marginPct = if (part.costPrice > 0) (((part.salePrice - part.costPrice) / part.costPrice) * 100.0).roundToInt() else 0

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, if (isZero || isLow) stockColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text(part.sku, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  StatusPill(
                    label = when {
                      isZero -> "ZERADO"
                      isLow -> "BAIXO (${Formatters.qty(part.currentStock)} ${part.unit})"
                      else -> "${Formatters.qty(part.currentStock)} ${part.unit}"
                    },
                    color = stockColor
                  )
                }
                Text(part.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${part.category} • ${part.brandApplication}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column {
                    Text("Custo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.brl(part.costPrice), style = MaterialTheme.typography.labelLarge)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Margem", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+$marginPct%", style = MaterialTheme.typography.labelLarge, color = EmeraldOk)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text("Venda", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.brl(part.salePrice), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                  }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  OutlinedButton(onClick = { movePart = part }) {
                    Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Movimentar")
                  }
                  Row {
                    IconButton(onClick = { historyPart = part }) {
                      Icon(Icons.Filled.History, contentDescription = "Histórico de movimentações", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                      editingPart = part
                      showPartDialog = true
                    }) {
                      Icon(Icons.Filled.Edit, contentDescription = "Editar peça", tint = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(onClick = { pendingDelete = part }) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Excluir peça", tint = MaterialTheme.colorScheme.error)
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

  if (showPartDialog) {
    PartFormDialog(
      existing = editingPart,
      onSave = {
        onSavePart(it)
        showPartDialog = false
      },
      onDismiss = { showPartDialog = false }
    )
  }

  movePart?.let { part ->
    StockMovementDialog(
      part = part,
      onConfirm = { type, qty, note ->
        onMoveStock(part.id, type, qty, note)
        movePart = null
      },
      onDismiss = { movePart = null }
    )
  }

  historyPart?.let { part ->
    val partMoves = movements.filter { it.partId == part.id }
    AlertDialog(
      onDismissRequest = { historyPart = null },
      title = { Text("Movimentações • ${part.sku}") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(part.name, style = MaterialTheme.typography.titleSmall)
          if (partMoves.isEmpty()) {
            Text("Sem movimentações registradas.", style = MaterialTheme.typography.bodySmall)
          } else {
            partMoves.forEach { m ->
              val type = runCatching { StockMoveType.valueOf(m.moveType) }.getOrDefault(StockMoveType.AJUSTE)
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(type.label, style = MaterialTheme.typography.labelLarge)
                    Text(
                      "${if (type == StockMoveType.ENTRADA) "+" else ""}${Formatters.qty(m.quantity)} ${part.unit}",
                      fontWeight = FontWeight.Bold,
                      color = if (type == StockMoveType.ENTRADA) EmeraldOk else AmberWarn
                    )
                  }
                  Text("${Formatters.dateTime(m.timestamp)}" + if (m.note.isNotBlank()) " • ${m.note}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { historyPart = null }) { Text("Fechar") } }
    )
  }

  pendingDelete?.let { p ->
    ConfirmDeleteDialog(
      title = "Excluir peça?",
      message = "Deseja remover \"${p.name}\" (${p.sku}) do estoque?",
      onConfirm = {
        onDeletePart(p)
        pendingDelete = null
      },
      onDismiss = { pendingDelete = null }
    )
  }
}

@Composable
private fun PartFormDialog(
  existing: PartEntity?,
  onSave: (PartEntity) -> Unit,
  onDismiss: () -> Unit
) {
  var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
  var name by remember { mutableStateOf(existing?.name.orEmpty()) }
  var category by remember { mutableStateOf(existing?.category ?: "Filtros") }
  var brand by remember { mutableStateOf(existing?.brandApplication.orEmpty()) }
  var unit by remember { mutableStateOf(existing?.unit ?: "UN") }
  var cost by remember { mutableStateOf(existing?.costPrice?.toString().orEmpty()) }
  var sale by remember { mutableStateOf(existing?.salePrice?.toString().orEmpty()) }
  var stock by remember { mutableStateOf(existing?.currentStock?.toString() ?: "0") }
  var minStock by remember { mutableStateOf(existing?.minStock?.toString() ?: "2") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Nova Peça / Insumo" else "Editar Peça") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = sku, onValueChange = { sku = it.uppercase() }, label = { Text("SKU *") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = unit, onValueChange = { unit = it.uppercase() }, label = { Text("Unidade") }, singleLine = true, modifier = Modifier.width(88.dp))
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome da Peça *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoria") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Marca / Aplicação") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Custo (R$)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = sale, onValueChange = { sale = it }, label = { Text("Venda (R$)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Qtd Atual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = minStock, onValueChange = { minStock = it }, label = { Text("Estoque Mín.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (sku.isBlank() || name.isBlank()) {
          error = "Preencha SKU e nome da peça."
        } else {
          onSave(
            (existing ?: PartEntity(sku = "", name = "", category = "", brandApplication = "", costPrice = 0.0, salePrice = 0.0, currentStock = 0.0, minStock = 0.0)).copy(
              sku = sku.trim().uppercase(),
              name = name.trim(),
              category = category.trim().ifBlank { "Geral" },
              brandApplication = brand.trim(),
              unit = unit.trim().ifBlank { "UN" },
              costPrice = Formatters.parseDouble(cost),
              salePrice = Formatters.parseDouble(sale),
              currentStock = Formatters.parseDouble(stock),
              minStock = Formatters.parseDouble(minStock)
            )
          )
        }
      }) { Text("Salvar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}

@Composable
private fun StockMovementDialog(
  part: PartEntity,
  onConfirm: (StockMoveType, Double, String) -> Unit,
  onDismiss: () -> Unit
) {
  var moveType by remember { mutableStateOf(StockMoveType.ENTRADA) }
  var qty by remember { mutableStateOf("1") }
  var note by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Movimentar • ${part.sku}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${part.name} (Atual: ${Formatters.qty(part.currentStock)} ${part.unit})", style = MaterialTheme.typography.bodySmall)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(StockMoveType.ENTRADA, StockMoveType.SAIDA_MANUAL, StockMoveType.AJUSTE).forEach { t ->
            FilterChip(
              selected = moveType == t,
              onClick = { moveType = t },
              label = { Text(t.label) },
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
        OutlinedTextField(
          value = qty,
          onValueChange = { qty = it },
          label = { Text(if (moveType == StockMoveType.AJUSTE) "Novo Saldo (${part.unit})" else "Quantidade (${part.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Motivo / Nº NF") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
      }
    },
    confirmButton = {
      Button(onClick = {
        val q = Formatters.parseDouble(qty)
        if (q < 0 || (moveType != StockMoveType.AJUSTE && q <= 0)) {
          error = "Informe uma quantidade válida."
        } else {
          onConfirm(moveType, q, note.trim())
        }
      }) { Text("Confirmar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
  )
}
