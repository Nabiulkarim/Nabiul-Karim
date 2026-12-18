package com.example.data.remote

import android.app.Activity
import android.content.Context
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

sealed interface PhoneOtpSendEvent {
  data class CodeSent(
    val verificationId: String,
    val resendingToken: PhoneAuthProvider.ForceResendingToken,
    val phoneE164: String,
  ) : PhoneOtpSendEvent

  data class AutoVerified(val user: FirebaseUser) : PhoneOtpSendEvent

  data class Failed(val message: String) : PhoneOtpSendEvent
}

object FirebasePhoneAuthService {
  fun sendOtp(
    activity: Activity,
    rawMobile: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onEvent: (PhoneOtpSendEvent) -> Unit,
  ) {
    val auth = FirebaseClient.auth(activity)
    if (auth == null) {
      onEvent(
        PhoneOtpSendEvent.Failed(
          "Firebase is not configured yet. Add app/google-services.json first."
        )
      )
      return
    }
    val phoneE164 = FirebaseClient.toPhoneE164(rawMobile)

    val callbacks =
      object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
          auth
            .signInWithCredential(credential)
            .addOnSuccessListener { result ->
              val user = result.user
              if (user != null) {
                onEvent(PhoneOtpSendEvent.AutoVerified(user))
              } else {
                onEvent(PhoneOtpSendEvent.Failed("Phone verification completed without user"))
              }
            }
            .addOnFailureListener { ex ->
              onEvent(
                PhoneOtpSendEvent.Failed(
                  ex.localizedMessage ?: "Auto verification sign-in failed"
                )
              )
            }
        }

        override fun onVerificationFailed(exception: FirebaseException) {
          val msg =
            exception.localizedMessage
              ?: "Firebase Phone OTP failed. Verify SHA-1 & Phone Auth in Firebase Console."
          onEvent(PhoneOtpSendEvent.Failed(msg))
        }

        override fun onCodeSent(
          verificationId: String,
          token: PhoneAuthProvider.ForceResendingToken,
        ) {
          onEvent(
            PhoneOtpSendEvent.CodeSent(
              verificationId = verificationId,
              resendingToken = token,
              phoneE164 = phoneE164,
            )
          )
        }
      }

    val builder =
      PhoneAuthOptions.newBuilder(auth)
        .setPhoneNumber(phoneE164)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
      builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
  }

  suspend fun verifyOtpCode(
    context: Context,
    verificationId: String,
    smsCode: String,
  ): Result<FirebaseUser> {
    val auth =
      FirebaseClient.auth(context)
        ?: return Result.failure(IllegalStateException("Firebase is not configured"))
    return runCatching {
      val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
      val result = auth.signInWithCredential(credential).awaitTask()
      result.user ?: error("Phone sign-in succeeded without user profile")
    }
  }

  fun currentUser(context: Context): FirebaseUser? {
    return FirebaseClient.auth(context)?.currentUser
  }

  fun signOut(context: Context) {
    runCatching { FirebaseClient.auth(context)?.signOut() }
  }
}
