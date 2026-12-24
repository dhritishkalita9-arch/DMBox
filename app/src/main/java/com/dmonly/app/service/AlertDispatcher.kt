package com.dmonly.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.dmonly.app.MainActivity
import com.dmonly.app.R
import com.dmonly.app.data.ExtractedMessage

class AlertDispatcher(private val context: Context) {

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Volatile
    private var channelVerified: Boolean = false

    fun ensureChannel() {
        if (channelVerified) return
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.priority_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.priority_channel_desc)
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            notificationManager.createNotificationChannel(channel)
        }
        channelVerified = true
    }

    fun dispatchAllowedBurst(
        sourceNotification: Notification?,
        allowedMessages: List<ExtractedMessage>,
        threadKey: String
    ): Boolean {
        if (allowedMessages.isEmpty()) return false
        if (!canPostNotifications()) return false
        ensureChannel()

        val lastMessage = allowedMessages.last()
        val avatar = sourceNotification?.let { extractAvatarBitmap(it) }
        val senderIcon = avatar?.let { IconCompat.createWithBitmap(it) }

        val userPerson = Person.Builder().setName("You").build()
        val style = NotificationCompat.MessagingStyle(userPerson)
        val conversationTitle = lastMessage.conversationTitle
        if (!conversationTitle.isNullOrBlank()) {
            style.setConversationTitle(conversationTitle)
            style.setGroupConversation(true)
        }

        for (msg in allowedMessages) {
            val senderPerson = Person.Builder()
                .setName(msg.sender)
                .apply {
                    if (senderIcon != null && msg.sender.equals(lastMessage.sender, ignoreCase = true)) {
                        setIcon(senderIcon)
                    }
                }
                .build()
            style.addMessage(msg.text, msg.timestampMs, senderPerson)
        }

        val contentIntent = sourceNotification?.contentIntent ?: createFallbackIntent()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_dmbox)
            .setColor(0xFF7A5CFF.toInt())
            .setStyle(style)
            .setContentTitle(
                if (!conversationTitle.isNullOrBlank()) {
                    "${lastMessage.sender} · $conversationTitle"
                } else {
                    lastMessage.sender
                }
            )
            .setContentText(lastMessage.text)
            .setWhen(lastMessage.timestampMs)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentIntent)
            .setGroup(GROUP_KEY)

        if (avatar != null) {
            builder.setLargeIcon(avatar)
        }

        // Preserve original Notification.Action entries containing RemoteInput for native Quick Reply.
        sourceNotification?.actions?.forEach { action ->
            val remoteInputs = action.remoteInputs
            if (!remoteInputs.isNullOrEmpty() && action.actionIntent != null) {
                val actionBuilder = NotificationCompat.Action.Builder(
                    R.drawable.ic_notif_dmbox,
                    action.title ?: "Reply",
                    action.actionIntent
                )
                    .setAllowGeneratedReplies(action.allowGeneratedReplies)
                    .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)

                for (ri in remoteInputs) {
                    val copied = RemoteInput.Builder(ri.resultKey)
                        .setLabel(ri.label)
                        .setChoices(ri.choices)
                        .setAllowFreeFormInput(ri.allowFreeFormInput)
                        .addExtras(ri.extras)
                        .build()
                    actionBuilder.addRemoteInput(copied)
                }
                builder.addAction(actionBuilder.build())
            }
        }

        val notificationId = (threadKey.hashCode() and 0x7FFFFFFF) + NOTIF_ID_OFFSET
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun createFallbackIntent(): PendingIntent {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SystemHealthChecker.INSTAGRAM_PACKAGE)
            ?: Intent(context, MainActivity::class.java)
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun extractAvatarBitmap(notification: Notification): Bitmap? {
        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        val personIcon = style?.messages?.lastOrNull()?.person?.icon
        if (personIcon != null) {
            try {
                val bitmap = drawableToBoundedBitmap(personIcon.loadDrawable(context))
                if (bitmap != null) return bitmap
            } catch (_: Exception) {
                // Fall through to largeIcon.
            }
        }

        val largeIcon: Icon? = notification.getLargeIcon()
        if (largeIcon != null) {
            try {
                val bitmap = drawableToBoundedBitmap(largeIcon.loadDrawable(context))
                if (bitmap != null) return bitmap
            } catch (_: Exception) {
                // Fall through to deprecated extra.
            }
        }

        @Suppress("DEPRECATION")
        val extraBitmap = notification.extras?.getParcelable<Bitmap>(Notification.EXTRA_LARGE_ICON)
        return extraBitmap?.let { boundBitmap(it) }
    }

    private fun drawableToBoundedBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return boundBitmap(drawable.bitmap)
        }
        val width = drawable.intrinsicWidth.coerceIn(48, MAX_AVATAR_PX)
        val height = drawable.intrinsicHeight.coerceIn(48, MAX_AVATAR_PX)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun boundBitmap(bitmap: Bitmap): Bitmap {
        if (bitmap.width <= MAX_AVATAR_PX && bitmap.height <= MAX_AVATAR_PX) return bitmap
        val ratio = minOf(
            MAX_AVATAR_PX.toFloat() / bitmap.width.toFloat(),
            MAX_AVATAR_PX.toFloat() / bitmap.height.toFloat()
        )
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    companion object {
        const val CHANNEL_ID = "dmonly_priority_dms"
        private const val GROUP_KEY = "com.dmonly.app.PRIORITY_DM_GROUP"
        private const val NOTIF_ID_OFFSET = 10_000
        private const val MAX_AVATAR_PX = 160
    }
}
