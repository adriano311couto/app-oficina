package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.PartEntity
import com.example.data.local.VehicleEntity
import com.example.data.remote.DefectSearchQuery
import com.example.data.remote.DefectSearchService
import com.example.data.remote.DefectSearchState
import com.example.data.remote.PartOffer
import com.example.data.remote.PartSearchQuery
import com.example.data.remote.PartsSearchService
import com.example.data.remote.PartsSearchState
import com.example.data.remote.SearchPriority
import com.example.data.remote.StoreSearchLink
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.VioletWait
import com.example.util.Formatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PART_PRESETS = listOf(
  "Pastilha de freio",
  "Óleo 5W30",
  "Filtro de ar",
  "Kit embreagem",
  "Amortecedor",
  "Correia dentada",
  "Bateria 60Ah",
  "Velas de ignição"
)

private enum class SearchMode {
  PARTS,
  DEFECTS
}

@Composable
fun PartsSearchScreen(
  vehicles: List<VehicleEntity>,
  canImportToInventory: Boolean,
  onImportPart: (PartEntity) -> Unit
) {
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val scope = rememberCoroutineScope()

  var searchMode by rememberSaveable { mutableStateOf(SearchMode.PARTS) }

  // Shared vehicle fields
  var brand by rememberSaveable { mutableStateOf("") }
  var model by rememberSaveable { mutableStateOf("") }
  var year by rememberSaveable { mutableStateOf("") }

  // Parts search state
  var partName by rememberSaveable { mutableStateOf("") }
  var priority by remember { mutableStateOf(SearchPriority.BEST_VALUE) }
  var searchState by remember { mutableStateOf<PartsSearchState>(PartsSearchState.Idle) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var recentSearches by remember { mutableStateOf(PartsSearchService.loadRecentSearches(context)) }
  var importedOfferIds by remember { mutableStateOf(setOf<String>()) }
  var searchJob by remember { mutableStateOf<Job?>(null) }

  // Defect & diagnostics search state
  var defectText by rememberSaveable { mutableStateOf("") }
  var defectValidationError by remember { mutableStateOf<String?>(null) }
  var defectState by remember { mutableStateOf<DefectSearchState>(DefectSearchState.Idle) }
  var recentDefects by remember { mutableStateOf(DefectSearchService.loadRecentSearches(context)) }
  var defectSearchJob by remember { mutableStateOf<Job?>(null) }

  val currentQuery = remember(partName, brand, model, year) {
    PartSearchQuery(
      partName = partName.trim(),
      brand = brand.trim(),
      model = model.trim(),
      year = year.trim()
    )
  }

  val executeSearch: (PartSearchQuery) -> Unit = { targetQuery ->
    if (targetQuery.buildSearchText().isBlank()) {
      validationError = "Informe pelo menos a peça ou marca/modelo para pesquisar."
    } else {
      validationError = null
      focusManager.clearFocus()
      recentSearches = PartsSearchService.saveRecentSearch(context, targetQuery)
      searchJob?.cancel()
      searchState = PartsSearchState.Loading(targetQuery)
      searchJob = scope.launch {
        searchState = PartsSearchService.searchLiveOffers(targetQuery, priority)
      }
    }
  }

  val onSelectPriority: (SearchPriority) -> Unit = { newPriority ->
    priority = newPriority
    val state = searchState
    if (state is PartsSearchState.Success && state.offers.isNotEmpty()) {
      searchState = state.copy(
        offers = PartsSearchService.rankOffers(state.offers, newPriority)
      )
    }
  }

  val currentDefectQuery = remember(brand, model, year, defectText) {
    DefectSearchQuery(
      brand = brand.trim(),
      model = model.trim(),
      year = year.trim(),
      defect = defectText.trim()
    )
  }

  val executeDefectSearch: (DefectSearchQuery) -> Unit = { targetQuery ->
    if (targetQuery.defect.isBlank() && targetQuery.vehicleSummary().isBlank()) {
      defectValidationError = "Informe o defeito apresentado ou a marca/modelo do veículo."
    } else if (targetQuery.defect.isBlank()) {
      defectValidationError = "Descreva o defeito apresentado para pesquisar o diagnóstico."
    } else {
      defectValidationError = null
      focusManager.clearFocus()
      recentDefects = DefectSearchService.saveRecentSearch(context, targetQuery)
      defectSearchJob?.cancel()
      val matched = DefectSearchService.matchDiagnosticGuides(targetQuery.defect)
      val links = DefectSearchService.buildPlatformLinks(targetQuery)
      defectState = DefectSearchState.Loading(targetQuery, matched, links)
      defectSearchJob = scope.launch {
        defectState = DefectSearchService.searchOnlineDiagnostics(targetQuery)
      }
    }
  }

  val previewStoreLinks = remember(currentQuery, searchState) {
    when (val s = searchState) {
      is PartsSearchState.Success -> s.storeLinks
      is PartsSearchState.Error -> s.storeLinks
      is PartsSearchState.Loading -> PartsSearchService.buildStoreLinks(s.query)
      PartsSearchState.Idle -> if (currentQuery.buildSearchText().isNotBlank()) {
        PartsSearchService.buildStoreLinks(currentQuery)
      } else emptyList()
    }
  }

  val previewPlatformLinks = remember(currentDefectQuery, defectState) {
    when (val s = defectState) {
      is DefectSearchState.Results -> s.platformLinks
      is DefectSearchState.Loading -> s.platformLinks
      DefectSearchState.Idle -> if (currentDefectQuery.buildSearchText().isNotBlank()) {
        DefectSearchService.buildPlatformLinks(currentDefectQuery)
      } else emptyList()
    }
  }

  val rankedOffers = (searchState as? PartsSearchState.Success)?.offers.orEmpty()
  val lowestPriceOffer = remember(rankedOffers) { rankedOffers.minByOrNull { it.price } }
  val bestSellerOffer = remember(rankedOffers) {
    rankedOffers.maxWithOrNull(
      compareBy<PartOffer> { it.isOfficialStore }
        .thenBy { it.sellerReputationScore }
        .thenBy { -(it.price) }
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 840.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header
      item(key = "header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer
            ) {
              Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .padding(8.dp)
                  .size(20.dp)
              )
            }
            Column {
              Text(
                text = if (searchMode == SearchMode.PARTS) "Pesquisa de Peças" else "Defeitos e Diagnósticos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = if (searchMode == SearchMode.PARTS) {
                  "Compare preços reais e melhores vendedores nas principais lojas online"
                } else {
                  "Diagnostique falhas por marca, modelo e ano nas principais plataformas"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      // Mode switcher (Peças Online | Defeitos & Diagnósticos)
      item(key = "mode_switcher") {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            SearchModeTab(
              label = "Peças Online",
              icon = Icons.Filled.Storefront,
              selected = searchMode == SearchMode.PARTS,
              onClick = { searchMode = SearchMode.PARTS },
              modifier = Modifier
                .weight(1f)
                .testTag("search_mode_parts_tab")
            )
            SearchModeTab(
              label = "Defeitos e Diagn.",
              icon = Icons.Filled.MedicalServices,
              selected = searchMode == SearchMode.DEFECTS,
              onClick = { searchMode = SearchMode.DEFECTS },
              modifier = Modifier
                .weight(1f)
                .testTag("search_mode_defects_tab")
            )
          }
        }
      }

      // Quick fill from registered workshop vehicles
      if (vehicles.isNotEmpty()) {
        item(key = "vehicles_quick_fill") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.DirectionsCar,
                contentDescription = null,
                tint = SteelBlue,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Preencher com veículo da oficina",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              vehicles.take(10).forEach { v ->
                val isSelected = brand.equals(v.brand, ignoreCase = true) &&
                  model.equals(v.model, ignoreCase = true) &&
                  year.equals(v.year, ignoreCase = true)
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    brand = v.brand
                    model = v.model
                    year = v.year
                    validationError = null
                    defectValidationError = null
                  },
                  label = {
                    Text(
                      text = "${v.brand} ${v.model} ${v.year}".trim(),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  },
                  leadingIcon = if (isSelected) {
                    {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  } else null,
                  modifier = Modifier.testTag("quick_vehicle_chip_${v.id}")
                )
              }
            }
          }
        }
      }

      if (searchMode == SearchMode.PARTS) {
      // Search form card
      item(key = "search_form") {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Dados da peça e veículo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              if (partName.isNotBlank() || brand.isNotBlank() || model.isNotBlank() || year.isNotBlank()) {
                TextButton(
                  onClick = {
                    partName = ""
                    brand = ""
                    model = ""
                    year = ""
                    validationError = null
                    searchJob?.cancel()
                    searchState = PartsSearchState.Idle
                  },
                  modifier = Modifier.testTag("parts_search_clear_button")
                ) {
                  Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text("Limpar")
                }
              }
            }

            OutlinedTextField(
              value = partName,
              onValueChange = {
                partName = it
                validationError = null
              },
              label = { Text("Peça *") },
              placeholder = { Text("Ex: Pastilha de freio dianteira") },
              leadingIcon = {
                Icon(Icons.Filled.Build, contentDescription = null)
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("parts_search_name_input")
            )

            // Quick part presets
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              PART_PRESETS.forEach { preset ->
                Surface(
                  shape = RoundedCornerShape(99.dp),
                  color = if (partName.equals(preset, ignoreCase = true)) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                  },
                  modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable {
                      partName = preset
                      validationError = null
                    }
                ) {
                  Text(
                    text = preset,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (partName.equals(preset, ignoreCase = true)) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedTextField(
                value = brand,
                onValueChange = {
                  brand = it
                  validationError = null
                },
                label = { Text("Marca *") },
                placeholder = { Text("Ex: Fiat") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Words,
                  imeAction = ImeAction.Next
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("parts_search_brand_input")
              )
              OutlinedTextField(
                value = model,
                onValueChange = {
                  model = it
                  validationError = null
                },
                label = { Text("Modelo *") },
                placeholder = { Text("Ex: Argo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Words,
                  imeAction = ImeAction.Next
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("parts_search_model_input")
              )
            }

            OutlinedTextField(
              value = year,
              onValueChange = { input ->
                year = input.filter { it.isDigit() }.take(4)
                validationError = null
              },
              label = { Text("Ano") },
              placeholder = { Text("Ex: 2022") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Search
              ),
              keyboardActions = KeyboardActions(onSearch = { executeSearch(currentQuery) }),
              modifier = Modifier
                .fillMaxWidth(0.5f)
                .testTag("parts_search_year_input")
            )

            // Priority selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Priorizar na ordenação",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                SearchPriority.entries.forEach { option ->
                  val selected = priority == option
                  val icon = when (option) {
                    SearchPriority.BEST_VALUE -> Icons.Filled.AutoAwesome
                    SearchPriority.LOWEST_PRICE -> Icons.Filled.TrendingDown
                    SearchPriority.BEST_SELLER -> Icons.Filled.Verified
                  }
                  FilterChip(
                    selected = selected,
                    onClick = { onSelectPriority(option) },
                    label = { Text(option.shortLabel) },
                    leadingIcon = {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.primary,
                      selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("priority_chip_${option.name.lowercase()}")
                  )
                }
              }
            }

            validationError?.let { msg ->
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = RubyCrit,
                fontWeight = FontWeight.Medium
              )
            }

            Button(
              onClick = { executeSearch(currentQuery) },
              enabled = searchState !is PartsSearchState.Loading,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("parts_search_submit_button")
            ) {
              if (searchState is PartsSearchState.Loading) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Pesquisando lojas...", fontWeight = FontWeight.Bold)
              } else {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Procurar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
              }
            }
          }
        }
      }

      // Recent searches
      if (recentSearches.isNotEmpty() && searchState is PartsSearchState.Idle) {
        item(key = "recent_searches") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Buscas recentes",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              recentSearches.forEachIndexed { idx, recent ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      partName = recent.partName
                      brand = recent.brand
                      model = recent.model
                      year = recent.year
                      executeSearch(recent)
                    }
                    .testTag("recent_search_chip_$idx")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Search,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(15.dp)
                    )
                    Text(
                      text = recent.displaySummary(),
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Direct online store links strip
      if (previewStoreLinks.isNotEmpty()) {
        item(key = "store_links_strip") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Principais lojas online (busca direta)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              previewStoreLinks.forEach { link ->
                StoreLinkCard(
                  link = link,
                  onClick = { PartsSearchService.openExternalUrl(context, link.url) }
                )
              }
            }
          }
        }
      }

      // State-specific content
      when (val state = searchState) {
        PartsSearchState.Idle -> {
          item(key = "idle_hint") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              )
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Storefront,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(34.dp)
                )
                Text(
                  text = "Encontre o melhor preço em segundos",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Preencha a peça, marca, modelo e ano do veículo e toque em Procurar. O aplicativo consulta anúncios reais online, ranqueia por preço e reputação do vendedor e gera atalhos prontos para 7 lojas brasileiras.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }

        is PartsSearchState.Loading -> {
          item(key = "loading") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
              ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Buscando ofertas online...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = state.query.displaySummary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        is PartsSearchState.Error -> {
          item(key = "error_card") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = AmberWarn.copy(alpha = 0.1f)),
              border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = AmberWarn,
                    modifier = Modifier.size(22.dp)
                  )
                  Text(
                    text = "Consulta automática indisponível",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarn
                  )
                }
                Text(
                  text = state.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = AmberWarn.copy(alpha = 0.25f))
                Text(
                  text = "Abrir pesquisa real nas lojas:",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  state.storeLinks.chunked(2).forEach { pair ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      pair.forEach { link ->
                        OutlinedButton(
                          onClick = { PartsSearchService.openExternalUrl(context, link.url) },
                          shape = RoundedCornerShape(12.dp),
                          modifier = Modifier.weight(1f)
                        ) {
                          Text(
                            text = link.storeName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                          )
                          Spacer(Modifier.width(4.dp))
                          Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                          )
                        }
                      }
                      if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                      }
                    }
                  }
                }
                OutlinedButton(
                  onClick = { executeSearch(state.query) },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text("Tentar consulta automática novamente")
                }
              }
            }
          }
        }

        is PartsSearchState.Success -> {
          if (state.offers.isEmpty()) {
            item(key = "empty_results") {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = "Nenhum anúncio direto encontrado",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = state.apiNote
                      ?: "Tente simplificar o nome da peça ou utilize os atalhos das lojas acima.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          } else {
            // Highlights summary strip
            item(key = "summary_strip") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                lowestPriceOffer?.let { cheapest ->
                  HighlightMetricCard(
                    title = "Menor preço",
                    value = Formatters.brl(cheapest.price),
                    subtitle = cheapest.sellerName,
                    accent = EmeraldOk,
                    onClick = { PartsSearchService.openExternalUrl(context, cheapest.productUrl) },
                    modifier = Modifier.weight(1f)
                  )
                }
                bestSellerOffer?.let { topSeller ->
                  HighlightMetricCard(
                    title = "Melhor vendedor",
                    value = topSeller.sellerTier,
                    subtitle = "${Formatters.brl(topSeller.price)} • ${topSeller.sellerName}",
                    accent = SteelBlue,
                    onClick = { PartsSearchService.openExternalUrl(context, topSeller.productUrl) },
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }

            item(key = "results_header") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${state.offers.size} ofertas ordenadas",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Surface(
                  shape = RoundedCornerShape(99.dp),
                  color = MaterialTheme.colorScheme.primaryContainer
                ) {
                  Text(
                    text = priority.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                  )
                }
              }
            }

            itemsIndexed(
              items = state.offers,
              key = { _, offer -> offer.id }
            ) { index, offer ->
              PartOfferCard(
                rank = index + 1,
                offer = offer,
                canImportToInventory = canImportToInventory,
                alreadyImported = offer.id in importedOfferIds,
                onOpenStore = { PartsSearchService.openExternalUrl(context, offer.productUrl) },
                onImport = {
                  val suggestedSale = ((offer.price * 1.35) * 100.0).roundToInt() / 100.0
                  val vehicleApp = listOf(state.query.brand, state.query.model, state.query.year)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                  val skuSuffix = offer.id.filter { it.isLetterOrDigit() }.takeLast(6).uppercase()
                  onImportPart(
                    PartEntity(
                      sku = "ML-$skuSuffix",
                      name = offer.title.take(80),
                      category = "Peças",
                      brandApplication = vehicleApp.ifBlank { offer.storeName },
                      unit = "UN",
                      costPrice = offer.price,
                      salePrice = suggestedSale,
                      currentStock = 1.0,
                      minStock = 1.0
                    )
                  )
                  importedOfferIds = importedOfferIds + offer.id
                },
                onShare = {
                  val summary = buildString {
                    appendLine("Cotação de peça — ${state.query.displaySummary()}")
                    appendLine(offer.title)
                    appendLine("Preço: ${Formatters.brl(offer.price)}")
                    appendLine("Loja/Vendedor: ${offer.storeName} • ${offer.sellerName} (${offer.sellerTier})")
                    if (offer.freeShipping) appendLine("Frete grátis disponível")
                    append("Link: ${offer.productUrl}")
                  }
                  PartsSearchService.shareOfferText(context, summary)
                }
              )
            }
          }
        }
      }
      } else {
        defectDiagnosticsContent(
          brand = brand,
          model = model,
          year = year,
          defectText = defectText,
          validationError = defectValidationError,
          searchState = defectState,
          recentSearches = recentDefects,
          previewPlatformLinks = previewPlatformLinks,
          onBrandChange = {
            brand = it
            defectValidationError = null
          },
          onModelChange = {
            model = it
            defectValidationError = null
          },
          onYearChange = {
            year = it
            defectValidationError = null
          },
          onDefectChange = {
            defectText = it
            defectValidationError = null
          },
          onClearForm = {
            brand = ""
            model = ""
            year = ""
            defectText = ""
            defectValidationError = null
            defectSearchJob?.cancel()
            defectState = DefectSearchState.Idle
          },
          onSubmitSearch = executeDefectSearch,
          onPickRecent = { recent ->
            brand = recent.brand
            model = recent.model
            year = recent.year
            defectText = recent.defect
            executeDefectSearch(recent)
          },
          onOpenUrl = { url -> PartsSearchService.openExternalUrl(context, url) },
          onShareGuide = { guide ->
            val summary = DefectSearchService.formatShareSummary(currentDefectQuery, guide)
            PartsSearchService.shareOfferText(context, summary)
          },
          onSearchRelatedPart = { relatedPart ->
            partName = relatedPart
            searchMode = SearchMode.PARTS
            val target = PartSearchQuery(
              partName = relatedPart,
              brand = brand.trim(),
              model = model.trim(),
              year = year.trim()
            )
            executeSearch(target)
          }
        )
      }
    }
  }
}

@Composable
private fun SearchModeTab(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
    shadowElevation = if (selected) 2.dp else 0.dp,
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
  ) {
    Row(
      modifier = Modifier
        .height(48.dp)
        .padding(horizontal = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun StoreLinkCard(
  link: StoreSearchLink,
  onClick: () -> Unit
) {
  val accent = Color(link.accentColorHex)
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier
      .width(152.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("store_link_${link.shortTag.lowercase()}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = CircleShape,
          color = accent.copy(alpha = 0.14f),
          modifier = Modifier.size(32.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = link.shortTag,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = accent
            )
          }
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = "Abrir ${link.storeName}",
          tint = accent,
          modifier = Modifier.size(16.dp)
        )
      }
      Text(
        text = link.storeName,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = link.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun HighlightMetricCard(
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.1f)),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = accent
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun PartOfferCard(
  rank: Int,
  offer: PartOffer,
  canImportToInventory: Boolean,
  alreadyImported: Boolean,
  onOpenStore: () -> Unit,
  onImport: () -> Unit,
  onShare: () -> Unit
) {
  val rankColor = when (rank) {
    1 -> EmeraldOk
    2 -> SteelBlue
    3 -> VioletWait
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (rank == 1) 1.5.dp else 1.dp,
      color = if (rank == 1) EmeraldOk.copy(alpha = 0.6f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (rank == 1) 3.dp else 1.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
      ) {
        Box(modifier = Modifier.size(84.dp)) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxSize()
          ) {
            if (!offer.thumbnailUrl.isNullOrBlank()) {
              AsyncImage(
                model = offer.thumbnailUrl,
                contentDescription = offer.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
              )
            } else {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Build,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(28.dp)
                )
              }
            }
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = rankColor,
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(4.dp)
          ) {
            Text(
              text = "#$rank",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = offer.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = Formatters.brl(offer.price),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = EmeraldOk
            )
            offer.originalPrice?.let { orig ->
              Text(
                text = Formatters.brl(orig),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough
              )
            }
            offer.discountPercent?.let { pct ->
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = EmeraldOk.copy(alpha = 0.14f)
              ) {
                Text(
                  text = "-$pct%",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldOk,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
              }
            }
          }

          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (offer.freeShipping) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = EmeraldOk.copy(alpha = 0.12f)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.LocalShipping,
                    contentDescription = null,
                    tint = EmeraldOk,
                    modifier = Modifier.size(12.dp)
                  )
                  Text(
                    text = "Frete grátis",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldOk
                  )
                }
              }
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceVariant
            ) {
              Text(
                text = offer.conditionLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
              )
            }
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = if (offer.isOfficialStore) SteelBlue.copy(alpha = 0.14f)
              else AmberWarn.copy(alpha = 0.12f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Verified,
                  contentDescription = null,
                  tint = if (offer.isOfficialStore) SteelBlue else AmberWarn,
                  modifier = Modifier.size(12.dp)
                )
                Text(
                  text = offer.sellerTier,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (offer.isOfficialStore) SteelBlue else AmberWarn
                )
              }
            }
          }

          val sellerMeta = buildList {
            add("${offer.storeName} • ${offer.sellerName}")
            offer.sellerPositivePercent?.let { add("$it% positivas") }
            offer.completedSales?.takeIf { it > 0 }?.let { add("$it vendas") }
          }.joinToString(" • ")

          Text(
            text = sellerMeta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Button(
          onClick = onOpenStore,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("offer_open_button_$rank")
        ) {
          Text("Ver na Loja", fontWeight = FontWeight.Bold, maxLines = 1)
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
        }

        if (canImportToInventory) {
          OutlinedButton(
            onClick = onImport,
            enabled = !alreadyImported,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = if (alreadyImported) EmeraldOk else MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("offer_import_button_$rank")
          ) {
            Icon(
              imageVector = if (alreadyImported) Icons.Filled.Check else Icons.Filled.AddShoppingCart,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (alreadyImported) "No Estoque" else "+ Estoque",
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
          }
        }

        IconButton(
          onClick = onShare,
          modifier = Modifier.testTag("offer_share_button_$rank")
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = "Compartilhar cotação",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}
