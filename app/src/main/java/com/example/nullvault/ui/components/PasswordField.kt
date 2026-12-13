package com.example.nullvault.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.ui.theme.VaultMuted

@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    strengthLabel: String? = null,
    onGenerate: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Enter password") },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onGenerate != null) {
                        IconButton(onClick = onGenerate) {
                            Text(
                                "↻",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 21.sp,
                                modifier = Modifier.semantics { contentDescription = "Generate new password" }
                            )
                        }
                    }
                    TextButton(onClick = onToggleVisibility) {
                        AnimatedContent(
                            targetState = visible,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                            label = "password-visibility"
                        ) { shown -> Text(if (shown) "HIDE" else "SHOW", fontFamily = FontFamily.Monospace, fontSize = 11.sp) }
                    }
                }
            }
        )
        strengthLabel?.let { label ->
            Row(
                Modifier.fillMaxWidth().padding(top = 7.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Password strength", color = VaultMuted, fontSize = 12.sp)
                Text(label, color = when (label) {
                    "Weak" -> MaterialTheme.colorScheme.error
                    "Medium" -> VaultMuted
                    else -> MaterialTheme.colorScheme.onSurface
                }, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun VaultTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    multiline: Boolean = false,
    hint: String? = null,
    secret: Boolean = false,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation? = null
) {
    Column(modifier) {
        Text(label.uppercase(), fontSize = 11.sp, color = VaultMuted)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = !multiline,
            keyboardOptions = if (secret) {
                KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
            } else {
                KeyboardOptions(keyboardType = keyboardType)
            },
            visualTransformation = visualTransformation
                ?: if (secret) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            placeholder = { hint?.let { Text(it, color = VaultMuted) } },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
        )
    }
}
