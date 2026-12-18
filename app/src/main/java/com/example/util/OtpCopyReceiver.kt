package com.example.util

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

class OtpCopyReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ACTION_COPY_OTP) return
    val otp = intent.getStringExtra(EXTRA_OTP)?.takeIf { it.isNotBlank() } ?: return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("KajHisab OTP", otp))
    Toast.makeText(context, "OTP $otp copied • ওটিপি কপি হয়েছে", Toast.LENGTH_SHORT).show()
  }

  companion object {
    const val ACTION_COPY_OTP = "com.example.ACTION_COPY_OTP"
    const val EXTRA_OTP = "extra_otp"
  }
}
