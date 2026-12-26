package dev.omatheusmesmo.demo.desktop.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.omatheusmesmo.demo.desktop.FirstFrame
import dev.omatheusmesmo.demo.desktop.JavaProcess
import dev.omatheusmesmo.demo.desktop.Monitor
import dev.omatheusmesmo.demo.desktop.Palette
import dev.omatheusmesmo.demo.desktop.Snapshot
import dev.omatheusmesmo.demo.desktop.Transition
import dev.omatheusmesmo.demo.desktop.Typeface
import java.awt.EventQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun main() {
    val monitor = Monitor()
    application {
        Window(::exitApplication, rememberWindowState(width = 1160.dp, height = 740.dp), title = "heapscope", undecorated = true) {
            Screen(monitor)
            LaunchedEffect(Unit) {
                repeat(2) { withFrameNanos { } }
                FirstFrame.shown { EventQueue.invokeLater(::exitApplication) }
            }
        }
    }
}

@Composable
private fun Screen(monitor: Monitor) {
    var transition by remember { mutableStateOf(Transition.still(monitor.snapshot())) }
    var frame by remember { mutableLongStateOf(0) }
    val scope = rememberCoroutineScope()

    /** Sampling the processes may be slow, so it never runs on the thread that draws. */
    suspend fun inBackground(work: () -> Snapshot) {
        val snapshot = withContext(Dispatchers.Default) { work() }
        transition = transition.next(snapshot)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            inBackground(monitor::refresh)
        }
    }
    LaunchedEffect(transition) {
        while (transition.running()) {
            withFrameNanos { frame = it }
        }
        frame++
    }

    val snapshot = transition.snapshot()
    Row(Modifier.fillMaxSize().background(color(Palette.GROUND))) {
        Side(snapshot, { text -> scope.launch { inBackground { monitor.search(text) } } }) { process ->
            scope.launch { inBackground { monitor.select(process.pid()) } }
        }
        snapshot.selected()?.let { process ->
            Column(Modifier.padding(32.dp, 24.dp, 32.dp, 26.dp), Arrangement.spacedBy(26.dp)) {
                Header(process) { scope.launch { inBackground(monitor::collectGarbage) } }
                HeapChart(process, { frame; transition.samplesToSlide() }, Modifier.weight(1f).fillMaxWidth())
                HeapMap(process) { region -> frame; transition.regionRgb(region) }
            }
        }
    }
}

@Composable
private fun Side(snapshot: Snapshot, onSearch: (String) -> Unit, onSelect: (JavaProcess) -> Unit) {
    var search by remember { mutableStateOf("") }
    Column(
        Modifier.width(304.dp).fillMaxHeight().background(color(Palette.SIDE)).padding(14.dp, 22.dp, 14.dp, 14.dp),
        Arrangement.spacedBy(13.dp),
    ) {
        Text("heapscope", Modifier.padding(horizontal = 14.dp), style = font(Typeface.BOLD, 20.0, Palette.TEXT))
        BasicTextField(
            search,
            { search = it; onSearch(it) },
            Modifier.fillMaxWidth().height(40.dp).background(color(Palette.PANEL), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp),
            textStyle = font(Typeface.REGULAR, 14.0, Palette.TEXT),
            singleLine = true,
            cursorBrush = SolidColor(color(Palette.CREMA)),
        ) { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (search.isEmpty()) Text("Search by name or pid", style = font(Typeface.REGULAR, 14.0, Palette.TEXT_DIM))
                field()
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            items(snapshot.rows(), JavaProcess::pid) { ProcessRow(it, it == snapshot.selected()) { onSelect(it) } }
        }
        Text(snapshot.status(), Modifier.padding(horizontal = 14.dp), style = font(Typeface.REGULAR, 12.0, Palette.TEXT_DIM))
    }
}

/** One line of the list: the name, a small chart and the memory. */
@Composable
private fun ProcessRow(process: JavaProcess, selected: Boolean, onClick: () -> Unit) {
    val ground = color(if (selected) Palette.PANEL else Palette.SIDE)
    val accent = if (selected) Palette.CREMA else Palette.TEXT_DIM
    Row(
        Modifier.fillMaxWidth().height(48.dp).padding(vertical = 1.dp).clip(RoundedCornerShape(10.dp)).background(ground)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val name = if (selected) font(Typeface.BOLD, 14.0, Palette.CREMA) else font(Typeface.REGULAR, 14.0, Palette.TEXT)
            Text(process.name(), style = name)
            Text("${process.pid()}, ${process.threads()} threads", style = font(Typeface.REGULAR, 11.5, Palette.TEXT_DIM))
        }
        Canvas(Modifier.size(60.dp, 20.dp)) {
            val points = process.history().mapIndexed { i, memory ->
                Offset(i * size.width / (Monitor.HISTORY - 1), size.height * (1 - memory / process.ceilingMb().toFloat()))
            }
            drawPoints(points, PointMode.Polygon, color(accent), 1.5f, StrokeCap.Round)
        }
        Text(
            "${process.memoryMb()}", Modifier.width(42.dp),
            style = font(Typeface.MONO, 13.0, Palette.TEXT).copy(textAlign = TextAlign.End),
        )
    }
}

@Composable
private fun Header(process: JavaProcess, onCollect: () -> Unit) {
    Row {
        Column(Modifier.weight(1f)) {
            Text(process.name(), style = font(Typeface.BOLD, 28.0, Palette.TEXT))
            Text(process.details(), style = font(Typeface.REGULAR, 13.0, Palette.TEXT_DIM))
        }
        Button(
            onCollect, Modifier.size(204.dp, 44.dp), shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color(Palette.CREMA)), contentPadding = PaddingValues(0.dp),
        ) {
            Text("Run garbage collector", style = font(Typeface.BOLD, 14.0, Palette.GROUND))
        }
    }
}
