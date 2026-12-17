package com.liquidglass.dialer.incall

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telecom.Call
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.liquidglass.dialer.R
import com.liquidglass.dialer.data.Repos

object CallNotifier {
    private const val CH_INCOMING = "incoming_calls"
    private const val CH_ONGOING = "ongoing_calls"
    private const val NOTIF_ID = 4242

    const val ACTION_DECLINE = "com.liquidglass.dialer.action.DECLINE"
    const val ACTION_HANGUP = "com.liquidglass.dialer.action.HANGUP"
    const val EXTRA_ANSWER = "com.liquidglass.dialer.extra.ANSWER"

    private fun ensureChannels(nm: NotificationManager) {
        if (nm.getNotificationChannel(CH_INCOMING) == null) {
            val ch = NotificationChannel(CH_INCOMING, "Входящие вызовы", NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null) // рингтон играет система
            ch.enableVibration(false)
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_ONGOING) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH_ONGOING, "Текущий вызов", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    fun cancel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    fun update(ctx: Context, info: CallInfo?) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (info == null || info.state == Call.STATE_DISCONNECTED || info.state == Call.STATE_DISCONNECTING) {
            nm.cancel(NOTIF_ID)
            return
        }
        ensureChannels(nm)

        val looked = try { Repos.lookupByNumber(ctx, info.number).first } catch (e: Exception) { null }
        val title = looked ?: info.displayName ?: info.number.ifBlank { "Неизвестный номер" }
        val person = Person.Builder().setName(title).setImportant(true).build()
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        val openIntent = Intent(ctx, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val openPI = PendingIntent.getActivity(ctx, 0, openIntent, flags)

        val ringing = info.state == Call.STATE_RINGING
        val builder = NotificationCompat.Builder(ctx, if (ringing) CH_INCOMING else CH_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(title)
            .setContentText(info.number)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(openPI)

        if (ringing) {
            val answerIntent = Intent(ctx, InCallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_ANSWER, true)
            val answerPI = PendingIntent.getActivity(ctx, 1, answerIntent, flags)
            val declinePI = PendingIntent.getBroadcast(
                ctx, 2,
                Intent(ctx, CallActionReceiver::class.java).setAction(ACTION_DECLINE),
                flags
            )
            builder
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setFullScreenIntent(openPI, true)
                .setStyle(NotificationCompat.CallStyle.forIncomingCall(person, declinePI, answerPI))
        } else {
            val hangupPI = PendingIntent.getBroadcast(
                ctx, 3,
                Intent(ctx, CallActionReceiver::class.java).setAction(ACTION_HANGUP),
                flags
            )
            builder.setStyle(NotificationCompat.CallStyle.forOngoingCall(person, hangupPI))
            if (info.state == Call.STATE_ACTIVE && info.connectTime > 0) {
                builder.setUsesChronometer(true).setShowWhen(true).setWhen(info.connectTime)
            }
        }
        nm.notify(NOTIF_ID, builder.build())
    }
}
