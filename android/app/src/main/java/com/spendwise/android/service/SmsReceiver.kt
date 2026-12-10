package com.spendwise.android.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.spendwise.android.SpendWiseApp
import com.spendwise.android.data.TransactionRepository
import com.spendwise.android.parser.UpiParsers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Optional bank SMS import. Google Play restricts SMS permissions;
 * money-management apps may qualify after policy review.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val repo = TransactionRepository((context.applicationContext as SpendWiseApp).database.transactions())

        CoroutineScope(Dispatchers.IO).launch {
            messages.forEach { sms ->
                val parsed = UpiParsers.parseSms(
                    sender = sms.displayOriginatingAddress,
                    body = sms.displayMessageBody,
                    receivedAtMs = sms.timestampMillis
                ) ?: return@forEach
                repo.saveParsed(parsed)
            }
        }
    }
}
