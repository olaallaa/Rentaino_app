package com.retaino.app.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.retaino.app.data.MediaStorage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/** Records audio with the microphone and hands the finished file to [onSaved]. */
@Composable
fun AudioRecorderDialog(media: MediaStorage, onSaved: (File) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var recording by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    fun startRecording() {
        val f = media.newRecordingFile()
        try {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
            else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = f
            seconds = 0
            error = null
            finished = false
            recording = true
        } catch (e: Exception) {
            f.delete()
            error = "Could not start recording."
        }
    }

    fun stopRecording() {
        val r = recorder ?: return
        try {
            r.stop()
            finished = true
        } catch (e: RuntimeException) {
            file?.delete()
            file = null
            finished = false
            error = "The recording was too short."
        }
        r.release()
        recorder = null
        recording = false
    }

    LaunchedEffect(recording) {
        while (recording) {
            delay(1000)
            seconds++
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder?.let {
                try {
                    it.stop()
                } catch (_: RuntimeException) {
                }
                it.release()
            }
            if (!saved) file?.delete()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!recording) onDismiss() },
        title = { Text("Record audio") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                )
                Text(
                    error ?: when {
                        !hasPermission -> "Retaino needs microphone permission to record."
                        recording -> "Recording\u2026"
                        finished -> "Recording ready."
                        else -> "Tap Start to begin."
                    },
                    color = if (error != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            when {
                !hasPermission -> TextButton(onClick = {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Allow microphone") }

                recording -> TextButton(onClick = { stopRecording() }) { Text("Stop") }

                finished -> TextButton(onClick = {
                    val f = file
                    if (f != null) {
                        saved = true
                        onSaved(f)
                    }
                }) { Text("Add to card") }

                else -> TextButton(onClick = { startRecording() }) { Text("Start") }
            }
        },
        dismissButton = {
            if (!recording) TextButton(onClick = onDismiss) { Text("Cancel" ) }
        }
    )
}
