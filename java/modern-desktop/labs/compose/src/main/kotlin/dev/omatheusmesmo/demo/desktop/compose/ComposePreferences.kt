package dev.omatheusmesmo.demo.desktop.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import dev.omatheusmesmo.demo.desktop.Preferences

/** The components of Material 3, with the colours that it has when nobody chooses any. */
fun main() = singleWindowApplication(WindowState(size = DpSize(520.dp, 480.dp)), title = Preferences.TITLE) {
    var name by remember { mutableStateOf(Preferences.NAME) }
    var collector by remember { mutableIntStateOf(0) }
    var heap by remember { mutableFloatStateOf(Preferences.HEAP_MB.toFloat()) }
    MaterialTheme(darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(28.dp), Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Application") })
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Preferences.COLLECTORS.forEachIndexed { i, title ->
                        SegmentedButton(i == collector, { collector = i }, SegmentedButtonDefaults.itemShape(i, Preferences.COLLECTORS.size)) {
                            Text(title)
                        }
                    }
                }
                Text("Largest heap: ${heap.toInt()} MB")
                Slider(heap, { heap = it }, valueRange = Preferences.HEAP_MIN_MB.toFloat()..Preferences.HEAP_MAX_MB.toFloat())
                Toggle("Refresh every second", true)
                Toggle("Warn about long pauses", false)
                LinearProgressIndicator({ Preferences.USED.toFloat() }, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), Arrangement.End) {
                    TextButton({}) { Text("Cancel") }
                    Button({}) { Text("Apply") }
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, start: Boolean) {
    var on by remember { mutableStateOf(start) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(on, { on = it })
    }
}
