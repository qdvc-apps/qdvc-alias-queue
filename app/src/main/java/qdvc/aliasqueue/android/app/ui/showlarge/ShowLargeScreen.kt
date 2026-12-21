package qdvc.aliasqueue.android.app.ui.showlarge

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.ui.components.EmptyState
import qdvc.aliasqueue.android.app.ui.components.SectionLabel
import qdvc.aliasqueue.android.app.ui.components.appBarColors
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.util.SpellToken
import qdvc.aliasqueue.android.app.util.Spelling
import qdvc.aliasqueue.android.app.ui.components.AddressText
import androidx.compose.ui.text.TextStyle

/**
 * One alias, as large as it will go, for showing a receptionist the screen or
 * reading it out — with the local part spelled in the NATO alphabet beneath. The
 * screen stays on while this is open.
 *
 * A full-screen view over the tabs, so its Scaffold keeps the default insets: it
 * owns its own bottom edge, and its background shows through the transparent
 * system navigation bar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShowLargeScreen(
    alias: Alias?,
    onClose: () -> Unit,
    onMarkUsed: (Alias) -> Unit,
    onCopy: (Alias) -> Unit,
    snackbarHost: SnackbarHostState,
) {
    val haptics = rememberHaptics()
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { onClose() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Show or read out") },
                navigationIcon = {
                    IconButton(onClick = { haptics.tap(); onClose() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                },
                colors = appBarColors(),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        if (alias == null) {
            // Deleted from under us: say so, rather than showing some other alias.
            EmptyState("This alias no longer exists.", modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val tokens = remember(alias.address) { Spelling.spell(alias.address) }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // One line, as large as the screen's width allows (up to 44sp). Turning
            // the phone sideways makes it larger still.
            AddressText(
                alias.address,
                style = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )

            SectionLabel("Spelled out", Modifier.fillMaxWidth())
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                tokens.forEach { SpellChip(it) }
            }

            Spacer(Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onCopy(alias) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Copy")
                }
                if (!alias.isUsed) {
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = { haptics.tap(); onMarkUsed(alias) }) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Mark as used…")
                    }
                }
            }
        }
    }
}

@Composable
private fun SpellChip(token: SpellToken) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            token.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            token.spoken,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
