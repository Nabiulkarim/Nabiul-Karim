package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object OtpNotificationHelper {
  private const val CHANNEL_ID = "kajhisab_otp_channel"
  private const val NOTIFICATION_ID = 4101
  const val ACTION_AUTOFILL_OTP = "com.example.ACTION_AUTOFILL_OTP"
  const val EXTRA_OTP = "extra_otp"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.otp_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.otp_channel_desc)
            enableVibration(true)
            setShowBadge(true)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun canPostNotifications(context: Context): Boolean {
    return hasNotificationPermission(context) &&
      NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  @SuppressLint("MissingPermission")
  fun showOtpNotification(context: Context, mobile: String, otp: String): Boolean {
    ensureChannel(context)
    if (!canPostNotifications(context)) return false

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        context,
        101,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val autofillIntent =
      Intent(context, MainActivity::class.java).apply {
        action = ACTION_AUTOFILL_OTP
        putExtra(EXTRA_OTP, otp)
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val autofillPendingIntent =
      PendingIntent.getActivity(
        context,
        103,
        autofillIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val copyIntent =
      Intent(context, OtpCopyReceiver::class.java).apply {
        action = OtpCopyReceiver.ACTION_COPY_OTP
        putExtra(OtpCopyReceiver.EXTRA_OTP, otp)
      }
    val copyPendingIntent =
      PendingIntent.getBroadcast(
        context,
        102,
        copyIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_otp)
        .setContentTitle("KajHisab OTP: $otp")
        .setContentText("Login code for +91 $mobile • আপনার ওটিপি: $otp")
        .setStyle(
          NotificationCompat.BigTextStyle()
            .setBigContentTitle("KajHisab Verification • OTP: $otp")
            .bigText(
              "$otp is your 6-digit KajHisab login OTP for +91 $mobile.\nআপনার ৬ সংখ্যার ওটিপি: $otp (অটো-ফিল বা কপি করুন)"
            )
        )
        .setColor(0xFF0A6847.toInt())
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(openPendingIntent)
        .addAction(0, "Auto-Fill • অটো-ফিল", autofillPendingIntent)
        .addAction(0, "Copy OTP • কপি", copyPendingIntent)
        .build()

    return try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
      true
    } catch (_: SecurityException) {
      false
    }
  }

  fun cancelOtpNotification(context: Context) {
    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
  }
}
