package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.local.WorkshopEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.SubscriptionStatus
import com.example.util.SecurityHelper
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoGestCoreTest {

  private lateinit var db: AppDatabase

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `password hashing uses unique salt and verifies correctly`() {
    val saltA = SecurityHelper.generateSalt()
    val saltB = SecurityHelper.generateSalt()
    assertNotEquals(saltA, saltB)

    val hashA = SecurityHelper.hashPassword("Oficina@2026", saltA)
    val hashB = SecurityHelper.hashPassword("Oficina@2026", saltB)
    assertNotEquals(hashA, hashB)

    assertTrue(SecurityHelper.verifyPassword("Oficina@2026", saltA, hashA))
    assertFalse(SecurityHelper.verifyPassword("SenhaErrada", saltA, hashA))
  }

  @Test
  fun `temporary password meets minimum complexity`() {
    val temp = SecurityHelper.generateTempPassword(8)
    assertEquals(8, temp.length)
    assertTrue(temp.any { it.isUpperCase() })
    assertTrue(temp.any { it.isLowerCase() })
    assertTrue(temp.any { it.isDigit() })
  }

  @Test
  fun `workshop trial expiration detection is accurate`() {
    val now = 1_700_000_000_000L
    val dayMs = 86_400_000L

    val activeTrial = WorkshopEntity(
      id = 10L,
      tradeName = "Oficina Teste",
      subscriptionStatus = SubscriptionStatus.TRIAL.name,
      trialStartDate = now,
      subscriptionDueDate = now + 7L * dayMs,
      everActivatedContract = false
    )
    assertTrue(activeTrial.isTrial())
    assertFalse(activeTrial.isSubscriptionExpired(now))
    assertEquals(7L, activeTrial.daysUntilDue(now))
    assertEquals("Teste: 7 dias", activeTrial.subscriptionStatusLabel(now))

    val expiringSoon = activeTrial.copy(subscriptionDueDate = now + 12L * 3_600_000L)
    assertTrue(expiringSoon.isExpiringWithin48h(now))
    assertFalse(expiringSoon.isSubscriptionExpired(now))

    val expiredTrial = activeTrial.copy(subscriptionDueDate = now - 1_000L)
    assertTrue(expiredTrial.isSubscriptionExpired(now))

    val blockedTrial = expiredTrial.copy(subscriptionStatus = SubscriptionStatus.BLOQUEADO.name)
    assertTrue(blockedTrial.isBlockedOrCanceled())
    assertEquals("Teste expirado", blockedTrial.subscriptionStatusLabel(now))
  }

  @Test
  fun `additive sync inserts missing records without overwriting existing ones`() = runTest {
    val dao = db.workshopDao()
    val workshop = WorkshopEntity(id = 1L, tradeName = "Matriz Original")
    assertEquals(1L, dao.insertWorkshopIgnore(workshop))
    assertEquals(-1L, dao.insertWorkshopIgnore(workshop.copy(tradeName = "Sobrescrita")))
    assertEquals("Matriz Original", dao.getWorkshopById(1L)?.tradeName)

    val customer = CustomerEntity(
      id = 50L,
      workshopId = 1L,
      name = "Carlos Silva",
      document = "12345678901",
      phone = "11999999999"
    )
    assertEquals(50L, dao.insertCustomerIgnore(customer))
    assertEquals(-1L, dao.insertCustomerIgnore(customer.copy(name = "Outro Nome")))
    assertEquals("Carlos Silva", dao.getCustomersByWorkshop(1L).first().name)

    val order = ServiceOrderEntity(
      id = 77L,
      workshopId = 1L,
      orderNumber = 1001,
      customerId = 50L,
      vehicleId = 1L,
      status = "ORCAMENTO"
    )
    assertEquals(77L, dao.insertServiceOrderIgnore(order))
    assertEquals(-1L, dao.insertServiceOrderIgnore(order.copy(status = "CANCELADO")))
    assertEquals("ORCAMENTO", dao.getServiceOrdersByWorkshop(1L).first().status)

    val tx = FinancialTransactionEntity(
      id = 88L,
      workshopId = 1L,
      type = "RECEITA",
      category = "OS",
      description = "OS #1001",
      amount = 450.0,
      paymentMethod = PaymentMethod.PIX.name,
      status = "PAGO"
    )
    assertEquals(88L, dao.insertTransactionIgnore(tx))
    assertEquals(-1L, dao.insertTransactionIgnore(tx.copy(amount = 0.0)))
    assertEquals(450.0, dao.getTransactionsByWorkshop(1L).first().amount, 0.001)
  }
}
