package com.example.data

import com.example.data.local.AppointmentEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.JsonCodec
import com.example.data.local.MechanicEntity
import com.example.data.local.PartEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.ServiceOrderItemEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.UserEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopDao
import com.example.data.local.WorkshopEntity
import com.example.data.local.WorkshopSettingsEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.ChecklistItem
import com.example.data.model.ChecklistState
import com.example.data.model.DamageMarker
import com.example.data.model.DamageType
import com.example.data.model.OsItemType
import com.example.data.model.OsStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.StockMoveType
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserRole
import com.example.util.SecurityHelper

object SeedData {
  private const val DEFAULT_WARRANTY =
    "Garantia legal de 90 dias para mão de obra e peças fornecidas pela oficina, conforme Art. 26 do CDC. Não cobre desgaste natural ou mau uso."

  private fun createUser(
    workshopId: Long?,
    fullName: String,
    username: String,
    email: String,
    phone: String,
    role: UserRole,
    rawPassword: String
  ): UserEntity {
    val salt = SecurityHelper.generateSalt()
    val hash = SecurityHelper.hashPassword(rawPassword, salt)
    return UserEntity(
      workshopId = workshopId,
      fullName = fullName,
      username = username.trim().lowercase(),
      email = email,
      phone = phone,
      role = role.name,
      passwordSalt = salt,
      passwordHash = hash,
      active = true
    )
  }

  suspend fun seedWorkshopsAndUsersIfEmpty(dao: WorkshopDao): Pair<Long, Long> {
    val existingWorkshops = dao.getWorkshopsSnapshot()
    val w1Id: Long
    val w2Id: Long
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    if (existingWorkshops.isEmpty()) {
      w1Id = dao.insertWorkshop(
        WorkshopEntity(
          id = 1L,
          tradeName = "AutoGest Centro Automotivo",
          legalName = "AutoGest Serviços Mecânicos Ltda",
          cnpj = "42.815.930/0001-64",
          address = "Av. dos Bandeirantes, 1450 - São Paulo/SP",
          phone = "11987654321",
          email = "contato@autogest.com.br",
          plan = "Profissional",
          active = true,
          defaultLaborRate = 160.0,
          defaultWarrantyDays = 90,
          defaultWarrantyText = DEFAULT_WARRANTY,
          monthlyFee = 80.0,
          subscriptionDueDate = now + 18L * day,
          lastRenewedAt = now - 12L * day
        )
      )
      w2Id = dao.insertWorkshop(
        WorkshopEntity(
          id = 2L,
          tradeName = "TorqueSul Mecânica Especializada",
          legalName = "TorqueSul Oficina Automotiva ME",
          cnpj = "31.640.219/0001-08",
          address = "Rua Visconde do Rio Branco, 820 - Curitiba/PR",
          phone = "41998221144",
          email = "atendimento@torquesul.com.br",
          plan = "Básico",
          active = true,
          defaultLaborRate = 140.0,
          defaultWarrantyDays = 90,
          defaultWarrantyText = DEFAULT_WARRANTY,
          monthlyFee = 80.0,
          subscriptionDueDate = now + 3L * day,
          lastRenewedAt = now - 27L * day
        )
      )
    } else {
      w1Id = existingWorkshops.firstOrNull { it.id == 1L }?.id ?: existingWorkshops.first().id
      val second = existingWorkshops.firstOrNull { it.id == 2L }
      w2Id = second?.id ?: dao.insertWorkshop(
        WorkshopEntity(
          tradeName = "TorqueSul Mecânica Especializada",
          legalName = "TorqueSul Oficina Automotiva ME",
          cnpj = "31.640.219/0001-08",
          address = "Rua Visconde do Rio Branco, 820 - Curitiba/PR",
          phone = "41998221144",
          email = "atendimento@torquesul.com.br",
          plan = "Básico",
          active = true,
          defaultLaborRate = 140.0,
          defaultWarrantyDays = 90,
          defaultWarrantyText = DEFAULT_WARRANTY,
          monthlyFee = 80.0,
          subscriptionDueDate = now + 3L * day,
          lastRenewedAt = now - 27L * day
        )
      )
    }

    if (dao.getUsersSnapshot().isEmpty()) {
      dao.insertUser(
        createUser(
          workshopId = null,
          fullName = "Administrador da Plataforma",
          username = "admin",
          email = "admin@autogest.com.br",
          phone = "11999990000",
          role = UserRole.SUPER_ADMIN,
          rawPassword = "admin123"
        )
      )
      dao.insertUser(
        createUser(
          workshopId = w1Id,
          fullName = "Fernando Duarte",
          username = "gerente",
          email = "gerente@autogest.com.br",
          phone = "11987654321",
          role = UserRole.GERENTE,
          rawPassword = "1234"
        )
      )
      dao.insertUser(
        createUser(
          workshopId = w1Id,
          fullName = "Camila Rocha",
          username = "atendente",
          email = "camila@autogest.com.br",
          phone = "11988112233",
          role = UserRole.ATENDENTE,
          rawPassword = "1234"
        )
      )
      dao.insertUser(
        createUser(
          workshopId = w1Id,
          fullName = "Ricardo Mendes",
          username = "ricardo",
          email = "ricardo@autogest.com.br",
          phone = "11984321100",
          role = UserRole.MECANICO,
          rawPassword = "1234"
        )
      )
      dao.insertUser(
        createUser(
          workshopId = w2Id,
          fullName = "Diego Almeida",
          username = "torquesul",
          email = "diego@torquesul.com.br",
          phone = "41998221144",
          role = UserRole.GERENTE,
          rawPassword = "1234"
        )
      )
    }

    return w1Id to w2Id
  }

  suspend fun populate(dao: WorkshopDao, resetSettings: Boolean = false) {
    if (resetSettings || dao.getSettings() == null) {
      val existingTheme = dao.getSettings()?.themeMode ?: "SYSTEM"
      dao.saveSettings(WorkshopSettingsEntity(themeMode = existingTheme, lastLoggedUserId = null))
    }

    val (w1Id, w2Id) = seedWorkshopsAndUsersIfEmpty(dao)
    populateWorkshop1(dao, w1Id)
    populateWorkshop2(dao, w2Id)
  }

  suspend fun populateSingleWorkshopDemo(dao: WorkshopDao, workshopId: Long) {
    if (workshopId == 2L) {
      populateWorkshop2(dao, workshopId)
    } else {
      populateWorkshop1(dao, workshopId)
    }
  }

  suspend fun populateWorkshop1(dao: WorkshopDao, workshopId: Long = 1L) {
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    val day = 86_400_000L

    val m1 = dao.insertMechanic(
      MechanicEntity(
        workshopId = workshopId,
        name = "Ricardo Mendes",
        cpf = "214.883.409-51",
        phone = "11984321100",
        specialty = "Freios & Suspensão",
        commissionPercent = 35.0,
        hourlyRate = 95.0,
        active = true,
        notes = "Mecânico sênior — líder da baia 1 e 2.",
        createdAt = now - 120 * day
      )
    )
    val m2 = dao.insertMechanic(
      MechanicEntity(
        workshopId = workshopId,
        name = "Lucas Ferreira",
        cpf = "389.120.774-20",
        phone = "11971239988",
        specialty = "Motor & Câmbio",
        commissionPercent = 30.0,
        hourlyRate = 85.0,
        active = true,
        notes = "Especialista em correia dentada e diagnóstico.",
        createdAt = now - 90 * day
      )
    )
    val m3 = dao.insertMechanic(
      MechanicEntity(
        workshopId = workshopId,
        name = "Marcos Antônio Silva",
        cpf = "445.901.662-09",
        phone = "11966004455",
        specialty = "Elétrica & Injeção",
        commissionPercent = 32.0,
        hourlyRate = 90.0,
        active = true,
        notes = "Responsável por scanners, baterias e ar-condicionado.",
        createdAt = now - 75 * day
      )
    )

    val c1 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "Carlos Eduardo Silva",
        document = "324.819.650-12",
        phone = "11991234567",
        email = "carlos.silva@email.com",
        address = "Rua Augusta, 890 - Consolação, SP",
        notes = "Cliente fidelidade desde 2023. Prefere contato via WhatsApp.",
        createdAt = now - 60 * day
      )
    )
    val c2 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "Mariana Souza Oliveira",
        document = "412.509.788-05",
        phone = "11988776655",
        email = "mariana.oliveira@email.com",
        address = "Rua das Palmeiras, 215 - Pinheiros, SP",
        notes = "Costuma agendar revisões semestrais.",
        createdAt = now - 45 * day
      )
    )
    val c3 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = true,
        name = "Transportadora Rápido Sul Ltda",
        document = "18.492.301/0001-77",
        phone = "1134567890",
        email = "frota@rapidosul.com.br",
        address = "Av. Marginal Tietê, 3200 - Barra Funda, SP",
        notes = "Frota comercial com faturamento no boleto 15 dias.",
        createdAt = now - 90 * day
      )
    )
    val c4 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "João Pedro Santos",
        document = "289.114.330-91",
        phone = "11977442211",
        email = "joao.pedro@email.com",
        address = "Rua Vergueiro, 1410 - Vila Mariana, SP",
        notes = "Trouxe óleo próprio na última troca.",
        createdAt = now - 25 * day
      )
    )
    val c5 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "Ana Paula Costa",
        document = "503.671.892-40",
        phone = "11965558899",
        email = "ana.costa@email.com",
        address = "Alameda Santos, 540 - Jardins, SP",
        notes = "Solicita foto das peças antigas antes do descarte.",
        createdAt = now - 15 * day
      )
    )

    val v1 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c1, plate = "BRA2E19", brand = "Volkswagen",
        model = "Gol 1.6 MSI", year = "2021", color = "Prata Sirius", fuelType = "Flex",
        chassis = "9BWAB45U0MT123456", renavam = "01245678901", currentKm = 54200
      )
    )
    val v2 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c2, plate = "ABC-1234", brand = "Toyota",
        model = "Corolla XEi 2.0", year = "2019", color = "Branco Pérola", fuelType = "Flex",
        chassis = "9BRBLWHE0K0123457", renavam = "01198765432", currentKm = 78650
      )
    )
    val v3 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c3, plate = "QXT4B82", brand = "Fiat",
        model = "Strada Endurance 1.4", year = "2022", color = "Branco Banchisa", fuelType = "Flex",
        chassis = "9BD281A24N0987654", renavam = "01322446688", currentKm = 96400
      )
    )
    val v4 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c4, plate = "RFJ8A01", brand = "Chevrolet",
        model = "Onix Turbo LT", year = "2023", color = "Cinza Satin", fuelType = "Flex",
        chassis = "9BGEN48B0PG445566", renavam = "01455667788", currentKm = 28900
      )
    )
    val v5 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c5, plate = "KLM-9087", brand = "Hyundai",
        model = "HB20 Comfort 1.0", year = "2018", color = "Preto Onix", fuelType = "Flex",
        chassis = "9BHBG51CAJP778899", renavam = "01033445566", currentKm = 64100
      )
    )

    val pOleo = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "LUB-5W30-1L", name = "Óleo 5W30 100% Sintético",
        category = "Lubrificantes", brandApplication = "Castrol Magnatec / Flex Universal",
        unit = "L", costPrice = 34.0, salePrice = 59.0, currentStock = 24.0, minStock = 10.0
      )
    )
    val pFiltroOleo = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "FLT-OLE-042", name = "Filtro de Óleo Blindado",
        category = "Filtros", brandApplication = "Tecfil / VW, Fiat, GM",
        unit = "UN", costPrice = 18.0, salePrice = 38.0, currentStock = 3.0, minStock = 6.0
      )
    )
    val pPastilha = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "FRE-PAS-118", name = "Jogo Pastilha de Freio Dianteira",
        category = "Freios", brandApplication = "Cobreq / Gol, Onix, HB20",
        unit = "JG", costPrice = 72.0, salePrice = 149.0, currentStock = 2.0, minStock = 4.0
      )
    )
    val pCorreia = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "MOT-COR-305", name = "Kit Correia Dentada + Tensor",
        category = "Motor", brandApplication = "Gates / VW EA111, Fiat Fire",
        unit = "KIT", costPrice = 145.0, salePrice = 279.0, currentStock = 0.0, minStock = 2.0
      )
    )
    val pFiltroAr = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "FLT-CAB-210", name = "Filtro de Ar de Cabine",
        category = "Filtros", brandApplication = "Mann / Corolla, Civic, HB20",
        unit = "UN", costPrice = 22.0, salePrice = 49.0, currentStock = 11.0, minStock = 4.0
      )
    )
    val pVela = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "IGN-VEL-409", name = "Jogo de Velas Iridium (4 un)",
        category = "Ignição", brandApplication = "NGK / Toyota, Hyundai",
        unit = "JG", costPrice = 118.0, salePrice = 215.0, currentStock = 5.0, minStock = 2.0
      )
    )
    val pBateria = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "ELE-BAT-60A", name = "Bateria 60Ah Selada",
        category = "Elétrica", brandApplication = "Moura / Universal",
        unit = "UN", costPrice = 310.0, salePrice = 489.0, currentStock = 4.0, minStock = 2.0
      )
    )
    val pAmort = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "SUS-AMO-712", name = "Amortecedor Dianteiro (Par)",
        category = "Suspensão", brandApplication = "Cofap / Strada, Palio",
        unit = "PAR", costPrice = 390.0, salePrice = 680.0, currentStock = 2.0, minStock = 2.0
      )
    )

    dao.insertStockMovement(
      StockMovementEntity(
        workshopId = workshopId, partId = pOleo, moveType = StockMoveType.ENTRADA.name,
        quantity = 28.0, note = "NF 004192 - Distribuidora Paulista", timestamp = now - 8 * day
      )
    )
    dao.insertStockMovement(
      StockMovementEntity(
        workshopId = workshopId, partId = pFiltroOleo, moveType = StockMoveType.ENTRADA.name,
        quantity = 6.0, note = "Compra reposição mensal", timestamp = now - 6 * day
      )
    )
    dao.insertStockMovement(
      StockMovementEntity(
        workshopId = workshopId, partId = pCorreia, moveType = StockMoveType.SAIDA_MANUAL.name,
        quantity = 1.0, note = "Utilizado em revisão externa", timestamp = now - 2 * day
      )
    )

    val checklist1 = listOf(
      ChecklistItem("freios", "Sistema de Freios", "Segurança", ChecklistState.CRITICO, "Pastilhas no limite"),
      ChecklistItem("pneus", "Pneus e Calibragem", "Segurança", ChecklistState.OK),
      ChecklistItem("suspensao", "Suspensão e Amortecedores", "Mecânica", ChecklistState.OK),
      ChecklistItem("oleo", "Óleo do Motor e Fluidos", "Motor", ChecklistState.ATENCAO, "Próximo do vencimento"),
      ChecklistItem("arrefecimento", "Sistema de Arrefecimento", "Motor", ChecklistState.OK),
      ChecklistItem("bateria", "Bateria e Carga Elétrica", "Elétrica", ChecklistState.OK),
      ChecklistItem("iluminacao", "Faróis, Lanternas e Setas", "Elétrica", ChecklistState.OK),
      ChecklistItem("lataria", "Lataria, Vidros e Retrovisores", "Carroceria", ChecklistState.ATENCAO, "Risco porta direita"),
      ChecklistItem("estepe", "Estepe, Macaco e Chave de Roda", "Acessórios", ChecklistState.OK),
      ChecklistItem("documentos", "CRLV e Itens no Painel", "Entrada", ChecklistState.OK)
    )
    val damages1 = listOf(
      DamageMarker("d1", 0.78f, 0.42f, "Porta Dianteira Dir.", DamageType.RISCO, "Risco superficial de 15cm"),
      DamageMarker("d2", 0.50f, 0.14f, "Para-choque Dianteiro", DamageType.AMASSADO, "Leve marca inferior")
    )

    val os1 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1001, customerId = c1, vehicleId = v1, mechanicId = m1,
        status = OsStatus.EM_EXECUCAO.name, entryKm = 54200, fuelLevelPercent = 65,
        entryDate = now - 5 * hour, estimatedDelivery = now + 4 * hour,
        customerComplaint = "Barulho metálico ao frear e revisão de óleo dos 55 mil km.",
        technicalDiagnosis = "Pastilhas dianteiras com 1,5mm de material. Óleo escurecido com viscosidade reduzida.",
        checklistJson = JsonCodec.encodeChecklist(checklist1),
        damagesJson = JsonCodec.encodeDamages(damages1),
        generalDiscount = 25.0,
        notes = "Cliente avisado sobre prazo de entrega às 18h.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = true,
        createdAt = now - 5 * hour, updatedAt = now - 1 * hour
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.SERVICO.name, description = "Troca de óleo e filtro do motor", quantity = 1.0, unitPrice = 90.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.SERVICO.name, description = "Substituição de pastilhas dianteiras + sangria", quantity = 1.0, unitPrice = 160.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.PECA.name, partId = pOleo, description = "Óleo 5W30 100% Sintético", quantity = 4.0, unitPrice = 59.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.PECA.name, partId = pFiltroOleo, description = "Filtro de Óleo Blindado", quantity = 1.0, unitPrice = 38.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.PECA.name, partId = pPastilha, description = "Jogo Pastilha de Freio Dianteira", quantity = 1.0, unitPrice = 149.0)
      )
    )

    val os2 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1002, customerId = c2, vehicleId = v2, mechanicId = m3,
        status = OsStatus.ORCAMENTO.name, entryKm = 78650, fuelLevelPercent = 40,
        entryDate = now - 36 * hour, estimatedDelivery = now + 2 * day,
        customerComplaint = "Motor falhando na partida fria e ar-condicionado com odor forte.",
        technicalDiagnosis = "Velas com eletrodo gasto. Filtro de cabine saturado. Recomendado limpeza de bicos.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = false,
        createdAt = now - 36 * hour, updatedAt = now - 32 * hour
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.SERVICO.name, description = "Diagnóstico eletrônico e troca de velas", quantity = 1.0, unitPrice = 180.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.SERVICO.name, description = "Higienização de ar-condicionado", quantity = 1.0, unitPrice = 120.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.PECA.name, partId = pVela, description = "Jogo de Velas Iridium (4 un)", quantity = 1.0, unitPrice = 215.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.PECA.name, partId = pFiltroAr, description = "Filtro de Ar de Cabine", quantity = 1.0, unitPrice = 49.0)
      )
    )

    val os3 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1003, customerId = c3, vehicleId = v3, mechanicId = m2,
        status = OsStatus.AGUARDANDO_PECA.name, entryKm = 96400, fuelLevelPercent = 80,
        entryDate = now - 2 * day, estimatedDelivery = now + 1 * day,
        customerComplaint = "Revisão preventiva da frota — barulho na dianteira e correia próxima do prazo.",
        technicalDiagnosis = "Necessária troca do kit correia dentada (em falta no estoque) e par de amortecedores dianteiros.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = false,
        createdAt = now - 2 * day, updatedAt = now - 10 * hour
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os3, itemType = OsItemType.SERVICO.name, description = "Troca de correia dentada e amortecedores", quantity = 2.0, unitPrice = 160.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os3, itemType = OsItemType.PECA.name, partId = pCorreia, description = "Kit Correia Dentada + Tensor", quantity = 1.0, unitPrice = 279.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os3, itemType = OsItemType.PECA.name, partId = pAmort, description = "Amortecedor Dianteiro (Par)", quantity = 1.0, unitPrice = 680.0)
      )
    )

    val os4 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1004, customerId = c4, vehicleId = v4, mechanicId = m1,
        status = OsStatus.PRONTO_ENTREGUE.name, entryKm = 28900, fuelLevelPercent = 55,
        entryDate = now - 6 * hour, estimatedDelivery = now - 1 * hour,
        customerComplaint = "Troca de óleo com óleo fornecido pelo cliente e checagem geral.",
        technicalDiagnosis = "Realizada troca com óleo trazido pelo cliente. Bateria com tensão nominal OK.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = true,
        createdAt = now - 6 * hour, updatedAt = now - 30 * 60_000L
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os4, itemType = OsItemType.SERVICO.name, description = "Mão de obra troca de óleo e revisão", quantity = 1.0, unitPrice = 110.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os4, itemType = OsItemType.PECA.name, partId = null, suppliedByCustomer = true, description = "Óleo 5W30 (Fornecido pelo cliente)", quantity = 4.0, unitPrice = 0.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os4, itemType = OsItemType.PECA.name, partId = pFiltroOleo, description = "Filtro de Óleo Blindado", quantity = 1.0, unitPrice = 38.0)
      )
    )

    val os5 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1005, customerId = c5, vehicleId = v5, mechanicId = m3,
        status = OsStatus.APROVADO.name, entryKm = 64100, fuelLevelPercent = 30,
        entryDate = now - 3 * hour, estimatedDelivery = now + 1 * day,
        customerComplaint = "Carro não liga pela manhã, painel piscando.",
        technicalDiagnosis = "Bateria com apenas 9.8V em repouso (célula morta). Alternador carregando 14.1V normalmente.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = false,
        createdAt = now - 3 * hour, updatedAt = now - 2 * hour
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os5, itemType = OsItemType.SERVICO.name, description = "Teste de alternador e instalação de bateria", quantity = 1.0, unitPrice = 80.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os5, itemType = OsItemType.PECA.name, partId = pBateria, description = "Bateria 60Ah Selada", quantity = 1.0, unitPrice = 489.0)
      )
    )

    val os6 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 1006, customerId = c1, vehicleId = v1, mechanicId = m1,
        status = OsStatus.PRONTO_ENTREGUE.name, entryKm = 46800, fuelLevelPercent = 70,
        entryDate = now - 14 * day, estimatedDelivery = now - 13 * day,
        customerComplaint = "Alinhamento e balanceamento antes de viagem.",
        technicalDiagnosis = "Convergência dianteira corrigida e 4 rodas balanceadas.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = true,
        createdAt = now - 14 * day, updatedAt = now - 13 * day
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os6, itemType = OsItemType.SERVICO.name, description = "Alinhamento 3D e balanceamento", quantity = 1.0, unitPrice = 180.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os6, itemType = OsItemType.SERVICO.name, description = "Troca de óleo e filtro do motor", quantity = 1.0, unitPrice = 90.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os6, itemType = OsItemType.PECA.name, partId = pOleo, description = "Óleo 5W30 100% Sintético", quantity = 4.0, unitPrice = 59.0)
      )
    )

    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS #1004 - João Pedro Santos (Onix Turbo)", amount = 148.0,
        paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
        serviceOrderId = os4, dueDate = now, paidDate = now, timestamp = now - 25 * 60_000L
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS #1006 - Carlos Eduardo Silva (Gol 1.6)", amount = 506.0,
        paymentMethod = PaymentMethod.CREDITO.name, status = TransactionStatus.PAGO.name,
        serviceOrderId = os6, dueDate = now - 13 * day, paidDate = now - 13 * day, timestamp = now - 13 * day
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS #1001 - Carlos Eduardo Silva (Previsão)", amount = 648.0,
        paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PENDENTE.name,
        serviceOrderId = os1, dueDate = now, timestamp = now - 2 * hour
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Compra de Peças",
        description = "NF 4192 - Distribuidora Paulista (Óleo/Filtros)", amount = 1060.0,
        paymentMethod = PaymentMethod.BOLETO.name, status = TransactionStatus.PAGO.name,
        dueDate = now - 5 * day, paidDate = now - 5 * day, timestamp = now - 5 * day
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Aluguel / Estrutura",
        description = "Energia elétrica e água da oficina", amount = 485.0,
        paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PENDENTE.name,
        dueDate = now + 4 * day, timestamp = now - 3 * day
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS #1003 - Rápido Sul Ltda (Faturado)", amount = 1279.0,
        paymentMethod = PaymentMethod.BOLETO.name, status = TransactionStatus.PENDENTE.name,
        serviceOrderId = os3, dueDate = now + 10 * day, timestamp = now - 1 * day
      )
    )
    seedMonthlyFinanceHistory(dao, workshopId, isSecondary = false)

    dao.insertAppointment(
      AppointmentEntity(
        workshopId = workshopId, customerId = c1, vehicleId = v1,
        serviceType = "Entrega OS #1001", dateTime = now + 4 * hour,
        status = AppointmentStatus.CONFIRMADO.name,
        notes = "Revisão de freios e troca de óleo concluídos até as 18h."
      )
    )
    dao.insertAppointment(
      AppointmentEntity(
        workshopId = workshopId, customerId = c2, vehicleId = v2,
        serviceType = "Revisão Preventiva", dateTime = now + 1 * day,
        status = AppointmentStatus.PENDENTE.name,
        notes = "Confirmar aprovação do orçamento #1002 antes da compra das peças."
      )
    )
    dao.insertAppointment(
      AppointmentEntity(
        workshopId = workshopId, customerId = c5, vehicleId = v5,
        serviceType = "Troca de Bateria", dateTime = now + 2 * hour,
        status = AppointmentStatus.CONFIRMADO.name,
        notes = "Veículo já na baia elétrica."
      )
    )
    dao.insertAppointment(
      AppointmentEntity(
        workshopId = workshopId, customerNameFallback = "Roberto Almeida",
        vehicleDescFallback = "Honda Civic G10 • FGH3J21",
        serviceType = "Alinhamento e Troca de Óleo", dateTime = now + 2 * day,
        status = AppointmentStatus.CONFIRMADO.name,
        notes = "Primeira visita — cadastro na recepção."
      )
    )
  }

  suspend fun populateWorkshop2(dao: WorkshopDao, workshopId: Long = 2L) {
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    val day = 86_400_000L

    val m1 = dao.insertMechanic(
      MechanicEntity(
        workshopId = workshopId,
        name = "Diego Almeida",
        cpf = "519.220.844-12",
        phone = "41998221144",
        specialty = "Injeção & Câmbio CVT",
        commissionPercent = 35.0,
        hourlyRate = 100.0,
        active = true,
        notes = "Responsável técnico TorqueSul.",
        createdAt = now - 80 * day
      )
    )
    val m2 = dao.insertMechanic(
      MechanicEntity(
        workshopId = workshopId,
        name = "Rafael Souza",
        cpf = "602.118.490-07",
        phone = "41991237766",
        specialty = "Alinhamento & Suspensão",
        commissionPercent = 28.0,
        hourlyRate = 80.0,
        active = true,
        notes = "Especialista em SUVs e direção elétrica.",
        createdAt = now - 40 * day
      )
    )

    val c1 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "Fernanda Lima",
        document = "418.772.905-60",
        phone = "41999114422",
        email = "fernanda.lima@email.com",
        address = "Rua Mateus Leme, 1290 - Curitiba/PR",
        notes = "Cliente da unidade TorqueSul.",
        createdAt = now - 35 * day
      )
    )
    val c2 = dao.insertCustomer(
      CustomerEntity(
        workshopId = workshopId,
        isCompany = false,
        name = "Pedro Henrique Alves",
        document = "309.554.112-88",
        phone = "41988445511",
        email = "pedro.alves@email.com",
        address = "Av. Sete de Setembro, 4120 - Curitiba/PR",
        notes = "Faz revisão a cada 10.000 km.",
        createdAt = now - 20 * day
      )
    )

    val v1 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c1, plate = "JKL5M22", brand = "Honda",
        model = "Fit EX 1.5 CVT", year = "2020", color = "Azul Boreal", fuelType = "Flex",
        chassis = "93HGK5860LZ112233", renavam = "01566778899", currentKm = 49300
      )
    )
    val v2 = dao.insertVehicle(
      VehicleEntity(
        workshopId = workshopId, customerId = c2, plate = "OPQ-8841", brand = "Jeep",
        model = "Compass Longitude", year = "2021", color = "Cinza Granite", fuelType = "Flex",
        chassis = "988675123MK334455", renavam = "01677889900", currentKm = 61800
      )
    )

    val pOleoCvt = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "TS-CVT-1L", name = "Fluido Transmissão CVT",
        category = "Lubrificantes", brandApplication = "Honda / Nissan / Toyota",
        unit = "L", costPrice = 68.0, salePrice = 115.0, currentStock = 12.0, minStock = 4.0
      )
    )
    val pDisco = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "TS-FRE-204", name = "Par Disco de Freio Ventilado",
        category = "Freios", brandApplication = "Fremax / Compass, Renegade",
        unit = "PAR", costPrice = 240.0, salePrice = 420.0, currentStock = 1.0, minStock = 2.0
      )
    )
    val pFiltroComb = dao.insertPart(
      PartEntity(
        workshopId = workshopId, sku = "TS-FLT-901", name = "Filtro de Combustível Flex",
        category = "Filtros", brandApplication = "Mahle / Universal Flex",
        unit = "UN", costPrice = 21.0, salePrice = 45.0, currentStock = 8.0, minStock = 3.0
      )
    )

    val os1 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 2001, customerId = c1, vehicleId = v1, mechanicId = m1,
        status = OsStatus.EM_EXECUCAO.name, entryKm = 49300, fuelLevelPercent = 50,
        entryDate = now - 3 * hour, estimatedDelivery = now + 5 * hour,
        customerComplaint = "Troca preventiva do fluido CVT dos 50 mil km.",
        technicalDiagnosis = "Fluido com leve escurecimento. Necessária troca de 4L com limpeza de cárter.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = false,
        createdAt = now - 3 * hour, updatedAt = now - 1 * hour
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.SERVICO.name, description = "Troca técnica de fluido CVT", quantity = 1.0, unitPrice = 260.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os1, itemType = OsItemType.PECA.name, partId = pOleoCvt, description = "Fluido Transmissão CVT", quantity = 4.0, unitPrice = 115.0)
      )
    )

    val os2 = dao.insertServiceOrder(
      ServiceOrderEntity(
        workshopId = workshopId, orderNumber = 2002, customerId = c2, vehicleId = v2, mechanicId = m2,
        status = OsStatus.PRONTO_ENTREGUE.name, entryKm = 61800, fuelLevelPercent = 75,
        entryDate = now - 2 * day, estimatedDelivery = now - 1 * day,
        customerComplaint = "Vibração no volante ao frear em rodovia.",
        technicalDiagnosis = "Discos dianteiros empenados. Substituição concluída e teste de rodagem OK.",
        warrantyDays = 90, warrantyText = DEFAULT_WARRANTY,
        excludeClientPartWarranty = true, stockDeducted = true,
        createdAt = now - 2 * day, updatedAt = now - 1 * day
      )
    )
    dao.insertServiceOrderItems(
      listOf(
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.SERVICO.name, description = "Substituição de discos e alinhamento", quantity = 1.0, unitPrice = 290.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.PECA.name, partId = pDisco, description = "Par Disco de Freio Ventilado", quantity = 1.0, unitPrice = 420.0),
        ServiceOrderItemEntity(workshopId = workshopId, orderId = os2, itemType = OsItemType.PECA.name, partId = pFiltroComb, description = "Filtro de Combustível Flex", quantity = 1.0, unitPrice = 45.0)
      )
    )

    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS #2002 - Pedro Henrique Alves (Compass)", amount = 755.0,
        paymentMethod = PaymentMethod.CREDITO.name, status = TransactionStatus.PAGO.name,
        serviceOrderId = os2, dueDate = now - 1 * day, paidDate = now - 1 * day, timestamp = now - 1 * day
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Aluguel / Estrutura",
        description = "Aluguel galpão TorqueSul", amount = 1850.0,
        paymentMethod = PaymentMethod.BOLETO.name, status = TransactionStatus.PENDENTE.name,
        dueDate = now + 5 * day, timestamp = now - 2 * day
      )
    )
    seedMonthlyFinanceHistory(dao, workshopId, isSecondary = true)

    dao.insertAppointment(
      AppointmentEntity(
        workshopId = workshopId, customerId = c1, vehicleId = v1,
        serviceType = "Entrega OS #2001", dateTime = now + 5 * hour,
        status = AppointmentStatus.CONFIRMADO.name,
        notes = "Confirmar nível do fluido CVT frio antes da entrega."
      )
    )
  }

  suspend fun seedDefaultMechanicsIfEmpty(dao: WorkshopDao) {
    val existing = dao.getMechanicsSnapshot()
    if (existing.isNotEmpty()) return
    val (w1Id, _) = seedWorkshopsAndUsersIfEmpty(dao)
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    val m1 = dao.insertMechanic(
      MechanicEntity(
        workshopId = w1Id, name = "Ricardo Mendes", cpf = "214.883.409-51", phone = "11984321100",
        specialty = "Freios & Suspensão", commissionPercent = 35.0, hourlyRate = 95.0,
        active = true, notes = "Mecânico sênior — líder da baia 1 e 2.", createdAt = now - 120 * day
      )
    )
    val m2 = dao.insertMechanic(
      MechanicEntity(
        workshopId = w1Id, name = "Lucas Ferreira", cpf = "389.120.774-20", phone = "11971239988",
        specialty = "Motor & Câmbio", commissionPercent = 30.0, hourlyRate = 85.0,
        active = true, notes = "Especialista em correia dentada e diagnóstico.", createdAt = now - 90 * day
      )
    )
    val m3 = dao.insertMechanic(
      MechanicEntity(
        workshopId = w1Id, name = "Marcos Antônio Silva", cpf = "445.901.662-09", phone = "11966004455",
        specialty = "Elétrica & Injeção", commissionPercent = 32.0, hourlyRate = 90.0,
        active = true, notes = "Responsável por scanners, baterias e ar-condicionado.", createdAt = now - 75 * day
      )
    )
    val ids = listOf(m1, m2, m3)
    dao.getServiceOrdersSnapshot().forEachIndexed { idx, order ->
      if (order.mechanicId == null) {
        dao.updateServiceOrder(order.copy(mechanicId = ids[idx % ids.size]))
      }
    }
  }

  suspend fun seedMonthlyHistoryIfOnlyRecent(dao: WorkshopDao) {
    val workshops = dao.getWorkshopsSnapshot()
    val twentyDaysAgo = System.currentTimeMillis() - 20L * 86_400_000L
    workshops.forEachIndexed { idx, ws ->
      val txs = dao.getTransactionsByWorkshop(ws.id)
      val hasOldHistory = txs.any { it.dueDate < twentyDaysAgo }
      if (txs.isNotEmpty() && !hasOldHistory) {
        seedMonthlyFinanceHistory(dao, ws.id, isSecondary = idx > 0)
      }
    }
  }

  private suspend fun seedMonthlyFinanceHistory(
    dao: WorkshopDao,
    workshopId: Long,
    isSecondary: Boolean
  ) {
    fun monthDate(monthsAgo: Int, dayOfMonth: Int): Long {
      return java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.MONTH, -monthsAgo)
        val maxDay = getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        set(java.util.Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
        set(java.util.Calendar.HOUR_OF_DAY, 14)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }.timeInMillis
    }

    val scale = if (isSecondary) 0.72 else 1.0
    val monthlyEntries = listOf(
      // monthsAgo, revOS, revBalcao, revFleet, expParts, expRent, expPayroll, expUtils
      Triple(5, listOf(5800.0, 1450.0, 2100.0), listOf(2900.0, 2200.0, 1850.0, 520.0)),
      Triple(4, listOf(6400.0, 1680.0, 1950.0), listOf(3100.0, 2200.0, 1900.0, 490.0)),
      Triple(3, listOf(5350.0, 1290.0, 2400.0), listOf(2750.0, 2200.0, 1900.0, 560.0)),
      Triple(2, listOf(7600.0, 2150.0, 2680.0), listOf(3420.0, 2200.0, 2100.0, 540.0)),
      Triple(1, listOf(8450.0, 1920.0, 3100.0), listOf(3680.0, 2200.0, 2250.0, 585.0))
    )

    monthlyEntries.forEach { (monthsAgo, revenues, expenses) ->
      val dRev1 = monthDate(monthsAgo, 6)
      val dRev2 = monthDate(monthsAgo, 15)
      val dRev3 = monthDate(monthsAgo, 24)
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
          description = "Fechamento quinzenal de OS (${if (monthsAgo == 1) "Mês anterior" else "$monthsAgo meses atrás"})",
          amount = revenues[0] * scale, paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
          dueDate = dRev1, paidDate = dRev1, timestamp = dRev1
        )
      )
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Venda de Peças",
          description = "Trocas rápidas e peças balcão",
          amount = revenues[1] * scale, paymentMethod = PaymentMethod.CREDITO.name, status = TransactionStatus.PAGO.name,
          dueDate = dRev2, paidDate = dRev2, timestamp = dRev2
        )
      )
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Contratos / Frotas",
          description = "Manutenção preventiva de frota mensal",
          amount = revenues[2] * scale, paymentMethod = PaymentMethod.BOLETO.name, status = TransactionStatus.PAGO.name,
          dueDate = dRev3, paidDate = dRev3, timestamp = dRev3
        )
      )

      val dExp1 = monthDate(monthsAgo, 8)
      val dExp2 = monthDate(monthsAgo, 10)
      val dExp3 = monthDate(monthsAgo, 20)
      val dExp4 = monthDate(monthsAgo, 25)
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Compra de Peças",
          description = "Reposição distribuidora e insumos",
          amount = expenses[0] * scale, paymentMethod = PaymentMethod.BOLETO.name, status = TransactionStatus.PAGO.name,
          dueDate = dExp1, paidDate = dExp1, timestamp = dExp1
        )
      )
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Aluguel / Estrutura",
          description = "Aluguel do galpão da oficina",
          amount = expenses[1] * scale, paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
          dueDate = dExp2, paidDate = dExp2, timestamp = dExp2
        )
      )
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Comissões / Equipe",
          description = "Comissões mensais dos mecânicos",
          amount = expenses[2] * scale, paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
          dueDate = dExp3, paidDate = dExp3, timestamp = dExp3
        )
      )
      dao.insertTransaction(
        FinancialTransactionEntity(
          workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Energia / Água / Net",
          description = "Contas de consumo e internet",
          amount = expenses[3] * scale, paymentMethod = PaymentMethod.DEBITO.name, status = TransactionStatus.PAGO.name,
          dueDate = dExp4, paidDate = dExp4, timestamp = dExp4
        )
      )
    }

    // Also add current-month historical OS receipts so the current bar is well-balanced
    val curDay = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
    val dCur1 = monthDate(0, (curDay - 4).coerceAtLeast(1))
    val dCur2 = monthDate(0, (curDay - 2).coerceAtLeast(1))
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Ordem de Serviço",
        description = "OS concluídas na semana — revisões",
        amount = (if (isSecondary) 2950.0 else 4820.0), paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
        dueDate = dCur1, paidDate = dCur1, timestamp = dCur1
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.RECEITA.name, category = "Contratos / Frotas",
        description = "Manutenção frota local — mês atual",
        amount = (if (isSecondary) 1600.0 else 2350.0), paymentMethod = PaymentMethod.DEBITO.name, status = TransactionStatus.PAGO.name,
        dueDate = dCur2, paidDate = dCur2, timestamp = dCur2
      )
    )
    dao.insertTransaction(
      FinancialTransactionEntity(
        workshopId = workshopId, type = TransactionType.DESPESA.name, category = "Comissões / Equipe",
        description = "Adiantamento comissões da equipe",
        amount = (if (isSecondary) 980.0 else 1420.0), paymentMethod = PaymentMethod.PIX.name, status = TransactionStatus.PAGO.name,
        dueDate = dCur2, paidDate = dCur2, timestamp = dCur2
      )
    )
  }
}
