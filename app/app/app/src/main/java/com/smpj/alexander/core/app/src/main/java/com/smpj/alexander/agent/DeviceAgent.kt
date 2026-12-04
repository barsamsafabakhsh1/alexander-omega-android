package com.smpj.alexander.agent

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.CalendarContract

class DeviceAgent(private val context: Context) {

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun batteryPercent(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    fun openApp(queryName: String): String {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val match = pm.queryIntentActivities(mainIntent, 0).firstOrNull {
            it.loadLabel(pm).toString().contains(queryName, ignoreCase = true)
        } ?: return "برنامهٔ «$queryName» روی گوشی پیدا نشد، فتاحی."

        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return "امکان باز کردن «$queryName» وجود ندارد."

        context.startActivity(launch)
        return "برنامهٔ ${match.loadLabel(pm)} باز شد."
    }

    fun createEvent(title: String): String {
        val start = System.currentTimeMillis() + 30 * 60_000L
        val end = start + 30 * 60_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "رویداد الکساندر" })
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "پنجره ثبت رویداد «$title» باز شد."
    }
}
