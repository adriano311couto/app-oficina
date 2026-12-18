package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class OsStatus(val label: String, val shortLabel: String) {
  ORCAMENTO("Orçamento / Aguard. Aprovação", "Orçamento"),
  APROVADO("Aprovado", "Aprovado"),
  EM_EXECUCAO("Em Execução", "Em Execução"),
  AGUARDANDO_PECA("Aguardando Peça", "Aguard. Peça"),
  PRONTO_ENTREGUE("Pronto / Entregue", "Entregue"),
  CANCELADO("Cancelado", "Cancelado");

  val isOpen: Boolean
    get() = this != PRONTO_ENTREGUE && this != CANCELADO
}

enum class ChecklistState(val label: String, val shortLabel: String) {
  OK("OK", "OK"),
  ATENCAO("Atenção", "Atenção"),
  CRITICO("Crítico", "Crítico"),
  NA("N/A", "N/A")
}

data class ChecklistItem(
  val id: String,
  val label: String,
  val category: String,
  val state: ChecklistState = ChecklistState.NA,
  val note: String = ""
)

enum class DamageType(val label: String, val symbol: String) {
  RISCO("Risco", "R"),
  AMASSADO("Amassado", "A"),
  TRINCA("Trinca", "T"),
  ITEM_SOLTO("Item solto", "S")
}

data class DamageMarker(
  val id: String,
  val xFraction: Float,
  val yFraction: Float,
  val zoneLabel: String,
  val type: DamageType,
  val note: String = ""
)

enum class StockMoveType(val label: String) {
  ENTRADA("Entrada (Compra)"),
  SAIDA_OS("Saída (OS)"),
  SAIDA_MANUAL("Saída Manual"),
  AJUSTE("Ajuste de Inventário")
}

enum class PaymentMethod(val label: String) {
  PIX("PIX"),
  DINHEIRO("Dinheiro"),
  DEBITO("Cartão Débito"),
  CREDITO("Cartão Crédito"),
  BOLETO("Boleto")
}

enum class TransactionType(val label: String) {
  RECEITA("Receita"),
  DESPESA("Despesa")
}

enum class TransactionStatus(val label: String) {
  PAGO("Pago / Recebido"),
  PENDENTE("Pendente")
}

enum class AppointmentStatus(val label: String) {
  CONFIRMADO("Confirmado"),
  PENDENTE("Pendente"),
  CONCLUIDO("Concluído"),
  CANCELADO("Cancelado")
}

enum class ThemeMode(val label: String) {
  SYSTEM("Sistema"),
  LIGHT("Claro"),
  DARK("Escuro")
}

enum class OsItemType(val label: String) {
  SERVICO("Mão de Obra"),
  PECA("Peça / Insumo")
}

object DefaultChecklistTemplates {
  fun createDefault(): List<ChecklistItem> = listOf(
    ChecklistItem("freios", "Sistema de Freios", "Segurança", ChecklistState.OK),
    ChecklistItem("pneus", "Pneus e Calibragem", "Segurança", ChecklistState.OK),
    ChecklistItem("suspensao", "Suspensão e Amortecedores", "Mecânica", ChecklistState.NA),
    ChecklistItem("oleo", "Óleo do Motor e Fluidos", "Motor", ChecklistState.OK),
    ChecklistItem("arrefecimento", "Sistema de Arrefecimento", "Motor", ChecklistState.NA),
    ChecklistItem("bateria", "Bateria e Carga Elétrica", "Elétrica", ChecklistState.OK),
    ChecklistItem("iluminacao", "Faróis, Lanternas e Setas", "Elétrica", ChecklistState.OK),
    ChecklistItem("lataria", "Lataria, Vidros e Retrovisores", "Carroceria", ChecklistState.OK),
    ChecklistItem("estepe", "Estepe, Macaco e Chave de Roda", "Acessórios", ChecklistState.OK),
    ChecklistItem("documentos", "CRLV e Itens no Painel", "Entrada", ChecklistState.OK)
  )
}

fun osStatusColor(status: OsStatus, dark: Boolean): Color = when (status) {
  OsStatus.ORCAMENTO -> if (dark) Color(0xFFFBBF24) else Color(0xFFD97706)
  OsStatus.APROVADO -> if (dark) Color(0xFF38BDF8) else Color(0xFF0284C7)
  OsStatus.EM_EXECUCAO -> if (dark) Color(0xFFFB923C) else Color(0xFFEA580C)
  OsStatus.AGUARDANDO_PECA -> if (dark) Color(0xFFC084FC) else Color(0xFF7C3AED)
  OsStatus.PRONTO_ENTREGUE -> if (dark) Color(0xFF34D399) else Color(0xFF059669)
  OsStatus.CANCELADO -> if (dark) Color(0xFFF87171) else Color(0xFFDC2626)
}

enum class UserRole(val label: String, val shortLabel: String) {
  SUPER_ADMIN("Administrador Geral", "Admin"),
  GERENTE("Gerente da Oficina", "Gerente"),
  CHEFE_OFICINA("Chefe de Oficina", "Chefe Ofic."),
  ATENDENTE("Consultor Técnico", "Consultor"),
  MECANICO("Mecânico", "Mecânico"),
  ESTOQUISTA("Estoquista", "Estoquista"),
  FINANCEIRO("Financeiro", "Financeiro");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: ATENDENTE
  }
}

object WorkshopPlans {
  val ALL = listOf("Básico", "Profissional", "Enterprise")
}

enum class SubscriptionStatus(val label: String, val shortLabel: String) {
  TRIAL("Em Teste (Trial)", "Trial"),
  ATIVO("Ativo", "Ativo"),
  BLOQUEADO("Bloqueado", "Bloqueado"),
  CANCELADO("Cancelado", "Cancelado");

  companion object {
    fun fromRaw(raw: String?): SubscriptionStatus =
      entries.firstOrNull { it.name == raw } ?: ATIVO
  }
}

