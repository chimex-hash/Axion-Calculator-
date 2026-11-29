package com.axion.precisioncalc.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.axion.precisioncalc.MainActivity
import com.axion.precisioncalc.R

object WidgetPromptHelper {
    private const val CHANNEL_ID = "axion_widget_tips"
    private const val NOTIFICATION_ID = 2026
    private const val PREFS_NAME = "axion_widget_prompt_prefs"
    private const val KEY_PROMPT_SHOWN = "widget_prompt_shown"

    fun maybeShowWidgetPrompt(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_PROMPT_SHOWN, false)) return

        prefs.edit().putBoolean(KEY_PROMPT_SHOWN, true).apply()
        showWidgetNotification(context)
    }

    fun showWidgetNotification(context: Context) {
        val appContext = context.applicationContext
        createNotificationChannel(appContext)

        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = MainActivity.ACTION_WIDGET_DEEP_LINK
            putExtra(MainActivity.EXTRA_WIDGET_TARGET, MainActivity.TARGET_CURRENCY)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            301,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle("Add Axion to your home screen")
            .setContentText("Pin the Axion widget for instant calculations without opening the app")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Widget Tips"
            val descriptionText = "Helpful tips to pin the Axion home screen widget"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun requestPinWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val myProvider = ComponentName(context, AxionQuickWidgetProvider::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                val successCallback = PendingIntent.getBroadcast(
                    context,
                    0,
                    Intent(context, AxionQuickWidgetProvider::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
                return
            }
        }
    }
}
