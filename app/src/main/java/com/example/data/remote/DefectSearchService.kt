package com.example.data.remote

import android.content.Context
import androidx.core.content.edit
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

enum class DiagnosticSeverity(val label: String, val accentHex: Long) {
  CRITICAL("Crítico • Pare o veículo se agravar", 0xFFDC2626),
  WARNING("Atenção • Agendar diagnóstico", 0xFFD97706),
  ROUTINE("Preventivo • Inspeção recomendada", 0xFF0284C7)
}

data class DefectSearchQuery(
  val brand: String,
  val model: String,
  val year: String,
  val defect: String
) {
  fun vehicleSummary(): String = listOf(brand, model, year)
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .joinToString(" ")

  fun buildSearchText(): String = listOf(brand, model, year, defect)
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .joinToString(" ")

  fun displaySummary(): String {
    val v = vehicleSummary()
    val d = defect.trim()
    return when {
      d.isNotBlank() && v.isNotBlank() -> "$d • $v"
      d.isNotBlank() -> d
      else -> v
    }
  }

  fun serialize(): String = listOf(brand, model, year, defect)
    .joinToString("||") { it.replace("||", " ").trim() }

  companion object {
    fun deserialize(raw: String): DefectSearchQuery? {
      val parts = raw.split("||")
      if (parts.size < 4) return null
      val q = DefectSearchQuery(
        brand = parts[0],
        model = parts[1],
        year = parts[2],
        defect = parts[3]
      )
      return if (q.buildSearchText().isBlank()) null else q
    }
  }
}

data class DiagnosticCause(
  val title: String,
  val likelihood: String,
  val detail: String
)

data class DefectDiagnosticGuide(
  val id: String,
  val title: String,
  val systemName: String,
  val severity: DiagnosticSeverity,
  val summary: String,
  val keywords: List<String>,
  val causes: List<DiagnosticCause>,
  val checklistSteps: List<String>,
  val relatedParts: List<String>,
  val obdHints: List<String> = emptyList()
)

data class DiagnosticPlatformLink(
  val platformName: String,
  val shortTag: String,
  val subtitle: String,
  val accentColorHex: Long,
  val url: String
)

data class OnlineDiagnosticArticle(
  val id: String,
  val sourceName: String,
  val title: String,
  val snippet: String,
  val url: String
)

sealed class DefectSearchState {
  data object Idle : DefectSearchState()
  data class Loading(
    val query: DefectSearchQuery,
    val matchedGuides: List<DefectDiagnosticGuide>,
    val platformLinks: List<DiagnosticPlatformLink>
  ) : DefectSearchState()

  data class Results(
    val query: DefectSearchQuery,
    val matchedGuides: List<DefectDiagnosticGuide>,
    val platformLinks: List<DiagnosticPlatformLink>,
    val liveArticles: List<OnlineDiagnosticArticle>,
    val onlineNote: String? = null
  ) : DefectSearchState()
}

object DefectSearchService {
  private const val PREFS_RECENT = "autogest_defect_search_recent"
  private const val KEY_RECENT_LIST = "recent_defect_queries"
  private const val MAX_RECENT = 6

  val commonDefectPresets: List<String> = listOf(
    "Luz da injeção acesa",
    "Motor falhando",
    "Barulho na suspensão",
    "Freio chiando",
    "Carro esquentando",
    "Não pega na partida",
    "Ar-condicionado não gela",
    "Bateria descarregando",
    "Embreagem patinando",
    "Direção puxando",
    "Fumaça no escapamento",
    "Consumo alto de combustível",
    "Vazamento de óleo",
    "Vibração no volante"
  )

  private val diagnosticGuides: List<DefectDiagnosticGuide> = listOf(
    DefectDiagnosticGuide(
      id = "injection_light",
      title = "Luz da injeção acesa / Motor falhando",
      systemName = "Injeção Eletrônica & Ignição",
      severity = DiagnosticSeverity.WARNING,
      summary = "Pode indicar falha de queima, leitura incorreta de sensores ou problema na mistura ar/combustível.",
      keywords = listOf(
        "injecao", "luz", "falhando", "falha", "engasgando", "engasga", "fraco",
        "sem forca", "oscilando", "marcha lenta", "pipocando", "ignicao", "vela", "bobina", "sonda", "obd", "p0"
      ),
      causes = listOf(
        DiagnosticCause("Velas ou bobinas de ignição gastas", "Alta", "Causa falha de centelha (misfire), trepidação e consumo elevado."),
        DiagnosticCause("Sonda lambda ou sensor MAP/MAF alterado", "Alta", "Gera leitura incorreta da mistura ar-combustível e acende a luz da injeção."),
        DiagnosticCause("Bicos injetores sujos ou travados", "Média", "Provoca engasgos na retomada e marcha lenta irregular."),
        DiagnosticCause("Combustível adulterado ou baixa pressão da bomba", "Média", "Desbalanceia a queima e gera códigos de mistura pobre/rica.")
      ),
      checklistSteps = listOf(
        "Passar scanner OBD-II e registrar códigos atuais e pendentes (freeze frame).",
        "Inspecionar cabos, velas e bobinas quanto a trincas, carbonização ou fuga de centelha.",
        "Medir pressão e vazão da linha de combustível com manômetro.",
        "Verificar funcionamento da sonda lambda (pré e pós-catalisador) em gráfico ao vivo.",
        "Conferir entrada falsa de ar no coletor de admissão e limpeza do corpo de borboleta (TBI)."
      ),
      relatedParts = listOf("Velas de ignição", "Bobina de ignição", "Sonda lambda", "Bico injetor", "Filtro de combustível"),
      obdHints = listOf("P0300–P0304 (falha de ignição)", "P0171/P0172 (mistura pobre/rica)", "P0130–P0141 (sonda lambda)")
    ),
    DefectDiagnosticGuide(
      id = "overheating",
      title = "Motor esquentando / Superaquecimento",
      systemName = "Arrefecimento",
      severity = DiagnosticSeverity.CRITICAL,
      summary = "Risco elevado de empenar cabeçote e queimar junta. Verifique nível e acionamento da ventoinha antes de rodar.",
      keywords = listOf(
        "esquentando", "fervendo", "temperatura", "superaquecimento", "aquecendo",
        "radiador", "ventoinha", "arrefecimento", "agua sumindo", "fluido baixando", "junta"
      ),
      causes = listOf(
        DiagnosticCause("Válvula termostática travada fechada", "Alta", "Impede a circulação do líquido de arrefecimento até o radiador."),
        DiagnosticCause("Ventoinha / eletroventilador não aciona", "Alta", "Falha no relé, fusível, sensor de temperatura ou motor da ventoinha."),
        DiagnosticCause("Vazamento ou ar no sistema de arrefecimento", "Média", "Mangueiras ressecadas, selos do bloco, bomba d'água ou tampa do reservatório."),
        DiagnosticCause("Radiador obstruído ou bomba d'água sem pressão", "Média", "Reduz a troca térmica em subidas ou trânsito intenso.")
      ),
      checklistSteps = listOf(
        "Com o motor frio, verificar nível e cor do líquido no reservatório (procurar óleo misturado).",
        "Aplicar bomba de pressão no reservatório para localizar vazamentos externos.",
        "Testar acionamento da ventoinha via scanner ou verificando relé e fusível.",
        "Conferir diferença de temperatura entre mangueira superior e inferior do radiador.",
        "Se houver suspeita de junta queimada, realizar teste de CO₂ no reservatório."
      ),
      relatedParts = listOf("Válvula termostática", "Bomba d'água", "Radiador", "Sensor de temperatura", "Tampa do reservatório"),
      obdHints = listOf("P0115–P0118 (sensor ECT)", "P0128 (termostato abaixo da temp.)")
    ),
    DefectDiagnosticGuide(
      id = "brakes",
      title = "Freio chiando, baixo ou vibrando",
      systemName = "Sistema de Freios",
      severity = DiagnosticSeverity.CRITICAL,
      summary = "Compromete diretamente a segurança. Pode envolver desgaste de pastilhas/discos, fluido contaminado ou ar no sistema.",
      keywords = listOf(
        "freio", "chiando", "assobiando", "pedal baixo", "pedal duro", "freando",
        "pastilha", "disco", "tambor", "abs", "vibrando ao frear", "trepidando ao frear"
      ),
      causes = listOf(
        DiagnosticCause("Pastilhas gastas ou cristalizadas", "Alta", "Gera ruído metálico/agudo e perda de eficiência na frenagem."),
        DiagnosticCause("Discos empenados ou com rebarba excessiva", "Alta", "Provoca vibração no volante e no pedal ao acionar o freio."),
        DiagnosticCause("Fluido de freio velho ou ar no circuito", "Média", "Deixa o pedal borrachudo e reduz a resposta hidráulica."),
        DiagnosticCause("Pinça travada ou cilindro de roda vazando", "Média", "Aquece a roda, puxa o carro para um lado e desgasta desigual.")
      ),
      checklistSteps = listOf(
        "Medir espessura das pastilhas e lonas nas quatro rodas.",
        "Medir espessura e empenamento dos discos com relógio comparador.",
        "Testar umidade/ponto de ebulição do fluido de freio (DOT 3/4/5.1).",
        "Inspecionar flexíveis, pinças, deslizantes e sinais de vazamento no cilindro mestre.",
        "Ler memória de falhas do módulo ABS caso a luz do painel esteja acesa."
      ),
      relatedParts = listOf("Pastilha de freio", "Disco de freio", "Fluido de freio DOT 4", "Cilindro de roda", "Sensor ABS"),
      obdHints = listOf("C0035–C0050 (sensores de velocidade ABS)")
    ),
    DefectDiagnosticGuide(
      id = "suspension_noise",
      title = "Barulho na suspensão (estalos, batida seca)",
      systemName = "Suspensão & Eixo",
      severity = DiagnosticSeverity.WARNING,
      summary = "Ruídos ao passar em lombadas, buracos ou esterçar geralmente vêm de folgas em bieletas, buchas, pivôs ou amortecedores.",
      keywords = listOf(
        "suspensao", "batendo", "barulho", "estalo", "toc toc", "rangendo", "folga",
        "amortecedor", "bieleta", "pivo", "bandeja", "coxim", "mola", "lombada", "buraco"
      ),
      causes = listOf(
        DiagnosticCause("Bieletas ou buchas da barra estabilizadora com folga", "Alta", "Causa o clássico 'toc-toc' em pisos irregulares e pequenos desníveis."),
        DiagnosticCause("Amortecedores estourados ou coxins superiores gastos", "Alta", "Gera batida seca, balanço excessivo e desgaste irregular dos pneus."),
        DiagnosticCause("Pivôs ou buchas de bandeja ressecados", "Média", "Produz estalos em arrancadas, frenagens e curvas fechadas."),
        DiagnosticCause("Terminais de direção ou homocinética gastos", "Média", "Estalos ao esterçar o volante totalmente.")
      ),
      checklistSteps = listOf(
        "Fazer teste de rodagem em piso irregular identificando lado (diant./tras.) e tipo de ruído.",
        "No elevador, verificar folgas com alavanca em bieletas, pivôs, buchas e terminais.",
        "Inspecionar amortecedores quanto a vazamento de óleo e estado dos batentes/coifas.",
        "Verificar aperto dos subquadros, bandejas e suportes de motor/câmbio.",
        "Após qualquer troca, executar alinhamento e balanceamento."
      ),
      relatedParts = listOf("Kit amortecedor", "Bieleta", "Bandeja com pivô", "Coxim do amortecedor", "Terminal de direção")
    ),
    DefectDiagnosticGuide(
      id = "no_start_battery",
      title = "Não pega / Partida pesada / Bateria descarregando",
      systemName = "Partida & Carga Elétrica",
      severity = DiagnosticSeverity.WARNING,
      summary = "Verifique primeiro tensão da bateria, terminais oxidados, carga do alternador e motor de arranque.",
      keywords = listOf(
        "nao pega", "partida", "bateria", "descarregando", "alternador", "arranque",
        "nao liga", "pesada", "morrendo", "sem carga", "eletrica", "chupeta", "motor de partida"
      ),
      causes = listOf(
        DiagnosticCause("Bateria fim de vida útil ou sulfatada", "Alta", "Tensão cai abaixo de 9,6V na partida mesmo após recarga."),
        DiagnosticCause("Alternador não carrega corretamente", "Alta", "Tensão abaixo de 13,6V ou acima de 14,7V com motor ligado."),
        DiagnosticCause("Fuga de corrente com veículo desligado", "Média", "Módulo, alarme, som ou lâmpada acesa drena a bateria de um dia para o outro."),
        DiagnosticCause("Motor de partida / relé / cabo terra com mau contato", "Média", "Gera apenas um 'tec' ou partida lenta mesmo com bateria boa.")
      ),
      checklistSteps = listOf(
        "Medir tensão da bateria em repouso (ideal 12,4V a 12,7V) e durante a partida (mínimo 9,6V).",
        "Medir carga do alternador em marcha lenta e a 2.500 rpm (ideal 13,8V a 14,5V).",
        "Limpar e reapertar polos da bateria e cabos de aterramento (bloco/chassi).",
        "Testar corrente parasita com multímetro em série após o carro entrar em repouso (sleep).",
        "Testar comutador de ignição, relé principal e motor de arranque."
      ),
      relatedParts = listOf("Bateria 60Ah", "Alternador", "Motor de partida", "Correia de acessórios", "Regulador de voltagem")
    ),
    DefectDiagnosticGuide(
      id = "air_conditioning",
      title = "Ar-condicionado não gela ou sai fraco",
      systemName = "Climatização",
      severity = DiagnosticSeverity.ROUTINE,
      summary = "Pode ser apenas filtro de cabine saturado, falta de fluido refrigerante por microvazamento ou falha no compressor/embreagem.",
      keywords = listOf(
        "ar condicionado", "ar-condicionado", "nao gela", "quente", "fraco", "cheiro",
        "compressor", "gas", "evaporador", "condensador", "filtro de cabine"
      ),
      causes = listOf(
        DiagnosticCause("Falta de fluido refrigerante (vazamento)", "Alta", "Compressor pode nem acionar se o pressostato detectar baixa pressão."),
        DiagnosticCause("Filtro de cabine entupido", "Alta", "Reduz drasticamente o fluxo de ar e gera odor ruim."),
        DiagnosticCause("Embreagem magnética ou válvula torre do compressor", "Média", "Sistema tem pressão mas não comprime o gás corretamente."),
        DiagnosticCause("Ventoinha ou condensador obstruído", "Média", "Ar gela em movimento mas para de gelar parado no trânsito.")
      ),
      checklistSteps = listOf(
        "Inspecionar e substituir filtro de cabine se saturado.",
        "Conectar manômetros de alta e baixa pressão e conferir acionamento do compressor.",
        "Buscar vazamentos com detector eletrônico ou contraste UV nas conexões e condensador.",
        "Verificar funcionamento da ventoinha auxiliar do condensador.",
        "Medir temperatura do ar na saída do difusor central (ideal entre 6°C e 10°C)."
      ),
      relatedParts = listOf("Filtro de cabine", "Compressor ar-condicionado", "Condensador", "Válvula de expansão", "Pressostato")
    ),
    DefectDiagnosticGuide(
      id = "clutch_transmission",
      title = "Embreagem patinando / Marcha raspando ou câmbio trancando",
      systemName = "Transmissão & Embreagem",
      severity = DiagnosticSeverity.WARNING,
      summary = "O giro do motor sobe sem o carro ganhar velocidade igual, ou há dificuldade para engatar marchas.",
      keywords = listOf(
        "embreagem", "patinando", "cambio", "marcha", "raspando", "trancando", "pedal alto",
        "trepidando ao sair", "tranco", "automatico", "cvt", "oleo de cambio"
      ),
      causes = listOf(
        DiagnosticCause("Kit de embreagem (disco/platô) gasto", "Alta", "Pedal alto, patinação em subidas e perda de força nas arrancadas."),
        DiagnosticCause("Atuador hidráulico, cabo ou cilindro de embreagem", "Média", "Dificulta o engate de marchas ou deixa o pedal pesado/sem retorno."),
        DiagnosticCause("Fluido de transmissão vencido ou nível baixo", "Média", "Causa trancos em câmbio automático e dificuldade nos engates manuais."),
        DiagnosticCause("Anéis sincronizadores ou trambulador com folga", "Média", "Marchas arranham ou ficam imprecisas ao trocar.")
      ),
      checklistSteps = listOf(
        "Testar altura de acoplamento da embreagem e sinais de patinação em subida/3ª marcha.",
        "Verificar nível e coloração do fluido da transmissão e possíveis vazamentos no retentor.",
        "Inspecionar cabo ou sistema hidráulico da embreagem (cilindro mestre e atuador).",
        "Conferir folgas no trambulador, buchas e coxins do câmbio.",
        "Em automáticos/CVT, passar scanner no módulo TCM para leitura de pressões e códigos."
      ),
      relatedParts = listOf("Kit embreagem", "Atuador de embreagem", "Óleo de câmbio", "Cabo de embreagem", "Coxim do câmbio"),
      obdHints = listOf("P0700 (controle transmissão)", "P0730 (relação de marchas incorreta)")
    ),
    DefectDiagnosticGuide(
      id = "steering_vibration",
      title = "Direção puxando, pesada ou volante vibrando",
      systemName = "Direção & Rodas",
      severity = DiagnosticSeverity.WARNING,
      summary = "Comum após impactos em buracos, pneus descalibrados, desbalanceamento ou falha na assistência hidráulica/elétrica.",
      keywords = listOf(
        "direcao", "volante", "puxando", "vibrando", "trepidando", "pesada", "alinhamento",
        "balanceamento", "pneu", "caixa de direcao", "bomba hidraulica", "eletrica"
      ),
      causes = listOf(
        DiagnosticCause("Desalinhamento ou rodas desbalanceadas", "Alta", "Vibração entre 80 e 110 km/h e desgaste irregular dos pneus."),
        DiagnosticCause("Pressão desigual ou pneu deformado (bolha/escama)", "Alta", "Faz o veículo puxar para um lado mesmo em pista plana."),
        DiagnosticCause("Folga na caixa de direção, axiais ou terminais", "Média", "Gera trepidação, barulho ou direção boba no centro."),
        DiagnosticCause("Baixo fluido hidráulico / bomba ou módulo EPS", "Média", "Deixa o volante pesado ou apresenta luz da direção no painel.")
      ),
      checklistSteps = listOf(
        "Conferir calibragem, desgaste da banda e possíveis deformações dos pneus.",
        "Executar balanceamento das quatro rodas e inspeção de amassados nos aros.",
        "Checar folgas em braços axiais, terminais e caixa de direção.",
        "Verificar nível/vazamento do fluido hidráulico ou tensão da bateria (direção elétrica).",
        "Realizar alinhamento de geometria (convergência, câmber e cáster)."
      ),
      relatedParts = listOf("Braço axial", "Terminal de direção", "Caixa de direção", "Fluido direção hidráulica", "Rolamento de roda")
    ),
    DefectDiagnosticGuide(
      id = "exhaust_smoke",
      title = "Fumaça no escapamento (branca, azul ou preta)",
      systemName = "Motor & Combustão",
      severity = DiagnosticSeverity.CRITICAL,
      summary = "A cor da fumaça indica rapidamente o sistema afetado: óleo queimando (azul), excesso de combustível (preta) ou água/junta (branca densa).",
      keywords = listOf(
        "fumaca", "escapamento", "azul", "preta", "branca", "queimando oleo", "cheiro de gasolina",
        "catalisador", "turbo", "anel", "retentor"
      ),
      causes = listOf(
        DiagnosticCause("Fumaça azul: queima de óleo lubrificante", "Alta", "Retentores de válvula, anéis de segmento gastos ou folga no turbo."),
        DiagnosticCause("Fumaça preta: mistura muito rica de combustível", "Alta", "Bico gotejando, filtro de ar entupido ou sonda lambda travada."),
        DiagnosticCause("Fumaça branca espessa contínua: líquido de arrefecimento", "Alta", "Possível junta do cabeçote queimada ou trocador de calor furado."),
        DiagnosticCause("Vapor leve apenas na manhã fria", "Baixa", "Condensação normal de água no escapamento em álcool/flex.")
      ),
      checklistSteps = listOf(
        "Avaliar cor, odor e se a fumaça ocorre na partida fria, aceleração ou desaceleração.",
        "Conferir nível e aspecto do óleo na vareta (procurar aspecto leitoso/borra).",
        "Testar compressão e vazão de cilindros (leak-down test).",
        "Verificar leitura de correção de combustível (STFT/LTFT) via scanner.",
        "Se houver turbina, inspecionar folga no eixo e presença de óleo na admissão."
      ),
      relatedParts = listOf("Retentor de válvula", "Junta do cabeçote", "Jogo de anéis", "Sonda lambda", "Filtro de ar")
    ),
    DefectDiagnosticGuide(
      id = "high_consumption",
      title = "Consumo excessivo de combustível",
      systemName = "Injeção & Manutenção",
      severity = DiagnosticSeverity.ROUTINE,
      summary = "Normalmente causado por manutenção atrasada (filtros/velas), sensores com leitura alterada ou calibração incorreta.",
      keywords = listOf(
        "consumo", "bebendo", "gastando muito", "combustivel", "economia", "filtro de ar",
        "gasolina", "etanol", "autonomia"
      ),
      causes = listOf(
        DiagnosticCause("Filtro de ar, velas ou bicos comprometidos", "Alta", "Diminui eficiência da queima e exige mais abertura de borboleta."),
        DiagnosticCause("Sonda lambda lenta ou sensor de temperatura travado frio", "Alta", "Módulo injeta combustível extra achando que o motor ainda está frio."),
        DiagnosticCause("Pneus murchos ou freio levemente agarrado", "Média", "Aumenta resistência de rolagem continuamente."),
        DiagnosticCause("Catalisador parcial ou válvula termostática aberta", "Média", "Motor não atinge temperatura ideal de trabalho.")
      ),
      checklistSteps = listOf(
        "Ler temperatura de trabalho do motor (ECT) no scanner (deve estabilizar ~90°C).",
        "Verificar ajustes de mistura (STFT/LTFT) e resposta da sonda lambda.",
        "Inspecionar filtro de ar, velas e limpeza/estanqueidade dos bicos injetores.",
        "Conferir calibragem dos pneus e se alguma roda gira presa no elevador.",
        "Orientar cliente sobre relação álcool/gasolina e reset de parâmetros adaptativos."
      ),
      relatedParts = listOf("Filtro de ar", "Velas de ignição", "Sonda lambda", "Válvula termostática", "Filtro de combustível")
    ),
    DefectDiagnosticGuide(
      id = "oil_leak",
      title = "Vazamento de óleo ou fluido sob o veículo",
      systemName = "Vedação & Lubrificação",
      severity = DiagnosticSeverity.WARNING,
      summary = "Identifique cor e posição da mancha no chão (preto/âmbar = óleo motor, vermelho = câmbio/direção, colorido = arrefecimento).",
      keywords = listOf(
        "vazamento", "oleo", "pingando", "mancha", "retentor", "tampa de valvula",
        "carter", "fluido", "caixa", "gotejando"
      ),
      causes = listOf(
        DiagnosticCause("Junta da tampa de válvulas ou do cárter ressecada", "Alta", "Causa mais comum de gotejamento e cheiro de óleo queimado no coletor."),
        DiagnosticCause("Retentor de virabrequim ou comando", "Média", "Óleo escorre entre motor e câmbio ou molha a correia dentada."),
        DiagnosticCause("Filtro de óleo ou bujão do cárter mal vedados", "Média", "Pós-troca de óleo sem substituição da arruela de vedação."),
        DiagnosticCause("Trocador de calor / cebolinha de óleo vazando", "Média", "Pode misturar óleo e água se romper internamente.")
      ),
      checklistSteps = listOf(
        "Lavar/desengraxar área inferior para localizar exatamente o ponto de origem.",
        "Conferir nível de óleo, câmbio, direção e arrefecimento antes do teste.",
        "Inspecionar junta da tampa de válvulas, filtro, bujão do cárter e sensor de pressão.",
        "Se o vazamento atingir correia dentada ou alternador, priorizar reparo imediato.",
        "Aplicar torque correto nas juntas e conferir vazamento após aquecimento."
      ),
      relatedParts = listOf("Junta tampa de válvulas", "Junta do cárter", "Retentor de virabrequim", "Filtro de óleo", "Sensor pressão óleo")
    )
  )

  fun buildPlatformLinks(query: DefectSearchQuery): List<DiagnosticPlatformLink> {
    val fullText = query.buildSearchText()
    val googleQuery = URLEncoder.encode("$fullText defeito diagnostico solucao", "UTF-8")
    val ytQuery = URLEncoder.encode("$fullText defeito como resolver", "UTF-8")
    val oficinaBrasilQuery = URLEncoder.encode("site:oficinabrasil.com.br $fullText", "UTF-8")
    val reclameAquiQuery = URLEncoder.encode("site:reclameaqui.com.br $fullText", "UTF-8")
    val carrosNaWebQuery = URLEncoder.encode("site:carrosnaweb.com.br $fullText defeitos", "UTF-8")
    val mecanicaOnlineQuery = URLEncoder.encode("site:mecanicaonline.com.br $fullText", "UTF-8")
    val stackQuery = URLEncoder.encode(fullText, "UTF-8")

    return listOf(
      DiagnosticPlatformLink(
        platformName = "YouTube Vídeos",
        shortTag = "YT",
        subtitle = "Passo a passo na oficina",
        accentColorHex = 0xFFDC2626,
        url = "https://www.youtube.com/results?search_query=$ytQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "Google Técnico",
        shortTag = "GO",
        subtitle = "Artigos e soluções web",
        accentColorHex = 0xFF059669,
        url = "https://www.google.com/search?q=$googleQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "Oficina Brasil",
        shortTag = "OB",
        subtitle = "Fórum de reparadores",
        accentColorHex = 0xFF2563EB,
        url = "https://www.google.com/search?q=$oficinaBrasilQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "Reclame AQUI",
        shortTag = "RA",
        subtitle = "Defeitos recorrentes do modelo",
        accentColorHex = 0xFF0F766E,
        url = "https://www.google.com/search?q=$reclameAquiQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "Carros na Web",
        shortTag = "CW",
        subtitle = "Opinião de donos e falhas",
        accentColorHex = 0xFFD97706,
        url = "https://www.google.com/search?q=$carrosNaWebQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "Mecânica Online",
        shortTag = "MO",
        subtitle = "Matérias técnicas automotivas",
        accentColorHex = 0xFF7C3AED,
        url = "https://www.google.com/search?q=$mecanicaOnlineQuery"
      ),
      DiagnosticPlatformLink(
        platformName = "StackExchange Auto",
        shortTag = "SE",
        subtitle = "Q&A técnico internacional",
        accentColorHex = 0xFF0284C7,
        url = "https://mechanics.stackexchange.com/search?q=$stackQuery"
      )
    )
  }

  fun matchDiagnosticGuides(defectText: String): List<DefectDiagnosticGuide> {
    val norm = normalizeText(defectText)
    if (norm.isBlank()) return emptyList()
    val tokens = norm.split(Regex("\\s+")).filter { it.length >= 3 }

    val scored = diagnosticGuides.map { guide ->
      var score = 0
      val normTitle = normalizeText(guide.title)
      val normSystem = normalizeText(guide.systemName)
      guide.keywords.forEach { kw ->
        val nkw = normalizeText(kw)
        if (norm.contains(nkw)) score += 6
        else if (tokens.any { t -> nkw.contains(t) || t.contains(nkw) }) score += 2
      }
      tokens.forEach { token ->
        if (normTitle.contains(token)) score += 3
        if (normSystem.contains(token)) score += 2
      }
      guide to score
    }.filter { it.second > 0 }
      .sortedByDescending { it.second }
      .map { it.first }

    return scored.take(3)
  }

  private fun normalizeText(input: String): String {
    return Normalizer.normalize(input, Normalizer.Form.NFD)
      .replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
      .lowercase()
      .replace(Regex("[^a-z0-9\\s]+"), " ")
      .trim()
  }

  suspend fun searchOnlineDiagnostics(query: DefectSearchQuery): DefectSearchState = withContext(Dispatchers.IO) {
    val platformLinks = buildPlatformLinks(query)
    val matchedGuides = matchDiagnosticGuides(query.defect)
    val searchTerm = listOf(query.defect, query.brand, query.model)
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .joinToString(" ")

    if (searchTerm.isBlank()) {
      return@withContext DefectSearchState.Results(
        query = query,
        matchedGuides = matchedGuides,
        platformLinks = platformLinks,
        liveArticles = emptyList(),
        onlineNote = "Informe a marca, modelo ou defeito para pesquisar."
      )
    }

    val wikiQuery = matchedGuides.firstOrNull()?.systemName?.let { sys ->
      "$sys automóvel"
    } ?: "$searchTerm automóvel"

    val encoded = URLEncoder.encode(wikiQuery, "UTF-8")
    val endpoint = "https://pt.wikipedia.org/w/api.php?action=query&list=search&format=json&utf8=1&srlimit=4&srsearch=$encoded"

    var connection: HttpURLConnection? = null
    try {
      connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 10_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "AutoGestAndroid/1.0 (https://autogest.app)")
      }

      val statusCode = connection.responseCode
      if (statusCode in 200..299) {
        val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
        val articles = parseWikipediaResults(body)
        DefectSearchState.Results(
          query = query,
          matchedGuides = matchedGuides,
          platformLinks = platformLinks,
          liveArticles = articles,
          onlineNote = if (articles.isEmpty()) {
            "Use os atalhos das plataformas acima para ver vídeos, fóruns e relatos específicos para ${query.displaySummary()}."
          } else null
        )
      } else {
        DefectSearchState.Results(
          query = query,
          matchedGuides = matchedGuides,
          platformLinks = platformLinks,
          liveArticles = emptyList(),
          onlineNote = "Não foi possível consultar artigos online agora (HTTP $statusCode). Acesse as plataformas acima com a busca pronta."
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      DefectSearchState.Results(
        query = query,
        matchedGuides = matchedGuides,
        platformLinks = platformLinks,
        liveArticles = emptyList(),
        onlineNote = "Sem conexão para consulta automática de artigos. Use os atalhos das plataformas acima ou o guia técnico exibido."
      )
    } finally {
      connection?.disconnect()
    }
  }

  private fun parseWikipediaResults(jsonString: String): List<OnlineDiagnosticArticle> {
    val root = JSONObject(jsonString)
    val queryObj = root.optJSONObject("query") ?: return emptyList()
    val arr = queryObj.optJSONArray("search") ?: return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val title = item.optString("title").trim()
        if (title.isBlank()) continue
        val pageId = item.optLong("pageid", 0L)
        val rawSnippet = item.optString("snippet")
          .replace(Regex("<[^>]+>"), "")
          .replace("&quot;", "\"")
          .replace("&#039;", "'")
          .replace("&amp;", "&")
          .trim()
        val encodedTitle = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
        add(
          OnlineDiagnosticArticle(
            id = if (pageId > 0) pageId.toString() else "$i-$title",
            sourceName = "Wikipédia Técnica",
            title = title,
            snippet = if (rawSnippet.isNotBlank()) "$rawSnippet..." else "Artigo técnico de referência.",
            url = "https://pt.wikipedia.org/wiki/$encodedTitle"
          )
        )
      }
    }
  }

  fun formatShareSummary(query: DefectSearchQuery, guide: DefectDiagnosticGuide): String = buildString {
    appendLine("Diagnóstico técnico — ${query.displaySummary()}")
    appendLine("Sistema: ${guide.systemName} (${guide.severity.label})")
    appendLine()
    appendLine("Principais causas:")
    guide.causes.forEach { appendLine("• ${it.title} (${it.likelihood})") }
    appendLine()
    appendLine("Checklist de verificação:")
    guide.checklistSteps.forEachIndexed { i, step -> appendLine("${i + 1}. $step") }
    if (guide.relatedParts.isNotEmpty()) {
      appendLine()
      append("Peças relacionadas: ${guide.relatedParts.joinToString(", ")}")
    }
  }

  fun loadRecentSearches(context: Context): List<DefectSearchQuery> {
    val prefs = context.getSharedPreferences(PREFS_RECENT, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_RECENT_LIST, "").orEmpty()
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          DefectSearchQuery.deserialize(arr.optString(i))?.let { add(it) }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun saveRecentSearch(context: Context, query: DefectSearchQuery): List<DefectSearchQuery> {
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
