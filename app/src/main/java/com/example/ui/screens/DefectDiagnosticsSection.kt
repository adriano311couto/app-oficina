package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.DefectDiagnosticGuide
import com.example.data.remote.DefectSearchQuery
import com.example.data.remote.DefectSearchService
import com.example.data.remote.DefectSearchState
import com.example.data.remote.DiagnosticPlatformLink
import com.example.data.remote.OnlineDiagnosticArticle
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.RubyCrit
import com.example.ui.theme.SteelBlue

fun LazyListScope.defectDiagnosticsContent(
  brand: String,
  model: String,
  year: String,
  defectText: String,
  validationError: String?,
  searchState: DefectSearchState,
  recentSearches: List<DefectSearchQuery>,
  previewPlatformLinks: List<DiagnosticPlatformLink>,
  onBrandChange: (String) -> Unit,
  onModelChange: (String) -> Unit,
  onYearChange: (String) -> Unit,
  onDefectChange: (String) -> Unit,
  onClearForm: () -> Unit,
  onSubmitSearch: (DefectSearchQuery) -> Unit,
  onPickRecent: (DefectSearchQuery) -> Unit,
  onOpenUrl: (String) -> Unit,
  onShareGuide: (DefectDiagnosticGuide) -> Unit,
  onSearchRelatedPart: (String) -> Unit
) {
  val currentQuery = DefectSearchQuery(
    brand = brand.trim(),
    model = model.trim(),
    year = year.trim(),
    defect = defectText.trim()
  )

  item(key = "defect_search_form") {
    DefectSearchFormCard(
      brand = brand,
      model = model,
      year = year,
      defectText = defectText,
      validationError = validationError,
      isLoading = searchState is DefectSearchState.Loading,
      onBrandChange = onBrandChange,
      onModelChange = onModelChange,
      onYearChange = onYearChange,
      onDefectChange = onDefectChange,
      onClearForm = onClearForm,
      onSubmit = { onSubmitSearch(currentQuery) }
    )
  }

  if (recentSearches.isNotEmpty() && searchState is DefectSearchState.Idle) {
    item(key = "defect_recent_searches") {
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
            text = "Diagnósticos recentes",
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
                .clickable { onPickRecent(recent) }
                .testTag("recent_defect_chip_$idx")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.MedicalServices,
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

  if (previewPlatformLinks.isNotEmpty()) {
    item(key = "defect_platform_links") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = "Principais plataformas online (busca direta)",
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
          previewPlatformLinks.forEach { link ->
            DiagnosticPlatformCard(
              link = link,
              onClick = { onOpenUrl(link.url) }
            )
          }
        }
      }
    }
  }

  when (searchState) {
    DefectSearchState.Idle -> {
      item(key = "defect_idle_hint") {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          )
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.MedicalServices,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp)
            )
            Text(
              text = "Pesquise defeitos e possíveis diagnósticos",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Informe marca, modelo, ano e o sintoma apresentado. O app exibe o guia técnico de oficina (causas prováveis, checklist de testes, códigos OBD-II e peças relacionadas) e abre buscas prontas no YouTube, Google, Oficina Brasil, Reclame AQUI, Carros na Web, Mecânica Online e StackExchange.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    is DefectSearchState.Loading -> {
      item(key = "defect_loading") {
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
                text = "Buscando diagnósticos e referências online...",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = searchState.query.displaySummary(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      items(searchState.matchedGuides, key = { "loading_guide_${it.id}" }) { guide ->
        DiagnosticGuideCard(
          guide = guide,
          youtubeUrl = searchState.platformLinks.firstOrNull { it.shortTag == "YT" }?.url,
          onOpenUrl = onOpenUrl,
          onShare = { onShareGuide(guide) },
          onSearchRelatedPart = onSearchRelatedPart
        )
      }
    }

    is DefectSearchState.Results -> {
      if (searchState.matchedGuides.isNotEmpty()) {
        item(key = "defect_guides_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Guia técnico de oficina (${searchState.matchedGuides.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Surface(
              shape = RoundedCornerShape(99.dp),
              color = SteelBlue.copy(alpha = 0.14f)
            ) {
              Text(
                text = "Diagnóstico orientado",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SteelBlue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }
        }

        val ytUrl = searchState.platformLinks.firstOrNull { it.shortTag == "YT" }?.url
        items(searchState.matchedGuides, key = { "guide_${it.id}" }) { guide ->
          DiagnosticGuideCard(
            guide = guide,
            youtubeUrl = ytUrl,
            onOpenUrl = onOpenUrl,
            onShare = { onShareGuide(guide) },
            onSearchRelatedPart = onSearchRelatedPart
          )
        }
      } else {
        item(key = "defect_no_local_guide") {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AmberWarn.copy(alpha = 0.1f)),
            border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Warning,
                  contentDescription = null,
                  tint = AmberWarn,
                  modifier = Modifier.size(20.dp)
                )
                Text(
                  text = "Sintoma específico — pesquise nas plataformas",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = AmberWarn
                )
              }
              Text(
                text = "Não encontramos um guia rápido para \"${searchState.query.defect}\". Toque nas plataformas online acima ou nos botões abaixo para abrir relatos e vídeos reais para ${searchState.query.displaySummary()}.",
                style = MaterialTheme.typography.bodySmall
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                searchState.platformLinks.take(2).forEach { link ->
                  OutlinedButton(
                    onClick = { onOpenUrl(link.url) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Text(
                      text = link.platformName,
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
              }
            }
          }
        }
      }

      if (searchState.liveArticles.isNotEmpty()) {
        item(key = "defect_articles_header") {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.MenuBook,
              contentDescription = null,
              tint = EmeraldOk,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "Referências técnicas online (${searchState.liveArticles.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
          }
        }

        items(searchState.liveArticles, key = { "article_${it.id}" }) { article ->
          OnlineArticleCard(
            article = article,
            onClick = { onOpenUrl(article.url) }
          )
        }
      } else if (!searchState.onlineNote.isNullOrBlank()) {
        item(key = "defect_online_note") {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = searchState.onlineNote,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DefectSearchFormCard(
  brand: String,
  model: String,
  year: String,
  defectText: String,
  validationError: String?,
  isLoading: Boolean,
  onBrandChange: (String) -> Unit,
  onModelChange: (String) -> Unit,
  onYearChange: (String) -> Unit,
  onDefectChange: (String) -> Unit,
  onClearForm: () -> Unit,
  onSubmit: () -> Unit
) {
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
          text = "Veículo e defeito apresentado",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        if (brand.isNotBlank() || model.isNotBlank() || year.isNotBlank() || defectText.isNotBlank()) {
          TextButton(
            onClick = onClearForm,
            modifier = Modifier.testTag("defect_search_clear_button")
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = brand,
          onValueChange = onBrandChange,
          label = { Text("Marca *") },
          placeholder = { Text("Ex: Volkswagen") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("defect_search_brand_input")
        )
        OutlinedTextField(
          value = model,
          onValueChange = onModelChange,
          label = { Text("Modelo *") },
          placeholder = { Text("Ex: Gol") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("defect_search_model_input")
        )
      }

      OutlinedTextField(
        value = year,
        onValueChange = { input -> onYearChange(input.filter { it.isDigit() }.take(4)) },
        label = { Text("Ano") },
        placeholder = { Text("Ex: 2020") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Number,
          imeAction = ImeAction.Next
        ),
        modifier = Modifier
          .fillMaxWidth(0.5f)
          .testTag("defect_search_year_input")
      )

      OutlinedTextField(
        value = defectText,
        onValueChange = onDefectChange,
        label = { Text("Defeito apresentado *") },
        placeholder = { Text("Ex: Luz da injeção acesa e motor falhando") },
        leadingIcon = { Icon(Icons.Filled.MedicalServices, contentDescription = null) },
        minLines = 2,
        maxLines = 3,
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Sentences,
          imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("defect_search_symptom_input")
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        DefectSearchService.commonDefectPresets.forEach { preset ->
          val selected = defectText.equals(preset, ignoreCase = true)
          Surface(
            shape = RoundedCornerShape(99.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
              .clip(RoundedCornerShape(99.dp))
              .clickable { onDefectChange(preset) }
          ) {
            Text(
              text = preset,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
              color = if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
        onClick = onSubmit,
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("defect_search_submit_button")
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(20.dp)
          )
          Spacer(Modifier.width(10.dp))
          Text("Pesquisando diagnósticos...", fontWeight = FontWeight.Bold)
        } else {
          Icon(Icons.Filled.Search, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Pesquisar Diagnóstico", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
      }
    }
  }
}

@Composable
private fun DiagnosticPlatformCard(
  link: DiagnosticPlatformLink,
  onClick: () -> Unit
) {
  val accent = Color(link.accentColorHex)
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier
      .width(156.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("platform_link_${link.shortTag.lowercase()}")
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
          contentDescription = "Abrir ${link.platformName}",
          tint = accent,
          modifier = Modifier.size(16.dp)
        )
      }
      Text(
        text = link.platformName,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticGuideCard(
  guide: DefectDiagnosticGuide,
  youtubeUrl: String?,
  onOpenUrl: (String) -> Unit,
  onShare: () -> Unit,
  onSearchRelatedPart: (String) -> Unit
) {
  val severityColor = Color(guide.severity.accentHex)

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, severityColor.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          Text(
            text = guide.systemName.uppercase(),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = severityColor
          )
          Text(
            text = guide.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
          )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = severityColor.copy(alpha = 0.14f)
        ) {
          Text(
            text = guide.severity.label.substringBefore(" •"),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = severityColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      Text(
        text = guide.summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Possíveis causas",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold
        )
        guide.causes.forEach { cause ->
          val likelihoodColor = when (cause.likelihood) {
            "Alta" -> RubyCrit
            "Média" -> AmberWarn
            else -> SteelBlue
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = likelihoodColor.copy(alpha = 0.14f),
              modifier = Modifier.padding(top = 2.dp)
            ) {
              Text(
                text = cause.likelihood,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = likelihoodColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = cause.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = cause.detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Checklist de diagnóstico na oficina",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold
        )
        guide.checklistSteps.forEachIndexed { idx, step ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = EmeraldOk,
              modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
            )
            Text(
              text = "${idx + 1}. $step",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }

      if (guide.obdHints.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Códigos OBD-II comuns",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            guide.obdHints.forEach { hint ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
              ) {
                Text(
                  text = hint,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
              }
            }
          }
        }
      }

      if (guide.relatedParts.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Peças relacionadas (toque para cotar preço)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            guide.relatedParts.forEach { part ->
              Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                  .clip(RoundedCornerShape(99.dp))
                  .clickable { onSearchRelatedPart(part) }
                  .testTag("related_part_${part.lowercase().replace(" ", "_")}")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                  )
                  Text(
                    text = part,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (!youtubeUrl.isNullOrBlank()) {
          Button(
            onClick = { onOpenUrl(youtubeUrl) },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("guide_youtube_button_${guide.id}")
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Vídeos no YouTube", fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
        OutlinedButton(
          onClick = onShare,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .then(if (youtubeUrl.isNullOrBlank()) Modifier.weight(1f) else Modifier)
            .height(48.dp)
            .testTag("guide_share_button_${guide.id}")
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(Modifier.width(6.dp))
          Text("Enviar / OS", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun OnlineArticleCard(
  article: OnlineDiagnosticArticle,
  onClick: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Text(
          text = article.sourceName.uppercase(),
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = EmeraldOk
        )
        Text(
          text = article.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = article.snippet,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis
        )
      }
      IconButton(onClick = onClick) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = "Abrir artigo ${article.title}",
          tint = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}
