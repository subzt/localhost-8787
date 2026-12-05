package dev.periy.bridge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

/** The dialog window keeps the drawer and its scrim above the app's shared mini player. */
@Composable
internal fun MusicNavigationDrawer(
    counts: List<Int>,
    selected: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onExit: () -> Unit,
) {
    val nc = Nm.c
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val items = listOf("Albums" to Iconsax.Albums, "Artists" to Iconsax.Microphone, "Songs" to Iconsax.Music, "Liked" to Iconsax.Heart)
    fun close(then: () -> Unit = {}) {
        scope.launch { drawer.close(); onDismiss(); then() }
    }
    LaunchedEffect(drawer) {
        drawer.open()
        snapshotFlow { drawer.currentValue }.collect { if (it == DrawerValue.Closed) onDismiss() }
    }
    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setDimAmount(0f)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !nc.dark
                    isAppearanceLightNavigationBars = !nc.dark
                }
            }
        }
        ModalNavigationDrawer(
            drawerState = drawer,
            scrimColor = Color.Black.copy(alpha = 0.4f),
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.widthIn(max = 304.dp).fillMaxWidth(0.84f),
                    drawerShape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                    drawerContainerColor = nc.cardColor,
                    drawerContentColor = nc.onSurface,
                ) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Music", style = Nm.large.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold))
                            Text("On this device", style = Nm.small.copy(fontSize = 12.sp), modifier = Modifier.padding(top = 5.dp))
                        }
                        Box(Modifier.size(48.dp).clip(MusicShape.Control).clickable { close() }, contentAlignment = Alignment.Center) {
                            Icon(BlazeIcons.Close, "Close library menu", tint = nc.icon, modifier = Modifier.size(22.dp))
                        }
                    }
                    items.forEachIndexed { i, (label, icon) ->
                        val active = i == selected
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth()
                                .heightIn(min = 56.dp).clip(MusicShape.Row)
                                .background(if (active) nc.secondaryContainer else nc.bg.copy(alpha = 0.6f))
                                .semantics { this.selected = active }
                                .pressable(MusicShape.Row, scaleTo = 0.98f) { close { onSelect(i) } }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (i == 3 && active) Iconsax.HeartOn else icon, null,
                                tint = if (active) nc.primary else nc.small, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(18.dp))
                            Text(label, style = Nm.medium.copy(fontSize = 16.sp, color = if (active) nc.primary else nc.large, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(12.dp))
                            Text("%,d".format(counts[i]), style = Nm.small.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"), maxLines = 1)
                        }
                    }
                    }
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth().heightIn(min = 48.dp).clip(MusicShape.Row)
                            .clickable { close(onExit) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(BlazeIcons.Back, null, tint = nc.small, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Localhost 8787", style = Nm.medium.copy(color = nc.small), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
        ) { Box(Modifier.fillMaxSize()) }
    }
}
