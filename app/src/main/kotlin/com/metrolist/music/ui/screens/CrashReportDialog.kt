package com.metrolist.music.ui.screens

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.metrolist.music.ui.component.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.utils.CrashReporter

@Composable
fun CrashReportDialog(report: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    fun finish() { CrashReporter.deletePending(context); onDismiss() }
    fun copyReport() {
        val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Huni crash report", report))
        Toast.makeText(context, "Crash report copied", Toast.LENGTH_SHORT).show()
        finish()
    }
    fun shareAsFile() {
        val result = CrashReporter.shareFile(context, report)
        if (result.isSuccess) {
            finish()
        } else {
            Toast.makeText(context, "Could not share the crash report file", Toast.LENGTH_SHORT).show()
        }
    }
    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onSuccess { finish() }
            .onFailure { Toast.makeText(context, "Could not open the app", Toast.LENGTH_SHORT).show() }
    }
    AlertDialog(
        onDismissRequest = ::finish,
        title = { Text("Huni crashed last time") },
        text = {
            Column {
                Text("Send a redacted crash report to help fix the issue? The full report is saved on this device.")
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide preview" else "Show preview") }
                if (expanded) {
                    Text(report, fontSize = 11.sp, modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()).padding(4.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = ::shareAsFile) { Text("Share as file") }
        },
        dismissButton = {
            Column {
                TextButton(onClick = ::copyReport) { Text("Copy") }
                TextButton(onClick = { open(Intent(Intent.ACTION_VIEW, CrashReporter.githubUri(report))) }) { Text("Report on GitHub") }
                TextButton(onClick = { open(Intent(Intent.ACTION_SENDTO, CrashReporter.emailUri(report))) }) { Text("Email instead") }
                TextButton(onClick = ::finish) { Text("Dismiss") }
            }
        },
    )
}
