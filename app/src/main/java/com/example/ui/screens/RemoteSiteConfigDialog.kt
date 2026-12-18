package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.RemoteSiteConfig

@Composable
fun RemoteSiteConfigDialog(
  initialConfig: RemoteSiteConfig,
  isCloudSynced: Boolean,
  onDismiss: () -> Unit,
  onSave:
    (
      siteTitle: String,
      siteSubtitle: String,
      noticeText: String,
      latestVersionCode: Int,
      updateUrl: String,
      updateMessage: String,
    ) -> Unit,
) {
  var siteTitle by remember(initialConfig) { mutableStateOf(initialConfig.siteTitle) }
  var siteSubtitle by remember(initialConfig) { mutableStateOf(initialConfig.siteSubtitle) }
  var noticeText by remember(initialConfig) { mutableStateOf(initialConfig.noticeText) }
  var versionInput by
    remember(initialConfig) {
      mutableStateOf(
        initialConfig.latestVersionCode.coerceAtLeast(BuildConfig.VERSION_CODE).toString()
      )
    }
  var updateUrl by remember(initialConfig) { mutableStateOf(initialConfig.updateUrl) }
  var updateMessage by remember(initialConfig) { mutableStateOf(initialConfig.updateMessage) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Text("Live Notice & Remote Config")
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              if (isCloudSynced) {
                "Updates saved here appear instantly inside every user's app via Firebase • এখান থেকে আপডেট করলে সবার অ্যাপে সাথে সাথে দেখাবে।"
              } else {
                "Sign in with Admin Phone OTP first to publish live updates to everyone's app."
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }

        OutlinedTextField(
          value = noticeText,
          onValueChange = {
            noticeText = it.take(300)
            validationError = null
          },
          label = { Text("Live Public Notice • লাইভ নোটিশ") },
          placeholder = { Text("e.g. Payment settled every Saturday 5 PM") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("remote_notice_input"),
        )

        OutlinedTextField(
          value = siteTitle,
          onValueChange = {
            siteTitle = it.take(80)
            validationError = null
          },
          label = { Text("App Header Title (optional)") },
          placeholder = { Text("KajHisab • কাজহিসাব") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("remote_title_input"),
        )

        OutlinedTextField(
          value = siteSubtitle,
          onValueChange = {
            siteSubtitle = it.take(120)
            validationError = null
          },
          label = { Text("App Header Subtitle (optional)") },
          placeholder = { Text("Live Public Board • সবার জন্য খাতা") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("remote_subtitle_input"),
        )

        OutlinedTextField(
          value = versionInput,
          onValueChange = {
            versionInput = it.filter { ch -> ch.isDigit() }.take(6)
            validationError = null
          },
          label = { Text("Latest APK Version Code (Current: ${BuildConfig.VERSION_CODE})") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("remote_version_input"),
        )

        OutlinedTextField(
          value = updateUrl,
          onValueChange = {
            updateUrl = it.take(500)
            validationError = null
          },
          label = { Text("New APK Download Link (https://...)") },
          placeholder = { Text("https://...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("remote_update_url_input"),
        )

        OutlinedTextField(
          value = updateMessage,
          onValueChange = {
            updateMessage = it.take(200)
            validationError = null
          },
          label = { Text("Update Alert Message (optional)") },
          placeholder = { Text("New version available — tap to download") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("remote_update_message_input"),
        )

        validationError?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmedUrl = updateUrl.trim()
          if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://")) {
            validationError = "Download link must start with https://"
            return@Button
          }
          val ver = versionInput.toIntOrNull()?.coerceAtLeast(1) ?: BuildConfig.VERSION_CODE
          onSave(siteTitle, siteSubtitle, noticeText, ver, trimmedUrl, updateMessage)
        },
        modifier = Modifier.testTag("save_remote_config_button"),
      ) {
        Spacer(modifier = Modifier.width(2.dp))
        Text("Publish Live")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
