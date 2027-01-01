package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SecurityManager
import com.example.ui.components.contentColorFor

/**
 * Sharp Metro PIN & Biometric unlock screen.
 * Verifies salted PBKDF2 hash via [SecurityManager] — never compares plaintext PINs.
 */
@Composable
fun PinLockOverlay(
    title: String = "Enter PIN",
    accentColor: Color,
    biometricEnabled: Boolean,
    allowCancel: Boolean = false,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var entry by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val bioAvailable = remember(context) { SecurityManager.isBiometricAvailable(context) }

    fun tryBiometric() {
        if (activity != null && biometricEnabled && bioAvailable) {
            SecurityManager.promptBiometric(
                activity = activity,
                title = title,
                onSuccess = onUnlocked,
                onError = { msg -> if (msg != "Cancelled") errorMsg = msg },
            )
        }
    }

    LaunchedEffect(Unit) {
        if (biometricEnabled && bioAvailable) {
            tryBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = accentColor, modifier = Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4.coerceAtLeast(entry.length)) { idx ->
                    val filled = idx < entry.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(if (filled) accentColor else Color.Transparent)
                            .border(2.dp, if (filled) accentColor else Color.White.copy(alpha = 0.45f)),
                    )
                }
            }

            errorMsg?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF6B6B))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                ).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { d ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .background(Color(0xFF1A1A1A))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f))
                                    .clickable(role = Role.Button) {
                                        if (entry.length < 8) {
                                            entry += d
                                            errorMsg = null
                                        }
                                    }
                                    .testTag("pin_key_$d"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(d, fontSize = 24.sp, fontWeight = FontWeight.Light, color = Color.White)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(Color(0xFF1A1A1A))
                            .clickable(enabled = biometricEnabled && bioAvailable) { tryBiometric() }
                            .semantics { contentDescription = "Use biometric unlock" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (biometricEnabled && bioAvailable) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(Color(0xFF1A1A1A))
                            .border(1.dp, Color.White.copy(alpha = 0.16f))
                            .clickable {
                                if (entry.length < 8) {
                                    entry += "0"
                                    errorMsg = null
                                }
                            }
                            .testTag("pin_key_0"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("0", fontSize = 24.sp, fontWeight = FontWeight.Light, color = Color.White)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(Color(0xFF1A1A1A))
                            .clickable {
                                if (entry.isNotEmpty()) entry = entry.dropLast(1)
                                errorMsg = null
                            }
                            .semantics { contentDescription = "Backspace" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null, tint = Color.White)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(accentColor)
                    .clickable(enabled = entry.length >= 4) {
                        if (SecurityManager.verifyPin(context, entry)) {
                            entry = ""
                            onUnlocked()
                        } else {
                            errorMsg = context.getString(R.string.lock_wrong_pin)
                            entry = ""
                        }
                    }
                    .testTag("pin_unlock_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.lock_unlock).uppercase(), color = contentColorFor(accentColor), fontWeight = FontWeight.Bold)
            }

            if (allowCancel) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.action_cancel).uppercase(), color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}
