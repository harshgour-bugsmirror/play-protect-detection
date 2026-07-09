package com.example.play_protect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.play_protect.ui.theme.PlayprotectTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Safely cast application context to your custom Application class
        // (Assuming you renamed 'application2' to 'MyApplication' from the previous step)
        val appInstance = applicationContext as? application

        // We'll pass the list into the Composable. If null, default to an empty list.
        // Note: Make sure 'list' is publicly accessible or fetched safely in MyApplication
        val detectedApps = appInstance?.list ?: emptyList()

        setContent {
            PlayprotectTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppListScreen(
                        apps = detectedApps,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AppListScreen(apps: List<info>, modifier: Modifier = Modifier) {
    if (apps.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Text("No user apps detected or permission missing.")
        }
    } else {
        // LazyColumn is Compose's equivalent to ListView / RecyclerView
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(apps) { app ->
                ExpandableAppItem(app = app)
            }
        }
    }
}

@Composable
fun ExpandableAppItem(app: info) {
    // State to track whether this specific item is expanded
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }, // Toggle expand on click
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Always visible: App Name
            Text(
                text = app.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Smoothly animate the expansion of details
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                    // 1. Installation Source
                    Text(
                        text = "Installation Source:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = app.installationSource ?: "Unknown / Side-loaded",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // 2. Permissions List
                    Text(
                        text = "Requested Permissions (${app.permissions.size}):",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (app.permissions.isEmpty()) {
                        Text(
                            text = "None",
                            fontSize = 14.sp,
                            color = androidx.compose.ui.graphics.Color.Gray
                        )
                    } else {
                        app.permissions.forEach { permission ->
                            // Clean up the string to show just the short permission name
                            val shortPermission = permission.substringAfterLast(".")
                            Text(
                                text = "• $shortPermission",
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}