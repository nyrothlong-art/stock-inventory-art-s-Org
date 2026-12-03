package com.example.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.ui.theme.CyberGlassBackground
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberColors

@Composable
fun AuthScreen(
    isDark: Boolean,
    langCode: String,
    onToggleTheme: () -> Unit,
    onToggleLang: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = lifecycleOwner.lifecycleScope
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val cyber = LocalCyberColors.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    CyberGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top utility bar (Language + Theme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleLang,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("auth_lang_toggle")
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = "Language", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (langCode == "km") "ខ្មែរ / EN" else "EN / ខ្មែរ")
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onToggleTheme,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("auth_theme_toggle")
                ) {
                    Icon(
                        if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Theme",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = cyber.glassBorder,
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cyber.glassSurfaceElevated,
                            modifier = Modifier.size(84.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Stock Inventory Emblem",
                                modifier = Modifier.fillMaxSize().padding(6.dp)
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Stock Inventory Ultimate Pro",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = cyber.textPrimary
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = if (langCode == "km") {
                                "ប្រព័ន្ធគ្រប់គ្រងស្តុកពហុសាខា ស្កេន QR/Barcode ដឹកជញ្ជូន ផ្ញើខេត្ត និង Cloud Sync"
                            } else {
                                "Multi-Branch Warehouse Inventory, Continuous QR/Barcode Scanning, Dispatch & Cloud Sync"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = cyber.textSecondary
                        )

                        Spacer(Modifier.height(20.dp))

                        // Feature highlights
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FeatureRow(
                                icon = Icons.Rounded.QrCodeScanner,
                                accent = cyber.cyanAccent,
                                text = if (langCode == "km") "ស្កេន 2.0x Auto-Zoom + ថតរូបភស្តុតាងស្វ័យប្រវត្តិ" else "2.0x Auto-Zoom Camera Scanner + Auto Photo Snapshots"
                            )
                            FeatureRow(
                                icon = Icons.Rounded.Inventory2,
                                accent = cyber.emeraldAccent,
                                text = if (langCode == "km") "បោះពុម្ពវិក័យបត្រ 80mm, ស្ទីកគ័រ និងនាំចេញ Excel (.xlsx)" else "80mm Thermal Receipts, Stickers & Excel (.xlsx) Export"
                            )
                            FeatureRow(
                                icon = Icons.Rounded.CloudDone,
                                accent = cyber.indigoAccent,
                                text = if (langCode == "km") "ធ្វើសមកាលកម្មទិន្នន័យលើ Cloud និង Telegram Bot" else "Real-time Multi-Device Cloud Sync & Telegram Bot Alerts"
                            )
                        }

                        Spacer(Modifier.height(24.dp))

                        AnimatedVisibility(visible = errorMessage != null) {
                            Surface(
                                color = cyber.roseAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = cyber.roseAccent,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cyber.cyanAccent,
                                contentColor = Color(0xFF042029)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color(0xFF042029)
                                )
                            } else {
                                Text(
                                    text = if (langCode == "km") "ចូលប្រើដោយគណនី Google" else "Sign in with Google",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.15f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
