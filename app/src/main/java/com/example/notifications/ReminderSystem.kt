package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.OnceAWeekApp
import com.example.R
import com.example.data.DateScheduleUtils
import com.example.data.local.GroupEntity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.NotificationQuotePicker
import com.example.ui.i18n.notificationStringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class ReminderNotifier(private val context: Context) {
    companion object {
        const val CHANNEL_REMINDERS = "onceaweek_reminders"
        const val CHANNEL_SYNC = "onceaweek_sync"
        const val CHANNEL_APPROVAL = "onceaweek_approval"
        const val CHANNEL_MOMENTS = "onceaweek_moments"
        private const val PREFS_NAME = "onceaweek_prefs"
        private const val KEY_APP_LANGUAGE = "app_language"
    }

    private fun currentLanguage(): AppLanguage {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APP_LANGUAGE, "system")
        return AppLanguage.fromCode(raw)
    }

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val ns = notificationStringsFor(currentLanguage())
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                ns.channelRemindersName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = ns.channelRemindersDesc
                enableVibration(true)
            }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SYNC,
                ns.channelSyncName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = ns.channelSyncDesc
            }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_APPROVAL,
                ns.channelApprovalName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ns.channelApprovalDesc
            }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MOMENTS,
                ns.channelMomentsName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ns.channelMomentsDesc
                enableVibration(true)
            }
        )
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun showGroupReminderNotification(groupName: String, groupId: String) {
        if (!canPostNotifications()) return
        val lang = currentLanguage()
        val ns = notificationStringsFor(lang)
        val wittyText = NotificationQuotePicker.nextReminderQuote(context, lang, groupName)
        val notifId = ("reminder_$groupId").hashCode()

        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                putExtra("open_group_id", groupId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val composerIntent = PendingIntent.getActivity(
            context,
            notifId + 1,
            Intent(context, MainActivity::class.java).apply {
                putExtra("open_group_id", groupId)
                putExtra("open_composer", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(ns.reminderTitle(groupName))
            .setContentText(wittyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(wittyText))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, ns.reminderActionShare, composerIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notifId, notification) }
    }

    fun showApprovalRequestNotification(groupName: String, memberName: String, code: String) {
        if (!canPostNotifications()) return
        val ns = notificationStringsFor(currentLanguage())
        val body = ns.approvalBody(memberName, code)
        val notifId = (groupName + code).hashCode()
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_APPROVAL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(ns.approvalTitle(groupName))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notifId, notification) }
    }

    fun showNewMomentNotification(
        groupId: String,
        groupName: String,
        authorName: String,
        isVideo: Boolean,
        caption: String,
        postId: String,
        previewFile: File? = null
    ) {
        if (!canPostNotifications()) return
        val lang = currentLanguage()
        val ns = notificationStringsFor(lang)
        val notifId = ("moment_$postId").hashCode()
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                putExtra("open_group_id", groupId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val wittyLine = NotificationQuotePicker.nextIncomingMomentQuote(context, lang, authorName, groupName)
        val cleanCaption = caption.trim()
        val fullBody = if (cleanCaption.isNotEmpty()) {
            "$wittyLine\n„$cleanCaption“"
        } else {
            wittyLine
        }
        val mediaIcon = if (isVideo) "🎬" else "📸"

        val builder = NotificationCompat.Builder(context, CHANNEL_MOMENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$mediaIcon $authorName · $groupName")
            .setContentText(wittyLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, ns.newMomentActionOpen, openIntent)

        if (previewFile != null && previewFile.exists()) {
            val bitmap = runCatching {
                BitmapFactory.decodeFile(previewFile.absolutePath)
            }.getOrNull()
            if (bitmap != null) {
                builder
                    .setLargeIcon(bitmap)
                    .setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(bitmap)
                            .bigLargeIcon(null as android.graphics.Bitmap?)
                            .setSummaryText(fullBody)
                    )
            }
        }
        runCatching { NotificationManagerCompat.from(context).notify(notifId, builder.build()) }
    }

    fun showSampleIncomingMomentNotification(groupName: String, groupId: String) {
        val ns = notificationStringsFor(currentLanguage())
        showNewMomentNotification(
            groupId = groupId,
            groupName = groupName,
            authorName = ns.sampleAuthorName,
            isVideo = false,
            caption = "",
            postId = "test_${System.currentTimeMillis()}",
            previewFile = null
        )
    }

    fun showNewCommentNotification(
        groupId: String,
        groupName: String,
        authorName: String,
        text: String,
        commentId: String
    ) {
        if (!canPostNotifications()) return
        val ns = notificationStringsFor(currentLanguage())
        val notifId = ("comment_$commentId").hashCode()
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                putExtra("open_group_id", groupId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val body = "$authorName: ${text.take(180)}"
        val notification = NotificationCompat.Builder(context, CHANNEL_MOMENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("💬 ${ns.commentTitle(groupName)}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notifId, notification) }
    }
}

class ReminderScheduler(private val context: Context) {
    fun scheduleForGroup(group: GroupEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = DateScheduleUtils.nextReminderTriggerMillis(
            group.scheduleDaysCsv,
            group.scheduleHour,
            group.scheduleMinute
        )
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("group_id", group.id)
            putExtra("group_name", group.name)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            group.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelForGroup(groupId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            groupId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        )
        if (pi != null) alarmManager.cancel(pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val groupId = intent.getStringExtra("group_id") ?: return
        val groupName = intent.getStringExtra("group_name") ?: "Gruppe"
        ReminderNotifier(context).showGroupReminderNotification(groupName, groupId)

        // Reschedule next drop day
        val pendingResult = goAsync()
        val app = context.applicationContext as? OnceAWeekApp
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val group = app?.repository?.getGroupOnce(groupId)
                if (group != null) {
                    ReminderScheduler(context).scheduleForGroup(group)
                }
            }
            pendingResult.finish()
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? OnceAWeekApp
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val scheduler = ReminderScheduler(context)
                app?.repository?.getGroupsOnce()?.forEach { scheduler.scheduleForGroup(it) }
                val profile = app?.repository?.getProfileOnce()
                if (profile != null) {
                    app.startLocalServer(profile.serverPort)
                    com.example.network.SyncSlotScheduler.scheduleNextSlot(context)
                    com.example.network.BackgroundSyncWorker.schedule(context)
                }
            }
            pendingResult.finish()
        }
    }
}
