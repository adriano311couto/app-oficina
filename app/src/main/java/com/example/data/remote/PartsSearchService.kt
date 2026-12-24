package com.example.data.remote

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.roundToInt

enum class SearchPriority(val label: String, val shortLabel: String) {
  BEST_VALUE("Melhor Custo-Benefício", "Custo-Benefício"),
  LOWEST_PRICE("Menor Preço", "Menor Preço"),
  BEST_SELLER("Melhores Vendedores", "Melhores Vendedores")
}

data class PartSearchQuery(
  val partName: String,
  val brand: String,
  val model: String,
  val year: String
) {
  fun buildSearchText(): String {
    return listOf(partName, brand, model, year)
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .joinToString(" ")
  }

  fun displaySummary(): String {
    val vehicle = listOf(brand, model, year)
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .joinToString(" ")
    return if (vehicle.isNotBlank()) "${partName.trim()} • $vehicle" else partName.trim()
  }

  fun serialize(): String = listOf(partName, brand, model, year)
    .joinToString("||") { it.replace("||", " ").trim() }

  companion object {
    fun deserialize(raw: String): PartSearchQuery? {
      val parts = raw.split("||")
      if (parts.size < 4) return null
      val q = PartSearchQuery(
        partName = parts[0],
        brand = parts[1],
        model = parts[2],
        year = parts[3]
      )
      return if (q.buildSearchText().isBlank()) null else q
    }
  }
}

data class PartOffer(
  val id: String,
  val storeName: String,
  val title: String,
  val price: Double,
  val originalPrice: Double?,
  val conditionLabel: String,
  val sellerName: String,
  val sellerTier: String,
  val isOfficialStore: Boolean,
  val sellerReputationScore: Int,
  val sellerPositivePercent: Int?,
  val completedSales: Int?,
  val freeShipping: Boolean,
  val thumbnailUrl: String?,
  val productUrl: String,
  val valueScore: Double = 0.0
) {
  val discountPercent: Int?
    get() = originalPrice?.let { orig ->
      if (orig > price && orig > 0.0) (((orig - price) / orig) * 100.0).roundToInt() else null
    }
}

data class StoreSearchLink(
  val storeName: String,
  val shortTag: String,
  val subtitle: String,
  val accentColorHex: Long,
  val url: String
)

sealed class PartsSearchState {
  data object Idle : PartsSearchState()
  data class Loading(val query: PartSearchQuery) : PartsSearchState()
  data class Success(
    val query: PartSearchQuery,
    val offers: List<PartOffer>,
    val storeLinks: List<StoreSearchLink>,
    val apiNote: String? = null
  ) : PartsSearchState()
  data class Error(
    val query: PartSearchQuery,
    val message: String,
    val storeLinks: List<StoreSearchLink>
  ) : PartsSearchState()
}

object PartsSearchService {
  private const val PREFS_RECENT = "autogest_parts_search_recent"
  private const val KEY_RECENT_LIST = "recent_queries"
  private const val MAX_RECENT = 6

  fun buildStoreLinks(query: PartSearchQuery): List<StoreSearchLink> {
    val rawText = query.buildSearchText()
    val encoded = URLEncoder.encode(rawText, "UTF-8")
    val mlSlug = toUrlSlug(rawText)
    return listOf(
      StoreSearchLink(
        storeName = "Mercado Livre",
        shortTag = "ML",
        subtitle = "Menor preço • Lojas oficiais",
        accentColorHex = 0xFFD97706,
        url = "https://lista.mercadolivre.com.br/${mlSlug}_OrderId_PRICE_NoIndex_True"
      ),
      StoreSearchLink(
        storeName = "Shopee Brasil",
        shortTag = "SH",
        subtitle = "Ordenado por menor preço",
        accentColorHex = 0xFFEA580C,
        url = "https://shopee.com.br/search?keyword=$encoded&sortBy=price&order=asc"
      ),
      StoreSearchLink(
        storeName = "Amazon Brasil",
        shortTag = "AZ",
        subtitle = "Menor preço e avaliações",
        accentColorHex = 0xFF0284C7,
        url = "https://www.amazon.com.br/s?k=$encoded&s=price-asc-rank"
      ),
      StoreSearchLink(
        storeName = "Google Shopping",
        shortTag = "GS",
        subtitle = "Comparador multimarcas",
        accentColorHex = 0xFF059669,
        url = "https://www.google.com/search?tbm=shop&q=$encoded&tbs=p_ord:p"
      ),
      StoreSearchLink(
        storeName = "Magalu",
        shortTag = "MG",
        subtitle = "Varejo nacional • autopeças",
        accentColorHex = 0xFF2563EB,
        url = "https://www.magazineluiza.com.br/busca/$encoded/"
      ),
      StoreSearchLink(
        storeName = "Connect Parts",
        shortTag = "CP",
        subtitle = "Loja especializada automotiva",
        accentColorHex = 0xFF7C3AED,
        url = "https://www.connectparts.com.br/$encoded"
      ),
      StoreSearchLink(
        storeName = "AutoZone",
        shortTag = "AT",
        subtitle = "Rede especializada de peças",
        accentColorHex = 0xFFDC2626,
        url = "https://www.autozone.com.br/searchresult?searchText=$encoded"
      )
    )
  }

  private fun toUrlSlug(input: String): String {
    val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
      .replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
      .lowercase()
      .replace(Regex("[^a-z0-9\\s]+"), " ")
      .trim()
      .replace(Regex("\\s+"), "-")
    return normalized.ifBlank { "pecas-automotivas" }
  }

  fun rankOffers(offers: List<PartOffer>, priority: SearchPriority): List<PartOffer> {
    if (offers.isEmpty()) return emptyList()
    val minPrice = offers.minOf { it.price }
    val maxPrice = offers.maxOf { it.price }
    val priceSpan = (maxPrice - minPrice).coerceAtLeast(1.0)

    val scored = offers.map { offer ->
      val priceScore = if (maxPrice == minPrice) 1.0 else (1.0 - ((offer.price - minPrice) / priceSpan)).coerceIn(0.0, 1.0)
      val sellerScore = (offer.sellerReputationScore / 100.0).coerceIn(0.0, 1.0)
      val shippingBonus = if (offer.freeShipping) 1.0 else 0.0
      val composite = when (priority) {
        SearchPriority.BEST_VALUE -> priceScore * 0.55 + sellerScore * 0.35 + shippingBonus * 0.10
        SearchPriority.LOWEST_PRICE -> priceScore * 0.88 + sellerScore * 0.08 + shippingBonus * 0.04
        SearchPriority.BEST_SELLER -> sellerScore * 0.72 + priceScore * 0.20 + shippingBonus * 0.08
      }
      offer.copy(valueScore = composite)
    }

    return when (priority) {
      SearchPriority.LOWEST_PRICE -> scored.sortedWith(
        compareBy<PartOffer> { it.price }
          .thenByDescending { it.sellerReputationScore }
          .thenByDescending { it.freeShipping }
      )
      SearchPriority.BEST_SELLER -> scored.sortedWith(
        compareByDescending<PartOffer> { it.isOfficialStore }
          .thenByDescending { it.sellerReputationScore }
          .thenBy { it.price }
      )
      SearchPriority.BEST_VALUE -> scored.sortedByDescending { it.valueScore }
    }
  }

  suspend fun searchLiveOffers(
    query: PartSearchQuery,
    priority: SearchPriority
  ): PartsSearchState = withContext(Dispatchers.IO) {
    val storeLinks = buildStoreLinks(query)
    val searchText = query.buildSearchText()
    if (searchText.isBlank()) {
      return@withContext PartsSearchState.Error(
        query = query,
        message = "Informe ao menos a peça ou marca/modelo para pesquisar.",
        storeLinks = storeLinks
      )
    }

    val encoded = URLEncoder.encode(searchText, "UTF-8")
    val sortParam = when (priority) {
      SearchPriority.LOWEST_PRICE -> "price_asc"
      SearchPriority.BEST_VALUE, SearchPriority.BEST_SELLER -> "relevance"
    }
    val endpoint = "https://api.mercadolibre.com/sites/MLB/search?q=$encoded&condition=new&limit=30&sort=$sortParam"

    var connection: HttpURLConnection? = null
    try {
      val url = URL(endpoint)
      connection = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 9_000
        readTimeout = 12_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "AutoGestAndroid/1.0")
      }

      val statusCode = connection.responseCode
      if (statusCode in 200..299) {
        val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
        val offers = parseMercadoLivreResults(body)
        val ranked = rankOffers(offers, priority)
        if (ranked.isEmpty()) {
          PartsSearchState.Success(
            query = query,
            offers = emptyList(),
            storeLinks = storeLinks,
            apiNote = "Nenhum anúncio direto encontrado na busca rápida para \"$searchText\". Use os atalhos das lojas acima para buscar variações."
          )
        } else {
          PartsSearchState.Success(
            query = query,
            offers = ranked,
            storeLinks = storeLinks
          )
        }
      } else {
        PartsSearchState.Error(
          query = query,
          message = "A consulta direta ao catálogo online retornou acesso restrito (HTTP $statusCode). Toque nas lojas abaixo para abrir os resultados reais já ordenados por menor preço.",
          storeLinks = storeLinks
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      PartsSearchState.Error(
        query = query,
        message = "Sem conexão direta com a API de preços no momento. Use os atalhos abaixo para abrir as lojas online diretamente com a sua busca.",
        storeLinks = storeLinks
      )
    } finally {
      connection?.disconnect()
    }
  }

  private fun parseMercadoLivreResults(jsonString: String): List<PartOffer> {
    val root = JSONObject(jsonString)
    val results = root.optJSONArray("results") ?: return emptyList()
    val parsed = mutableListOf<PartOffer>()

    for (i in 0 until results.length()) {
      val item = results.optJSONObject(i) ?: continue
      val id = item.optString("id").ifBlank { continue }
      val title = item.optString("title").trim()
      val price = item.optDouble("price", Double.NaN)
      if (title.isBlank() || price.isNaN() || price <= 0.0) continue

      val origRaw = if (item.isNull("original_price")) Double.NaN else item.optDouble("original_price", Double.NaN)
      val originalPrice = origRaw.takeIf { !it.isNaN() && it > price }
      val permalink = item.optString("permalink").trim()
      if (permalink.isBlank()) continue

      val condition = if (item.optString("condition") == "used") "Usado" else "Novo"
      val shipping = item.optJSONObject("shipping")
      val freeShipping = shipping?.optBoolean("free_shipping", false) ?: false

      val rawThumb = item.optString("thumbnail").trim()
      val thumbnailUrl = rawThumb
        .takeIf { it.isNotBlank() }
        ?.replace("http://", "https://")
        ?.replace("-I.jpg", "-O.jpg")

      val officialStoreId = if (item.isNull("official_store_id")) 0L else item.optLong("official_store_id", 0L)
      val officialStoreName = item.optString("official_store_name").trim()
      val isOfficial = officialStoreId > 0L || officialStoreName.isNotBlank()

      val sellerObj = item.optJSONObject("seller")
      val sellerNick = sellerObj?.optString("nickname")?.trim().orEmpty()
      val sellerName = when {
        officialStoreName.isNotBlank() -> officialStoreName
        sellerNick.isNotBlank() -> sellerNick
        else -> "Vendedor Mercado Livre"
      }

      val repObj = sellerObj?.optJSONObject("seller_reputation")
      val powerStatus = repObj?.optString("power_seller_status")?.lowercase().orEmpty()
      val levelId = repObj?.optString("level_id").orEmpty()
      val txObj = repObj?.optJSONObject("transactions")
      val completedSales = txObj?.optInt("completed", -1)?.takeIf { it >= 0 }
      val ratingsObj = txObj?.optJSONObject("ratings")
      val positiveDouble = if (ratingsObj != null && !ratingsObj.isNull("positive")) {
        ratingsObj.optDouble("positive", Double.NaN)
      } else Double.NaN
      val positivePercent = positiveDouble
        .takeIf { !it.isNaN() && it in 0.0..1.0 }
        ?.let { (it * 100.0).roundToInt() }

      val sellerTier = when {
        isOfficial -> "Loja Oficial"
        powerStatus == "platinum" -> "MercadoLíder Platinum"
        powerStatus == "gold" -> "MercadoLíder Gold"
        powerStatus == "silver" -> "MercadoLíder"
        levelId == "5_green" -> "Ótima Reputação"
        levelId == "4_light_green" -> "Boa Reputação"
        else -> "Vendedor Verificado"
      }

      var repScore = when {
        isOfficial -> 96
        powerStatus == "platinum" -> 94
        powerStatus == "gold" -> 86
        powerStatus == "silver" -> 78
        levelId == "5_green" -> 74
        levelId == "4_light_green" -> 64
        levelId == "3_yellow" -> 48
        else -> 52
      }
      if (positivePercent != null) {
        repScore = ((repScore * 0.65) + (positivePercent * 0.35)).roundToInt().coerceIn(0, 100)
      }

      parsed.add(
        PartOffer(
          id = id,
          storeName = "Mercado Livre",
          title = title,
          price = price,
          originalPrice = originalPrice,
          conditionLabel = condition,
          sellerName = sellerName,
          sellerTier = sellerTier,
          isOfficialStore = isOfficial,
          sellerReputationScore = repScore,
          sellerPositivePercent = positivePercent,
          completedSales = completedSales,
          freeShipping = freeShipping,
          thumbnailUrl = thumbnailUrl,
          productUrl = permalink
        )
      )
    }

    return parsed
  }

  fun openExternalUrl(context: Context, url: String) {
    runCatching {
      val uri = url.trim().toUri()
      val scheme = uri.scheme?.lowercase()
      if (scheme != "http" && scheme != "https") return@runCatching
      val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    }
  }

  fun shareOfferText(context: Context, text: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
      context.startActivity(Intent.createChooser(intent, "Compartilhar cotação de peça"))
    }
  }

  fun loadRecentSearches(context: Context): List<PartSearchQuery> {
    val prefs = context.getSharedPreferences(PREFS_RECENT, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_RECENT_LIST, "").orEmpty()
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          PartSearchQuery.deserialize(arr.optString(i))?.let { add(it) }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun saveRecentSearch(context: Context, query: PartSearchQuery): List<PartSearchQuery> {
    val serialized = query.serialize()
    val current = loadRecentSearches(context)
      .filterNot { it.serialize().equals(serialized, ignoreCase = true) }
    val updated = (listOf(query) + current).take(MAX_RECENT)
    val arr = JSONArray()
    updated.forEach { arr.put(it.serialize()) }
    context.getSharedPreferences(PREFS_RECENT, Context.MODE_PRIVATE).edit {
      putString(KEY_RECENT_LIST, arr.toString())
    }
    return updated
  }
}
