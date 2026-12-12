package com.stonic.airemote.action

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.stonic.airemote.data.StonicRepository
import com.stonic.airemote.model.ActionResult
import com.stonic.airemote.model.AssistantAction
import com.stonic.airemote.remote.PcRemoteClient
import java.net.URLEncoder

class ActionExecutor(
    private val context: Context,
    private val repository: StonicRepository,
    private val pcClient: PcRemoteClient = PcRemoteClient()
) {
    private var flashlightOn = false

    suspend fun execute(action: AssistantAction): ActionResult {
        return when (action) {
            is AssistantAction.MakeCall -> executeCall(action.target)
            is AssistantAction.SendSms -> executeSms(action.recipient, action.message)
            is AssistantAction.SendWhatsApp -> executeWhatsApp(action.recipient, action.message)
            is AssistantAction.PlayMusic -> executePlayMusic(action.query)
            is AssistantAction.OpenApp -> executeOpenApp(action.appName)
            is AssistantAction.AddTodo -> {
                repository.addTodo(action.task)
                ActionResult(
                    success = true,
                    spokenReply = "Added to your to-do list: ${action.task}",
                    summary = "To-Do added: ${action.task}"
                )
            }
            is AssistantAction.AddNote -> {
                repository.addNote(action.title, action.content)
                ActionResult(
                    success = true,
                    spokenReply = "Saved note: ${action.title}",
                    summary = "Note saved: ${action.title}"
                )
            }
            is AssistantAction.SetAlarm -> executeSetAlarm(action.hour, action.minute, action.label)
            is AssistantAction.SetTimer -> executeSetTimer(action.seconds, action.label)
            is AssistantAction.ToggleFlashlight -> executeFlashlight(action.enable)
            is AssistantAction.SearchWeb -> executeWebSearch(action.query)
            is AssistantAction.PcCommand -> executePcCommand(action.command)
            is AssistantAction.ChatReply -> ActionResult(
                success = true,
                spokenReply = action.reply,
                summary = "AI Reply"
            )
        }
    }

    private fun executeCall(target: String): ActionResult {
        val number = resolvePhoneNumber(target)
        if (number == null) {
            return ActionResult(
                success = false,
                spokenReply = "Could not find a phone number for $target. Make sure Contacts permission is granted.",
                summary = "Call failed: $target not found"
            )
        }

        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intentAction = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(intentAction, Uri.parse("tel:${Uri.encode(number)}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            val verb = if (hasCallPerm) "Calling" else "Opening dialer for"
            ActionResult(
                success = true,
                spokenReply = "$verb $target",
                summary = "$verb $target ($number)"
            )
        }.getOrElse { err ->
            ActionResult(
                success = false,
                spokenReply = "Unable to place call: ${err.localizedMessage}",
                summary = "Call error"
            )
        }
    }

    private fun executeSms(recipient: String, message: String): ActionResult {
        val number = resolvePhoneNumber(recipient)
        val hasSmsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (number != null && message.isNotBlank() && hasSmsPerm) {
            return runCatching {
                val smsManager = context.getSystemService(SmsManager::class.java)
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(number, null, parts, null, null)
                ActionResult(
                    success = true,
                    spokenReply = "Sent SMS to $recipient",
                    summary = "SMS sent to $recipient"
                )
            }.getOrElse {
                openSmsComposer(number, message, recipient)
            }
        }
        return openSmsComposer(number ?: recipient, message, recipient)
    }

    private fun openSmsComposer(numberOrName: String, message: String, display: String): ActionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(numberOrName)}")).apply {
            putExtra("sms_body", message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(
                success = true,
                spokenReply = "Opening message composer for $display",
                summary = "SMS composer: $display"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "Could not open SMS app.",
                summary = "SMS failed"
            )
        }
    }

    private fun executeWhatsApp(recipient: String, message: String): ActionResult {
        val number = resolvePhoneNumber(recipient)?.replace(Regex("[^+0-9]"), "")
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        val uri = if (!number.isNullOrBlank()) {
            Uri.parse("https://wa.me/${number.removePrefix("+")}?text=$encodedMsg")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encodedMsg")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(
                success = true,
                spokenReply = "Opening WhatsApp for $recipient",
                summary = "WhatsApp -> $recipient"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "WhatsApp could not be opened on this device.",
                summary = "WhatsApp unavailable"
            )
        }
    }

    private fun executePlayMusic(query: String): ActionResult {
        val searchQuery = query.trim()
        val mediaIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra("query", searchQuery)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val launchedMedia = runCatching {
            if (mediaIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mediaIntent)
                true
            } else false
        }.getOrDefault(false)

        if (launchedMedia) {
            val label = if (searchQuery.isEmpty()) "your music" else searchQuery
            return ActionResult(
                success = true,
                spokenReply = "Playing $label",
                summary = "Playing music: $label"
            )
        }

        val ytQuery = URLEncoder.encode(searchQuery.ifEmpty { "trending songs" }, "UTF-8")
        val fallback = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$ytQuery")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(fallback)
            ActionResult(
                success = true,
                spokenReply = "Searching YouTube for ${searchQuery.ifEmpty { "music" }}",
                summary = "YouTube music: ${searchQuery.ifEmpty { "music" }}"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "No music player found on this device.",
                summary = "Music playback failed"
            )
        }
    }

    private fun executeOpenApp(appName: String): ActionResult {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(launcherIntent, 0)
        val normalized = appName.trim().lowercase()

        val match = apps.firstOrNull { resolveInfo ->
            val label = resolveInfo.loadLabel(pm).toString().lowercase()
            label == normalized || label.contains(normalized) || normalized.contains(label)
        } ?: return ActionResult(
            success = false,
            spokenReply = "Could not find an app named $appName",
            summary = "App not found: $appName"
        )

        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        } ?: return ActionResult(
            success = false,
            spokenReply = "Cannot launch $appName",
            summary = "Cannot launch: $appName"
        )

        context.startActivity(launch)
        val resolvedLabel = match.loadLabel(pm).toString()
        return ActionResult(
            success = true,
            spokenReply = "Opening $resolvedLabel",
            summary = "Opened $resolvedLabel"
        )
    }

    private fun executeSetAlarm(hour: Int, minute: Int, label: String): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            val formatted = "%02d:%02d".format(hour, minute)
            ActionResult(
                success = true,
                spokenReply = "Alarm set for $formatted",
                summary = "Alarm $formatted"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "Could not set alarm on this device.",
                summary = "Alarm failed"
            )
        }
    }

    private fun executeSetTimer(seconds: Int, label: String): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(
                success = true,
                spokenReply = "Timer set for $seconds seconds",
                summary = "Timer ${seconds}s"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "Could not start timer.",
                summary = "Timer failed"
            )
        }
    }

    private fun executeFlashlight(enable: Boolean?): ActionResult {
        val cameraManager = context.getSystemService(CameraManager::class.java)
        return runCatching {
            val camId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ActionResult(
                success = false,
                spokenReply = "No flashlight hardware available.",
                summary = "No flashlight"
            )
            val next = enable ?: !flashlightOn
            cameraManager.setTorchMode(camId, next)
            flashlightOn = next
            val state = if (next) "on" else "off"
            ActionResult(
                success = true,
                spokenReply = "Flashlight turned $state",
                summary = "Flashlight $state"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "Unable to control flashlight.",
                summary = "Flashlight error"
            )
        }
    }

    private fun executeWebSearch(query: String): ActionResult {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(
                success = true,
                spokenReply = "Searching Google for $query",
                summary = "Search: $query"
            )
        }.getOrElse {
            ActionResult(
                success = false,
                spokenReply = "No browser found for search.",
                summary = "Search failed"
            )
        }
    }

    private suspend fun executePcCommand(command: String): ActionResult {
        val settings = repository.settings.value
        if (command.equals("status", ignoreCase = true) ||
            command.equals("status check", ignoreCase = true)
        ) {
            val status = pcClient.checkStatus(settings.pcHostUrl, settings.pcDisplayName)
            repository.updatePcStatus(status)
            return ActionResult(
                success = status.isOnline,
                spokenReply = if (status.isOnline) "Your PC is online." else "Your PC is currently offline.",
                summary = status.hostName
            )
        }

        val res = pcClient.sendCommand(settings.pcHostUrl, command)
        return res.fold(
            onSuccess = { msg ->
                ActionResult(
                    success = true,
                    spokenReply = msg,
                    summary = "PC: $command"
                )
            },
            onFailure = { err ->
                ActionResult(
                    success = false,
                    spokenReply = "PC remote is offline. ${err.localizedMessage ?: ""}".trim(),
                    summary = "PC offline"
                )
            }
        )
    }

    private fun resolvePhoneNumber(target: String): String? {
        val trimmed = target.trim()
        val digitsOnly = trimmed.replace(Regex("[\\s\\-()]"), "")
        if (digitsOnly.matches(Regex("^\\+?\\d{3,}$"))) {
            return digitsOnly
        }

        val hasContactsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContactsPerm) return null

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$trimmed%")

        context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (numberIndex >= 0) {
                    return cursor.getString(numberIndex)
                }
            }
        }
        return null
    }
}
