package com.example.data.remote

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object FirebaseClient {
  @Volatile private var persistenceConfigured = false

  fun isConfigured(context: Context): Boolean {
    val appCtx = context.applicationContext
    if (FirebaseApp.getApps(appCtx).isNotEmpty()) return true
    val initialized = runCatching { FirebaseApp.initializeApp(appCtx) }.getOrNull()
    return initialized != null || FirebaseApp.getApps(appCtx).isNotEmpty()
  }

  fun auth(context: Context): FirebaseAuth? {
    if (!isConfigured(context)) return null
    return runCatching { FirebaseAuth.getInstance() }.getOrNull()
  }

  fun firestore(context: Context): FirebaseFirestore? {
    val appCtx = context.applicationContext
    if (!isConfigured(appCtx)) return null
    return runCatching {
        val dbIdRes =
          appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
        val db =
          if (dbIdRes != 0) {
            val customId = appCtx.getString(dbIdRes).trim()
            if (customId.isNotEmpty() && customId != "(default)") {
              FirebaseFirestore.getInstance(customId)
            } else {
              FirebaseFirestore.getInstance()
            }
          } else {
            FirebaseFirestore.getInstance()
          }
        if (!persistenceConfigured) {
          synchronized(this) {
            if (!persistenceConfigured) {
              runCatching {
                val settings =
                  FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                db.firestoreSettings = settings
              }
              persistenceConfigured = true
            }
          }
        }
        db
      }
      .getOrNull()
  }

  fun toPhoneE164(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.startsWith("+")) {
      val digits = trimmed.drop(1).filter { it.isDigit() }
      return "+$digits"
    }
    val digits = trimmed.filter { it.isDigit() }
    return if (digits.length == 10) "+91$digits" else "+$digits"
  }

  fun toTenDigitMobile(phoneOrE164: String): String {
    val digits = phoneOrE164.filter { it.isDigit() }
    return if (digits.length > 10) digits.takeLast(10) else digits
  }
}

suspend fun <T> Task<T>.awaitTask(): T {
  return suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
      if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
      if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
      if (cont.isActive) cont.cancel()
    }
  }
}
