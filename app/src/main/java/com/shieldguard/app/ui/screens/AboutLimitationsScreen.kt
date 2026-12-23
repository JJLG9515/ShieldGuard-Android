package com.shieldguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shieldguard.app.ui.components.StatusRowCard

@Composable
fun AboutLimitationsScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("About & Limitations", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        StatusRowCard("No Silent Removal", "Android sandboxing prevents normal apps from deleting other apps or system binaries.")
        StatusRowCard("Evidence-Based Only", "Risk labels reflect heuristic indicators, not guaranteed proof of malware.")
        StatusRowCard("When to Factory Reset", "Consider a full reset after backing up photos/contacts if rooted compromise, persistent unremovable admins, or unknown boot changes appear.")
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}
