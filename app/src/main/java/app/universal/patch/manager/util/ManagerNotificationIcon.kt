package app.universal.patch.manager.util

import android.app.Notification
import android.content.Context
import app.universal.patch.manager.R

fun Notification.Builder.applyManagerNotificationIcon(context: Context): Notification.Builder =
    setSmallIcon(R.drawable.ic_notification_status)
        .setColor(context.getColor(R.color.notification_icon_tint))
