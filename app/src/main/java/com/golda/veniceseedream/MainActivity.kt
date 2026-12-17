package com.golda.veniceseedream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.golda.veniceseedream.ui.ApiKeySheet
import com.golda.veniceseedream.ui.GalleryScreen
import com.golda.veniceseedream.ui.HomeScreen
import com.golda.veniceseedream.ui.MainViewModel
import com.golda.veniceseedream.ui.VeniceAvatar
import com.golda.veniceseedream.ui.theme.ActiveGreen
import com.golda.veniceseedream.ui.theme.DarkBackground
import com.golda.veniceseedream.ui.theme.ErrorRed
import com.golda.veniceseedream.ui.theme.VeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGoldContainer
import com.golda.veniceseedream.ui.theme.VeniceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VeniceTheme {
                VeniceApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VeniceApp(vm: MainViewModel = viewModel()) {
    var showApiKeySheet by remember { mutableStateOf(false) }
    val apiKey by vm.apiKey.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Venice",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    ApiKeyPill(
                        hasApiKey = apiKey.isNotBlank(),
                        onClick = { showApiKeySheet = true },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = vm.selectedTab == 0,
                    onClick = { vm.selectTab(0) },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Beranda") },
                    label = { Text("Beranda") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VeniceGold,
                        selectedTextColor = VeniceGold,
                        indicatorColor = VeniceGoldContainer
                    )
                )
                NavigationBarItem(
                    selected = vm.selectedTab == 1,
                    onClick = { vm.selectTab(1) },
                    icon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = "Galeri") },
                    label = { Text("Galeri") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VeniceGold,
                        selectedTextColor = VeniceGold,
                        indicatorColor = VeniceGoldContainer
                    )
                )
            }
        }
    ) { innerPadding ->
        when (vm.selectedTab) {
            0 -> HomeScreen(
                vm = vm,
                onOpenApiKeySheet = { showApiKeySheet = true },
                modifier = Modifier.padding(innerPadding)
            )
            else -> GalleryScreen(
                vm = vm,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showApiKeySheet) {
        ApiKeySheet(
            savedApiKey = apiKey,
            onSave = { vm.saveApiKey(it) },
            onClear = { vm.clearApiKey() },
            onDismiss = { showApiKeySheet = false }
        )
    }
}

/**
 * Lingkaran V di pojok kanan atas, meniru pill akun BananaGen:
 * avatar inisial diganti V, titik hijau = API key tersimpan,
 * titik merah = belum diisi.
 */
@Composable
private fun ApiKeyPill(
    hasApiKey: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Box(modifier = Modifier.size(30.dp)) {
                VeniceAvatar()
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(DarkBackground)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(if (hasApiKey) ActiveGreen else ErrorRed)
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "API Key Venice",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
