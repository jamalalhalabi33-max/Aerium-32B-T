package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MyApplicationTheme

private data class PortSection(
  val title: String,
  val icon: ImageVector,
  val bullets: List<String>,
  val tag: String,
)

private val portSections = listOf(
  PortSection(
    title = "Target & Compiler Optimizations",
    icon = Icons.Outlined.Build,
    tag = "section_optimizations",
    bullets = listOf(
      "Source tree: aerium-browser-core (Chromium 160.0.8195.84)",
      "target_cpu = \"arm\" -> ABI armeabi-v7a",
      "arm_version = 7, arm_arch = \"armv7-a\", arm_use_thumb = true",
      "NEON (-mfpu=neon) and softfp hardcoded by Chromium 160",
      "chrome_pgo_phase = 2 (uses android-arm32.pgo.txt)",
      "is_official_build = true (ThinLTO, -Os, MLGO arm32-size)"
    ),
  ),
  PortSection(
    title = "32-bit Runtime Patches",
    icon = Icons.Outlined.Memory,
    tag = "section_runtime",
    bullets = listOf(
      "defaults/aerium_defaults.cc: SitePerProcess & SpeculativeImageDecodes gated behind memory > 3200 MiB on 32-bit",
      "patches/0053: guards kV8AndroidDesktopHighEndConfig, kSitePerProcess, kSiteIsolationEnableMemoryThresholdAndroid disable, and kLoadAllTabsAtStartup",
      "build.sh: defaults to arm, strips arm32-only GN flags on arm64/x64, auto-tunes -j from RAM/CPU",
      "lib.sh: auto-generates an Android debug keystore for secretless APK signing"
    ),
  ),
  PortSection(
    title = "GitHub Actions & Limitations",
    icon = Icons.Outlined.WarningAmber,
    tag = "section_limitations",
    bullets = listOf(
      "Push workflow: .github/workflows/build-armv7a-release.yml (and inside aerium-browser-core/)",
      "Uploads *-armeabi-v7a-debug.apk + SHA256SUMS.txt directly to GitHub Releases (no Actions artifacts)",
      "Cold Chromium builds usually exceed the 6h free ubuntu-24.04 limit without checkpoints; set AERIUM_ARMV7_RUNNER to a larger/self-hosted runner",
      "Minimum Android version is API 29 (Android 10) and NEON is required",
      "Core-only open-source build (private aerium-browser-ui repo excluded)"
    ),
  ),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        PortOverviewScreen()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortOverviewScreen() {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = stringResource(R.string.port_title),
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = stringResource(R.string.port_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .testTag("port_overview_list"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      items(portSections, key = { it.tag }) { section ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .testTag(section.tag),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = section.icon,
                contentDescription = section.title,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
              )
            }
            section.bullets.forEach { line ->
              Text(
                text = "• $line",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
