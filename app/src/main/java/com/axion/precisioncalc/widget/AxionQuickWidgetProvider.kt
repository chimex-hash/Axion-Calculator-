package com.axion.precisioncalc.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.axion.precisioncalc.MainActivity
import com.axion.precisioncalc.R
import com.axion.precisioncalc.data.PreferencesRepository
import com.axion.precisioncalc.data.QuickWidgetSnapshot
import com.axion.precisioncalc.domain.CurrencyEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AxionQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = try {
                    PreferencesRepository(appContext).readQuickWidgetSnapshot()
                } catch (_: Exception) {
                    QuickWidgetSnapshot(
                        currencyFrom = "USD",
                        currencyTo = "NGN",
                        cachedRates = CurrencyEngine.defaultUsdRates,
                        ratesUpdatedAt = "Offline baseline",
                        isLiveRateSource = false
                    )
                }

                val views = buildRemoteViews(appContext, snapshot)
                for (widgetId in appWidgetIds) {
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        snapshot: QuickWidgetSnapshot
    ): RemoteViews {
        val rateText = CurrencyEngine.formatPairRateSummary(
            fromCode = snapshot.currencyFrom,
            toCode = snapshot.currencyTo,
            ratesVsUsd = snapshot.cachedRates
        )
        val badgeText = if (snapshot.isLiveRateSource && snapshot.ratesUpdatedAt.isNotBlank()) {
            context.getString(R.string.widget_live_badge, snapshot.ratesUpdatedAt)
        } else {
            context.getString(R.string.widget_offline_badge)
        }

        val calcPendingIntent = createLaunchPendingIntent(
            context = context,
            requestCode = REQ_CALCULATOR,
            target = MainActivity.TARGET_CALCULATOR
        )
        val currencyPendingIntent = createLaunchPendingIntent(
            context = context,
            requestCode = REQ_CURRENCY,
            target = MainActivity.TARGET_CURRENCY
        )
        val scratchpadPendingIntent = createLaunchPendingIntent(
            context = context,
            requestCode = REQ_SCRATCHPAD,
            target = MainActivity.TARGET_EXPENSE_SCRATCHPAD
        )

        return RemoteViews(context.packageName, R.layout.widget_axion_quick).apply {
            setTextViewText(R.id.widget_rate_text, rateText)
            setTextViewText(R.id.widget_status_badge, badgeText)
            setOnClickPendingIntent(R.id.widget_rate_card, currencyPendingIntent)
            setOnClickPendingIntent(R.id.widget_btn_calculator, calcPendingIntent)
            setOnClickPendingIntent(R.id.widget_btn_currency, currencyPendingIntent)
            setOnClickPendingIntent(R.id.widget_btn_scratchpad, scratchpadPendingIntent)
        }
    }

    private fun createLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        target: String
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WIDGET_DEEP_LINK
            data = Uri.parse("axion://widget/$target")
            putExtra(MainActivity.EXTRA_WIDGET_TARGET, target)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQ_CALCULATOR = 101
        private const val REQ_CURRENCY = 102
        private const val REQ_SCRATCHPAD = 103

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, AxionQuickWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val updateIntent = Intent(appContext, AxionQuickWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appContext.sendBroadcast(updateIntent)
        }
    }
}
