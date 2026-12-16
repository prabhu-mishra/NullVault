package com.example.nullvault.ui.screens.form

import com.example.nullvault.ui.theme.accentFill
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.nullvault.ui.components.OptionSwitch
import com.example.nullvault.ui.components.SegmentedTabs
import com.example.nullvault.ui.components.TonalChip
import com.example.nullvault.ui.components.VaultTextField
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.PassphraseGenerator
import com.example.nullvault.utils.PassphraseOptions
import com.example.nullvault.utils.PasswordGenerator
import com.example.nullvault.utils.PasswordOptions
import kotlin.math.roundToInt

/** What to generate. Shared by the item form and the generator dialog. */
@Stable
class GeneratorState(options: PasswordOptions, passphrase: PassphraseOptions, passphraseMode: Boolean) {
    var options by mutableStateOf(options)
    var passphrase by mutableStateOf(passphrase)
    var passphraseMode by mutableStateOf(passphraseMode)

    /** The user's own text, placed inside the random characters. Never stored with the settings. */
    var ownText by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
        private set

    /** A new password, or null with [error] set when the options don't allow one. */
    fun generate(): String? = runCatching {
        if (passphraseMode) PassphraseGenerator.generate(passphrase) else PasswordGenerator.generate(options, ownText)
    }.onSuccess { error = null }.onFailure { error = it.message ?: "Choose valid password options." }.getOrNull()
}

/** Every generator option in one place. [onChange] runs after each change. */
@Composable
fun GeneratorPanel(state: GeneratorState, onChange: () -> Unit, modifier: Modifier = Modifier, showOwnText: Boolean = true) {
    val tone = MaterialTheme.colorScheme.surfaceVariant
    fun set(options: PasswordOptions) { state.options = options; onChange() }
    fun set(options: PassphraseOptions) { state.passphrase = options; onChange() }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SegmentedTabs(listOf(false to "Password", true to "Passphrase"), state.passphraseMode, { state.passphraseMode = it; onChange() })
        if (state.passphraseMode) {
            val options = state.passphrase
            Stepper("Words", options.wordCount, PassphraseOptions.MIN_WORDS..PassphraseOptions.MAX_WORDS, sliderMax = PassphraseOptions.MAX_WORDS) { set(options.copy(wordCount = it)) }
            Text("Separator", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelMedium, color = VaultMuted)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PassphraseOptions.SEPARATORS.forEach { option ->
                    TonalChip(
                        when (option) { " " -> "space"; "" -> "none"; else -> option },
                        options.separator == option,
                        { set(options.copy(separator = option)) },
                        container = tone
                    )
                }
            }
            OptionSwitch("Capitalize words", options.capitalize) { set(options.copy(capitalize = it)) }
            OptionSwitch("Add a number", options.includeNumber) { set(options.copy(includeNumber = it)) }
            Text(
                "About ${PassphraseGenerator.entropyBits(options).toInt()} bits, from a list of ${PassphraseGenerator.wordListSize} words",
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = VaultMuted
            )
        } else {
            val options = state.options
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TypeChip("ABC", "Uppercase letters", options.uppercase, Modifier.weight(1f)) { set(options.copy(uppercase = it)) }
                TypeChip("abc", "Lowercase letters", options.lowercase, Modifier.weight(1f)) { set(options.copy(lowercase = it)) }
                TypeChip("123", "Numbers", options.numbers, Modifier.weight(1f)) { set(options.copy(numbers = it)) }
                TypeChip("#$&", "Symbols", options.symbols, Modifier.weight(1f)) { set(options.copy(symbols = it)) }
            }
            Stepper("Length", options.length, PasswordOptions.MIN_LENGTH..PasswordOptions.MAX_LENGTH, sliderMax = 64) { set(options.copy(length = it)) }
            if (options.symbols) VaultTextField(
                "Symbols to use", options.symbolSet,
                { typed -> set(options.copy(symbolSet = PasswordOptions.cleanSymbols(typed))) },
                secret = true, visualTransformation = VisualTransformation.None
            )
            if (showOwnText) VaultTextField(
                "Add your own text (optional)", state.ownText,
                { state.ownText = it.take(PasswordOptions.MAX_OWN_TEXT); onChange() },
                hint = "Placed inside the random characters",
                secret = true, visualTransformation = VisualTransformation.None
            )
        }
        state.error?.let { Text(it, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun TypeChip(label: String, name: String, selected: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    TonalChip(label, selected, { onChange(!selected) }, modifier.semantics { contentDescription = name }, container = MaterialTheme.colorScheme.surfaceVariant)
}

/** A number set by dragging, or one step at a time. Values past [sliderMax] are reached with +. */
@Composable
private fun Stepper(label: String, value: Int, range: IntRange, sliderMax: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$label $value", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = { onChange(value - 1) }, Modifier.semantics { contentDescription = "Decrease ${label.lowercase()}" }, enabled = value > range.first) { Text("−", style = MaterialTheme.typography.titleLarge) }
            TextButton(onClick = { onChange(value + 1) }, Modifier.semantics { contentDescription = "Increase ${label.lowercase()}" }, enabled = value < range.last) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { val next = it.roundToInt(); if (next != value) onChange(next) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            valueRange = range.first.toFloat()..maxOf(sliderMax, value).toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.accentFill,
                activeTrackColor = MaterialTheme.colorScheme.accentFill,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant)
        )
    }
}
