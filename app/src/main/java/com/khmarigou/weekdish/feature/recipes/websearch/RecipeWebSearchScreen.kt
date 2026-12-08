package com.khmarigou.weekdish.feature.recipes.websearch

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.keyboardAwareContentWindowInsets
import com.khmarigou.weekdish.core.web.destroyAndForget
import com.khmarigou.weekdish.feature.recipes.messageRes
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RecipeWebSearchScreen(
    query: String,
    onClose: () -> Unit,
    onImportedPreview: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipeWebSearchViewModel = koinViewModel(key = "web_search_$query") { parametersOf(query) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnImportedPreview by rememberUpdatedState(onImportedPreview)
    LaunchedEffect(uiState.navigateToPreview) {
        if (uiState.navigateToPreview) {
            viewModel.onPreviewNavigated()
            currentOnImportedPreview()
        }
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // Back walks the browsing history first, then leaves the screen.
    BackHandler(enabled = canGoBack) { webView?.goBack() }

    RecipeWebSearchScaffold(
        uiState = uiState,
        progress = progress,
        onClose = onClose,
        onImport = viewModel::onImportCurrentPage,
        onImportErrorShown = viewModel::onImportErrorShown,
        modifier = modifier
    ) {
        val searchUrl = uiState.searchUrl
        if (searchUrl != null) {
            RecipeWebView(
                initialUrl = searchUrl,
                onCreated = { webView = it },
                onNavigation = { url, back ->
                    canGoBack = back
                    viewModel.onPageChanged(url)
                },
                onProgress = { progress = it }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeWebSearchScaffold(
    uiState: RecipeWebSearchUiState,
    progress: Float,
    onClose: () -> Unit,
    onImport: () -> Unit,
    onImportErrorShown: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = uiState.importError?.let { stringResource(it.messageRes()) }
    LaunchedEffect(uiState.importError) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            onImportErrorShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = keyboardAwareContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.query,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.web_search_close_cd)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.canImport) {
                ExtendedFloatingActionButton(
                    onClick = { if (!uiState.isImporting) onImport() },
                    icon = {
                        if (uiState.isImporting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
                        }
                    },
                    text = { Text(stringResource(R.string.web_search_import)) },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
            if (progress in 0f..0.99f && progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

// Google results and recipe sites need JavaScript to render. No JavaScript bridge is exposed to pages.
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RecipeWebView(
    initialUrl: String,
    onCreated: (WebView) -> Unit,
    onNavigation: (url: String, canGoBack: Boolean) -> Unit,
    onProgress: (Float) -> Unit
) {
    val currentOnNavigation by rememberUpdatedState(onNavigation)
    val currentOnProgress by rememberUpdatedState(onProgress)
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        currentOnNavigation(url, view.canGoBack())
                    }

                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        currentOnNavigation(url, view.canGoBack())
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        currentOnProgress(newProgress / 100f)
                    }
                }
                onCreated(this)
                loadUrl(initialUrl)
            }
        },
        onRelease = { it.destroyAndForget() }
    )
}

@Preview(showBackground = true)
@Composable
private fun RecipeWebSearchScaffoldPreview() {
    WeekDishTheme {
        RecipeWebSearchScaffold(
            uiState = RecipeWebSearchUiState(
                query = "gratin dauphinois",
                currentUrl = "https://www.marmiton.org/recettes/recette_gratin.aspx"
            ),
            progress = 0.4f,
            onClose = {},
            onImport = {},
            onImportErrorShown = {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            )
        }
    }
}
