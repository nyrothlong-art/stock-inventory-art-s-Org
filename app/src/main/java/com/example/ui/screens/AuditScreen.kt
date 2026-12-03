package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.AuditRecord
import com.example.model.AuditResult
import com.example.ui.components.CameraBarcodeScanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings

@Composable
fun AuditScreen(
    strings: AppStrings,
    auditRecords: List<AuditRecord>,
    onAuditScan: (String) -> Unit
) {
    val cyber = LocalCyberColors.current
    var manualCode by remember { mutableStateOf("") }

    val verifiedCount = remember(auditRecords) {
        auditRecords.count { it.result == AuditResult.VERIFIED.wireValue }
    }
    val warningCount = remember(auditRecords) {
        auditRecords.count { it.result == AuditResult.WARNING.wireValue }
    }
    val missingCount = remember(auditRecords) {
        auditRecords.count { it.result == AuditResult.MISSING.wireValue }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Tally Row
        GlassCard(borderColor = cyber.glassBorder) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditStatBox(strings.auditVerified, verifiedCount, cyber.emeraldAccent, Modifier.weight(1f))
                AuditStatBox(strings.auditWarning, warningCount, cyber.amberAccent, Modifier.weight(1f))
                AuditStatBox(strings.auditMissing, missingCount, cyber.roseAccent, Modifier.weight(1f))
            }
        }

        CameraBarcodeScanner(
            strings = strings,
            captureSnapshot = false,
            onBarcodeScanned = { code, _ -> onAuditScan(code) }
        )

        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    placeholder = { Text(strings.auditScannerHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (manualCode.isNotBlank()) {
                                onAuditScan(manualCode.trim())
                                manualCode = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("audit_manual_input")
                )
                Button(
                    onClick = {
                        if (manualCode.isNotBlank()) {
                            onAuditScan(manualCode.trim())
                            manualCode = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029)),
                    modifier = Modifier.height(52.dp).testTag("audit_manual_submit")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = strings.submitScan)
                }
            }
        }

        auditRecords.take(30).forEach { rec ->
            val res = AuditResult.fromWire(rec.result)
            val (label, color) = when (res) {
                AuditResult.VERIFIED -> strings.auditVerified to cyber.emeraldAccent
                AuditResult.WARNING -> strings.auditWarning to cyber.amberAccent
                AuditResult.MISSING -> strings.auditMissing to cyber.roseAccent
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cyber.glassSurface,
                border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            rec.trackingCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${rec.branch} • ${rec.auditDate} ${rec.auditTime} • ${rec.auditorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cyber.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = color.copy(alpha = 0.16f)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditStatBox(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        }
    }
}
