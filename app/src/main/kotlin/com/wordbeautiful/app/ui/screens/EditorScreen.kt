package com.wordbeautiful.app.ui.screens

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.wordbeautiful.app.Session
import com.wordbeautiful.app.SupabaseClient
import com.wordbeautiful.app.ui.components.GlassCard
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(nav: androidx.navigation.NavController, docId: String) {
    var doc by remember { mutableStateOf<com.wordbeautiful.app.Doc?>(null) }
    var title by remember { mutableStateOf("Untitled") }
    var html by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    val webViewState = remember { mutableStateOf<WebView?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(docId) {
        val token = Session.token() ?: return@LaunchedEffect
        SupabaseClient.getDoc(token, docId).fold(
            onSuccess = { d ->
                doc = d
                title = d.title
                html = d.content
                loading = false
            },
            onFailure = { loading = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        saving = true
                        scope.launch {
                            val token = Session.token() ?: return@launch
                            val id = doc?.id ?: docId
                            SupabaseClient.updateDoc(token, id, title, html.ifBlank { webViewState.value?.let { "" } ?: "" })
                            saving = false
                        }
                    }) {
                        if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Toolbar
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { webViewState.value?.evaluateJavascript("document.execCommand('bold')", null) }) { Icon(Icons.Default.FormatBold, null) }
                IconButton(onClick = { webViewState.value?.evaluateJavascript("document.execCommand('italic')", null) }) { Icon(Icons.Default.FormatItalic, null) }
                IconButton(onClick = { webViewState.value?.evaluateJavascript("document.execCommand('underline')", null) }) { Icon(Icons.Default.FormatUnderlined, null) }
                IconButton(onClick = { webViewState.value?.evaluateJavascript("document.execCommand('insertUnorderedList')", null) }) { Text("•") }
                IconButton(onClick = { webViewState.value?.evaluateJavascript("document.execCommand('formatBlock', false, 'h2')", null) }) { Text("H") }
            }
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onInput(h: String) { html = h }
                            }, "Android")
                            val page = """
                                <!DOCTYPE html><html><head>
                                <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
                                <style>
                                body { font-family: -apple-system, sans-serif; font-size: 16px; line-height: 1.6; padding: 16px; margin:0; color:#1a1a2e; }
                                #editor { min-height: 60vh; outline: none; }
                                </style></head><body>
                                <div id="editor" contenteditable="true" oninput="Android.onInput(this.innerHTML)"></div>
                                </body></html>
                            """.trimIndent()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!html.isBlank()) {
                                        view?.evaluateJavascript("document.getElementById('editor').innerHTML = ${org.json.JSONObject.quote(html)};", null)
                                    }
                                }
                            }
                            loadDataWithBaseURL(null, page, "text/html", "UTF-8", null)
                            webViewState.value = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}