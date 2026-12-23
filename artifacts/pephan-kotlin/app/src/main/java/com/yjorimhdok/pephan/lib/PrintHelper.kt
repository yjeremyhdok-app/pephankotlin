package com.yjorimhdok.pephan.lib

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.yjorimhdok.pephan.theme.CN
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/print-helper.tsx
 */
data class PrintPayload(
    val html: String,
    val title: String,
)

private val SCRIPT_RE = Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)

object PrintPreviewController {
    private val _payload = MutableStateFlow<PrintPayload?>(null)
    val payload: StateFlow<PrintPayload?> = _payload.asStateFlow()

    fun openPrintPreview(html: String, title: String = "Bản in") {
        val cleanHtml = html.replace(SCRIPT_RE, "")
        _payload.value = PrintPayload(html = cleanHtml, title = title)
    }

    fun closePrintPreview() {
        _payload.value = null
    }
}

private tailrec fun Context.findPrintActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPrintActivity()
    else -> null
}

private fun triggerNativePrint(context: Context, webView: WebView?, jobName: String): Boolean {
    if (webView == null) return false
    val hostContext = context.findPrintActivity() ?: context
    val printManager = hostContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (printManager == null) {
        Toast.makeText(context, "Thiết bị không hỗ trợ dịch vụ in", Toast.LENGTH_SHORT).show()
        return false
    }
    return try {
        val safeName = jobName.ifBlank { "PEPHAN" }
        val adapter = webView.createPrintDocumentAdapter(safeName)
        printManager.print(safeName, adapter, PrintAttributes.Builder().build())
        true
    } catch (e: Throwable) {
        Toast.makeText(
            context,
            e.message?.takeIf { it.isNotBlank() } ?: "Không thể mở hộp thoại in",
            Toast.LENGTH_SHORT,
        ).show()
        false
    }
}

@Composable
fun PrintPreviewHost() {
    val payload by PrintPreviewController.payload.collectAsState()
    val current = payload ?: return
    val context = LocalContext.current
    var webViewRef by remember(current.html) { mutableStateOf<WebView?>(null) }
    var pageReady by remember(current.html) { mutableStateOf(false) }
    var pendingPrint by remember(current.html) { mutableStateOf(false) }

    BackHandler {
        PrintPreviewController.closePrintPreview()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .background(CN.canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CN.surface)
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(CN.well)
                    .clickable { PrintPreviewController.closePrintPreview() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = CN.ink,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Quay lại",
                    color = CN.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                )
            }

            Text(
                text = current.title,
                color = CN.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = CN.fontRounded,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Row(
                modifier = Modifier
                    .height(36.dp)
                    .alpha(if (pendingPrint) 0.65f else 1f)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(CN.ink)
                    .clickable {
                        if (pageReady && webViewRef != null) {
                            triggerNativePrint(context, webViewRef, current.title)
                        } else {
                            pendingPrint = true
                            Toast.makeText(context, "Đang chuẩn bị bản in...", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Print,
                    contentDescription = "In / PDF",
                    tint = CN.inkInverse,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "In / PDF",
                    color = CN.inkInverse,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CN.fontRounded,
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = CN.hairline)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding(),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                pageReady = true
                                if (pendingPrint && view != null) {
                                    pendingPrint = false
                                    triggerNativePrint(context, view, current.title)
                                }
                            }
                        }
                        tag = current.html
                        loadDataWithBaseURL("https://pephan.local/", current.html, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                    if (wv.tag != current.html) {
                        pageReady = false
                        wv.tag = current.html
                        wv.loadDataWithBaseURL("https://pephan.local/", current.html, "text/html", "UTF-8", null)
                    }
                },
            )
        }
    }
}
