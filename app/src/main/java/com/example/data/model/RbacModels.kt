package com.example.data.model

import org.json.JSONObject

/**
 * Módulos controlados por matriz RBAC no Painel Administrativo.
 */
enum class AppModule(val label: String, val shortLabel: String) {
  ORDENS_SERVICO("Ordens de Serviço", "OS"),
  CLIENTES_FROTA("Clientes e Frotas", "Clientes"),
  ESTOQUE("Estoque e Compras", "Estoque"),
  FINANCEIRO("Financeiro e Caixa", "Financeiro"),
  EQUIPE("Equipes e Mecânicos", "Equipe"),
  RELATORIOS("Relatórios e Exportação", "Relatórios"),
  USUARIOS("Usuários e Permissões", "Usuários"),
  CONFIGURACOES("Configurações da Unidade", "Config.")
}

data class ModulePermission(
  val canView: Boolean = false,
  val canCreate: Boolean = false,
  val canEdit: Boolean = false,
  val canDelete: Boolean = false,
  val canApproveDiscount: Boolean = false,
  val canExport: Boolean = false
) {
  fun hasAnyAction(): Boolean =
    canView || canCreate || canEdit || canDelete || canApproveDiscount || canExport
}

object RbacDefaults {
  fun fullAccess() = ModulePermission(
    canView = true,
    canCreate = true,
    canEdit = true,
    canDelete = true,
    canApproveDiscount = true,
    canExport = true
  )

  fun defaultDiscountLimit(role: UserRole): Double = when (role) {
    UserRole.SUPER_ADMIN -> 100.0
    UserRole.GERENTE -> 25.0
    UserRole.CHEFE_OFICINA -> 15.0
    UserRole.FINANCEIRO -> 10.0
    UserRole.ATENDENTE -> 8.0
    UserRole.ESTOQUISTA -> 0.0
    UserRole.MECANICO -> 0.0
  }

  fun defaultCanViewFinancials(role: UserRole): Boolean = when (role) {
    UserRole.SUPER_ADMIN, UserRole.GERENTE, UserRole.FINANCEIRO, UserRole.ATENDENTE -> true
    UserRole.CHEFE_OFICINA, UserRole.ESTOQUISTA, UserRole.MECANICO -> false
  }

  fun defaultMatrix(role: UserRole): Map<AppModule, ModulePermission> = when (role) {
    UserRole.SUPER_ADMIN -> AppModule.entries.associateWith { fullAccess() }
    UserRole.GERENTE -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, true, true, true, true, true),
      AppModule.CLIENTES_FROTA to ModulePermission(true, true, true, true, false, true),
      AppModule.ESTOQUE to ModulePermission(true, true, true, false, false, true),
      AppModule.FINANCEIRO to ModulePermission(true, true, true, false, true, true),
      AppModule.EQUIPE to ModulePermission(true, true, true, false, false, true),
      AppModule.RELATORIOS to ModulePermission(true, false, false, false, false, true),
      AppModule.USUARIOS to ModulePermission(true, true, true, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(true, false, true, false, false, false)
    )
    UserRole.CHEFE_OFICINA -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, true, true, false, true, true),
      AppModule.CLIENTES_FROTA to ModulePermission(true, false, false, false, false, false),
      AppModule.ESTOQUE to ModulePermission(true, true, true, false, false, false),
      AppModule.FINANCEIRO to ModulePermission(false, false, false, false, false, false),
      AppModule.EQUIPE to ModulePermission(true, false, true, false, false, false),
      AppModule.RELATORIOS to ModulePermission(true, false, false, false, false, true),
      AppModule.USUARIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(false, false, false, false, false, false)
    )
    UserRole.ATENDENTE -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, true, true, false, false, true),
      AppModule.CLIENTES_FROTA to ModulePermission(true, true, true, false, false, true),
      AppModule.ESTOQUE to ModulePermission(true, false, false, false, false, false),
      AppModule.FINANCEIRO to ModulePermission(true, true, false, false, false, false),
      AppModule.EQUIPE to ModulePermission(true, false, false, false, false, false),
      AppModule.RELATORIOS to ModulePermission(true, false, false, false, false, false),
      AppModule.USUARIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(false, false, false, false, false, false)
    )
    UserRole.ESTOQUISTA -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, false, false, false, false, false),
      AppModule.CLIENTES_FROTA to ModulePermission(false, false, false, false, false, false),
      AppModule.ESTOQUE to ModulePermission(true, true, true, false, false, true),
      AppModule.FINANCEIRO to ModulePermission(false, false, false, false, false, false),
      AppModule.EQUIPE to ModulePermission(false, false, false, false, false, false),
      AppModule.RELATORIOS to ModulePermission(true, false, false, false, false, true),
      AppModule.USUARIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(false, false, false, false, false, false)
    )
    UserRole.FINANCEIRO -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, false, false, false, true, true),
      AppModule.CLIENTES_FROTA to ModulePermission(true, false, true, false, false, true),
      AppModule.ESTOQUE to ModulePermission(true, false, false, false, false, true),
      AppModule.FINANCEIRO to ModulePermission(true, true, true, true, true, true),
      AppModule.EQUIPE to ModulePermission(true, false, false, false, false, true),
      AppModule.RELATORIOS to ModulePermission(true, false, false, false, false, true),
      AppModule.USUARIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(false, false, false, false, false, false)
    )
    UserRole.MECANICO -> mapOf(
      AppModule.ORDENS_SERVICO to ModulePermission(true, false, true, false, false, false),
      AppModule.CLIENTES_FROTA to ModulePermission(false, false, false, false, false, false),
      AppModule.ESTOQUE to ModulePermission(true, false, false, false, false, false),
      AppModule.FINANCEIRO to ModulePermission(false, false, false, false, false, false),
      AppModule.EQUIPE to ModulePermission(false, false, false, false, false, false),
      AppModule.RELATORIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.USUARIOS to ModulePermission(false, false, false, false, false, false),
      AppModule.CONFIGURACOES to ModulePermission(false, false, false, false, false, false)
    )
  }

  fun encode(matrix: Map<AppModule, ModulePermission>): String {
    val root = JSONObject()
    AppModule.entries.forEach { module ->
      val perm = matrix[module] ?: ModulePermission()
      root.put(
        module.name,
        JSONObject()
          .put("v", perm.canView)
          .put("c", perm.canCreate)
          .put("e", perm.canEdit)
          .put("d", perm.canDelete)
          .put("a", perm.canApproveDiscount)
          .put("x", perm.canExport)
      )
    }
    return root.toString()
  }

  fun decode(raw: String, fallbackRole: UserRole): Map<AppModule, ModulePermission> {
    val defaults = defaultMatrix(fallbackRole)
    if (raw.isBlank()) return defaults
    return runCatching {
      val root = JSONObject(raw)
      AppModule.entries.associateWith { module ->
        val obj = root.optJSONObject(module.name)
        val def = defaults[module] ?: ModulePermission()
        if (obj == null) def
        else ModulePermission(
          canView = obj.optBoolean("v", def.canView),
          canCreate = obj.optBoolean("c", def.canCreate),
          canEdit = obj.optBoolean("e", def.canEdit),
          canDelete = obj.optBoolean("d", def.canDelete),
          canApproveDiscount = obj.optBoolean("a", def.canApproveDiscount),
          canExport = obj.optBoolean("x", def.canExport)
        )
      }
    }.getOrDefault(defaults)
  }

  fun countGrantedPermissions(matrix: Map<AppModule, ModulePermission>): Int =
    matrix.values.sumOf { p ->
      (if (p.canView) 1 else 0) +
        (if (p.canCreate) 1 else 0) +
        (if (p.canEdit) 1 else 0) +
        (if (p.canDelete) 1 else 0) +
        (if (p.canApproveDiscount) 1 else 0) +
        (if (p.canExport) 1 else 0)
    }
}

enum class ApprovalType(val label: String) {
  DESCONTO("Desconto acima do limite"),
  EXCLUSAO("Exclusão de registro"),
  AJUSTE_ESTOQUE("Ajuste de estoque"),
  CANCELAMENTO_OS("Cancelamento de OS")
}

enum class ApprovalStatus(val label: String) {
  PENDENTE("Pendente"),
  APROVADA("Aprovada"),
  REJEITADA("Rejeitada")
}
