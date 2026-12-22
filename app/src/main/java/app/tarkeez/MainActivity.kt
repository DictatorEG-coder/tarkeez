package app.tarkeez

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BlockRepository.init(this)
        Reminders.ensureChannels(this)
        if (BlockRepository.reportEnabled) Reminders.scheduleDailyReport(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            TarkeezTheme {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF203741), Color(0xFF101D24))))) {
                    Root()
                }
            }
        }
    }
}

private data class TabSpec(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun Root() {
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Schedule?>(null) }

    val currentlyEditing = editing
    if (currentlyEditing != null) {
        ScheduleEditorScreen(initial = currentlyEditing, onClose = { editing = null })
        return
    }

    val tabs = listOf(
        TabSpec("الحظر", Icons.Default.Shield),
        TabSpec("الحدود", Icons.Default.Lock),
        TabSpec("الصارم", Icons.Default.Shield),
        TabSpec("الإحصاءات", Icons.Default.BarChart),
        TabSpec("السجل", Icons.Default.History),
        TabSpec("المزيد", Icons.Default.MoreHoriz),
    )

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, spec ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(spec.icon, contentDescription = spec.label) },
                        alwaysShowLabel = false,
                        label = { Text(spec.label, maxLines = 1, softWrap = false, fontSize = androidx.compose.ui.unit.TextUnit.Unspecified) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> BlockingScreen(onEditSchedule = { editing = it })
                1 -> DailyLimitsScreen()
                2 -> StrictModeScreen()
                3 -> InsightsScreen()
                4 -> HistoryScreen()
                5 -> MoreScreen()
            }
        }
    }
}
