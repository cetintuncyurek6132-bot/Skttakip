package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.InventoryAuditEntity
import com.example.data.Product
import com.example.data.StockLog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyticsScreenRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testZone: ZoneId = ZoneId.of("Europe/Istanbul")

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun ciroTab_switchingToDailySalesDisplaysNonZeroSummaryAndHistory() {
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)
        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = dec1, revenue = 100_000.0, createdAt = dec1, updatedAt = dec1),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = dec5, revenue = 140_000.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 3, category = "DOLAP", auditDateMillis = dec5, revenue = 25_000.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 4, category = "GIDA DIŞI", auditDateMillis = dec1, revenue = 40_000.0, createdAt = dec1, updatedAt = dec1),
            InventoryAuditEntity(id = 5, category = "GIDA DIŞI", auditDateMillis = dec5, revenue = 60_000.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 6, category = "GIDA", auditDateMillis = millisFor(2026, 11, 20), revenue = 50_000.0, createdAt = millisFor(2026, 11, 20), updatedAt = millisFor(2026, 11, 20))
        )

        var deletedAudit: InventoryAuditEntity? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                AnalyticsScreen(
                    products = emptyList(),
                    stockLogs = emptyList(),
                    revenueAudits = audits,
                    onDeleteRevenueAudit = { deletedAudit = it },
                    onBackClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("analytics_revenue_tab_list").performScrollToIndex(3)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chart_mode_daily_sales").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Kategori Bazlı Günlük Satış").assertIsDisplayed()
        composeTestRule.onNodeWithTag("revenue_summary_badge").assertTextContains("+₺40.000", substring = true)
        assertTrue(composeTestRule.onAllNodesWithText("+₺0").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("analytics_revenue_tab_list").performScrollToIndex(4)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("view_all_revenue_history_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_filter_GIDA").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modal_delete_revenue_audit_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_revenue_audit").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, deletedAudit?.id)
    }

    @Test
    fun fireTab_displaysCorrectTotalsAndAppliesTimeFilter() {
        val now = System.currentTimeMillis()
        val products = listOf(
            Product(
                id = 1,
                barkod = "08690000123",
                urunKodu = "1001",
                urunAdi = "Yoğurt 500g",
                kategori = "Dolap",
                sktTarihi = now + (2 * 86400000L),
                stokAdedi = 6,
                fiyat = 50.0
            )
        )
        val logs = listOf(
            StockLog(id = 1, barcode = "8690000123", productName = "Yoğurt 500g", actionType = "SATIS", quantity = 3, sktDate = null, daysRemaining = null, timestamp = now - (2 * 86400000L)),
            StockLog(id = 2, barcode = "8690000123", productName = "Yoğurt 500g", actionType = "FIRE", quantity = 1, sktDate = null, daysRemaining = null, timestamp = now - (2 * 86400000L)),
            StockLog(id = 3, barcode = "8690000123", productName = "Yoğurt 500g", actionType = "SATIS", quantity = 4, sktDate = null, daysRemaining = null, timestamp = now - (15 * 86400000L))
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                AnalyticsScreen(
                    products = products,
                    stockLogs = logs,
                    revenueAudits = emptyList(),
                    onBackClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("analytics_tab_fire").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fire_kpi_sold_qty").assertTextContains("7")
        composeTestRule.onNodeWithTag("fire_kpi_fired_qty").assertTextContains("1")
        composeTestRule.onNodeWithTag("fire_saved_revenue_text").assertTextContains("₺350")
        composeTestRule.onNodeWithTag("fire_loss_cost_text").assertTextContains("₺50")

        composeTestRule.onNodeWithTag("fire_filter_7_days").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fire_kpi_sold_qty").assertTextContains("3")
        composeTestRule.onNodeWithTag("fire_saved_revenue_text").assertTextContains("₺150")
    }
}
