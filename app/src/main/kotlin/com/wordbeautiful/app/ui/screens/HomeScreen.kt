package com.wordbeautiful.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordbeautiful.app.Session
import com.wordbeautiful.app.SupabaseClient
import com.wordbeautiful.app.ui.components.GlassCard
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: androidx.navigation.NavController) {
    var docs by remember { mutableStateOf<List<com.wordbeautiful.app.Doc>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        loading = true
        scope.launch {
            val uid = Session.userId() ?: return@launch
            val token = Session.token() ?: return@launch
            SupabaseClient.listDocs(token, uid).fold(
                onSuccess = { docs = it; loading = false },
                onFailure = { error = it.message; loading = false }
            )
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Documents", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = {
                        Session.clear()
                        nav.navigate("auth") { popUpTo("home") { inclusive = true } }
                    }) { Icon(Icons.Default.Logout, contentDescription = "Logout") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                scope.launch {
                    val uid = Session.userId() ?: return@launch
                    val token = Session.token() ?: return@launch
                    SupabaseClient.createDoc(token, uid, "Untitled Document", "").fold(
                        onSuccess = { d -> nav.navigate("editor/${d.id}") },
                        onFailure = { error = it.message }
                    )
                }
            }) { Icon(Icons.Default.Add, contentDescription = "New") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (loading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else if (error != null) {
                Text(error!!, Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.error)
            } else if (docs.isEmpty()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    Spacer(Modifier.height(8.dp))
                    Text("No documents yet", style = MaterialTheme.typography.bodyLarge)
                    Text("Tap + to create one", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(docs, key = { it.id }) { d ->
                        GlassCard(modifier = Modifier.fillMaxWidth().clickable { nav.navigate("editor/${d.id}") }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(d.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                    Text(d.updatedAt.take(10), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        Session.token()?.let { t ->
                                            SupabaseClient.deleteDoc(t, d.id)
                                            refresh()
                                        }
                                    }
                                }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}