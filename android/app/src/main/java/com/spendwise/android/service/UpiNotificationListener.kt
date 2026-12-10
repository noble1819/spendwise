package com.spendwise.android.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.spendwise.android.SpendWiseApp
import com.spendwise.android.data.TransactionRepository
import com.spendwise.android.parser.UpiParsers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Captures UPI payment notifications after the user grants notification access.
 * Does not use Accessibility Service. Incomplete notifications are stored for review.
 */
class UpiNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName
        if (!UpiParsers.supports(packageName)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString()
        val text = extras.getCharSequence("android.text")?.toString()
            ?: extras.getCharSequence("android.bigText")?.toString()

        val parsed = UpiParsers.parseNotification(
            packageName = packageName,
            title = title,
            text = text,
            receivedAtMs = sbn.postTime
        ) ?: return

        val repo = TransactionRepository((application as SpendWiseApp).database.transactions())
        scope.launch {
            repo.saveParsed(parsed)
        }
    }
}
