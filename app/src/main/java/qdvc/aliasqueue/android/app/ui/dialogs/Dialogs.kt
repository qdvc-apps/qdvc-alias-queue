package qdvc.aliasqueue.android.app.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.ui.components.AddressText
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.util.AliasParsing
import qdvc.aliasqueue.android.app.util.Messages

/*
 * Haptics in dialogs (spec A9): the control that opened the dialog gave a tap;
 * here the commit gives Confirm, or Reject where it throws something away.
 * Cancelling changes nothing, so it is silent.
 */

/**
 * "What is this alias for?" The service field is focused straight away, so at a
 * front desk it is: tap the alias, type the hotel's name, done. The service may
 * be left blank and filled in later from the Used tab.
 */
@Composable
fun MarkUsedDialog(
    alias: Alias,
    onConfirm: (service: String, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    var service by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val confirm = { haptics.confirm(); onConfirm(service, note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark as used") },
        text = {
            Column {
                AddressText(
                    alias.address,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = service,
                    onValueChange = { service = it },
                    label = { Text("Used for") },
                    placeholder = { Text("e.g. Harbourview Hotel") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                // Requested from inside the dialog's own content, after the field
                // carrying the requester has been composed in the dialog window.
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            }
        },
        confirmButton = { TextButton(onClick = confirm) { Text("Mark used") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Paste or type one or more addresses. Shows, as you type, what will be added. */
@Composable
fun AddAliasesDialog(
    existing: Set<String>,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    var text by rememberSaveable { mutableStateOf("") }
    val parsed = remember(text) { AliasParsing.parse(text) }
    val alreadyListed = parsed.valid.count { it.lowercase() in existing }
    val ready = parsed.valid.size - alreadyListed
    val focus = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add aliases") },
        text = {
            Column {
                Text(
                    "Paste or type one or more addresses: one per line, or separated by " +
                        "spaces or commas. They join the back of the queue.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Addresses") },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        autoCorrectEnabled = false,
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                val preview = Messages.addPreview(ready, alreadyListed, parsed.invalid.size)
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (parsed.invalid.isNotEmpty()) {
                    val more = if (parsed.invalid.size > 3) ", …" else ""
                    Text(
                        "Not recognised: " + parsed.invalid.take(3).joinToString(", ") + more,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { haptics.confirm(); onAdd(text) },
                enabled = ready > 0,
            ) { Text(if (ready > 0) "Add $ready" else "Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Change what a used alias was for, or its note. */
@Composable
fun EditRecordDialog(
    alias: Alias,
    onSave: (service: String, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    var service by rememberSaveable { mutableStateOf(alias.service ?: "") }
    var note by rememberSaveable { mutableStateOf(alias.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit record") },
        text = {
            Column {
                AddressText(
                    alias.address,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = service,
                    onValueChange = { service = it },
                    label = { Text("Used for") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { haptics.confirm(); onSave(service, note) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A yes/no question. [destructive] tints the commit in the error colour and makes it Reject. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                if (destructive) haptics.reject() else haptics.confirm()
                onConfirm()
            }) {
                Text(
                    confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
