package com.example.nullvault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.nullvault.ui.theme.VaultMuted

internal val FieldShape = RoundedCornerShape(16.dp)

/** Filled, with no outline or underline: the tone alone marks the field. */
@Composable
internal fun vaultFieldColors(container: Color = MaterialTheme.colorScheme.surfaceVariant): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = container,
    unfocusedContainerColor = container,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = VaultMuted,
    focusedPlaceholderColor = VaultMuted,
    unfocusedPlaceholderColor = VaultMuted
)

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
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = FieldShape,
            label = { Text("Password") },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = if (visible) FontFamily.Monospace else MaterialTheme.typography.bodyLarge.fontFamily),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = vaultFieldColors(),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onGenerate != null) RowIconButton(VaultIcons.Refresh, "Generate new password", onGenerate, MaterialTheme.colorScheme.onSurface)
                    RowIconButton(if (visible) VaultIcons.EyeOff else VaultIcons.Eye, if (visible) "Hide password" else "Show password", onToggleVisibility)
                }
            }
        )
        strengthLabel?.let { label ->
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, start = 6.dp, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Password strength", color = VaultMuted, style = MaterialTheme.typography.bodySmall)
                Text(label, color = when (label) {
                    "Weak" -> MaterialTheme.colorScheme.error
                    "Medium" -> VaultMuted
                    else -> MaterialTheme.colorScheme.onSurface
                }, style = MaterialTheme.typography.labelMedium)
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
    visualTransformation: VisualTransformation? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = !multiline,
        minLines = if (multiline) 3 else 1,
        shape = FieldShape,
        label = { Text(label) },
        keyboardOptions = if (secret) {
            KeyboardOptions(keyboardType = if (keyboardType == KeyboardType.Number) KeyboardType.NumberPassword else KeyboardType.Password, autoCorrectEnabled = false)
        } else {
            KeyboardOptions(keyboardType = keyboardType)
        },
        visualTransformation = visualTransformation ?: if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        placeholder = { hint?.let { Text(it) } },
        colors = vaultFieldColors()
    )
}

/** A field-shaped button that opens a list of choices. */
@Composable
fun PickerField(label: String, value: String, onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = FieldShape, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(start = 16.dp, end = 14.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = VaultMuted)
                Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            androidx.compose.material3.Icon(VaultIcons.ChevronDown, null, tint = VaultMuted)
        }
    }
}
