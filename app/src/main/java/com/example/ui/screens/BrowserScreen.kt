package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.automation.AutomationSettings
import com.example.automation.LogLevel
import com.example.automation.TaskStep
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
  settings: AutomationSettings,
  onBrowserLog: (LogLevel, TaskStep, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var currentUrl by remember { mutableStateOf(settings.targetUrl) }
  var pageProgress by remember { mutableIntStateOf(100) }
  var domAssistantEnabled by remember { mutableStateOf(false) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val jsBridge = remember(onBrowserLog) {
    object {
      @JavascriptInterface
      fun onAction(stepNum: Int, message: String) {
        val step = TaskStep.pipelineSteps.firstOrNull { it.stepNumber == stepNum }
          ?: TaskStep.STEP_1_SELECT_IG_FOLLOW
        onBrowserLog(LogLevel.ACTION, step, "[WebView] $message")
      }

      @JavascriptInterface
      fun onOccupied(message: String) {
        onBrowserLog(LogLevel.WARNING, TaskStep.STEP_1_SELECT_IG_FOLLOW, "[WebView] $message")
      }
    }
  }

  // Periodic DOM assistant tick when user enables the in-app WebView helper
  LaunchedEffect(domAssistantEnabled, settings) {
    while (domAssistantEnabled) {
      webViewRef?.evaluateJavascript(
        buildDomAutomationScript(settings.verifyDelaySeconds),
        null,
      )
      delay(1200L)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      webViewRef?.destroy()
      webViewRef = null
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { webViewRef?.goBack() },
            modifier = Modifier.testTag("browser_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Page précédente",
            )
          }
          IconButton(
            onClick = { webViewRef?.goForward() },
            modifier = Modifier.testTag("browser_forward_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = "Page suivante",
            )
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = currentUrl,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }

          IconButton(
            onClick = { webViewRef?.reload() },
            modifier = Modifier.testTag("browser_reload_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Actualiser la page",
            )
          }
        }

        if (pageProgress < 100) {
          LinearProgressIndicator(
            progress = { pageProgress / 100f },
            modifier = Modifier
              .fillMaxWidth()
              .height(2.dp),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoMode,
              contentDescription = null,
              tint = if (domAssistantEnabled) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Assistant DOM auto",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
              checked = domAssistantEnabled,
              onCheckedChange = { domAssistantEnabled = it },
              modifier = Modifier.testTag("webview_assistant_switch"),
            )
          }

          Button(
            onClick = {
              webViewRef?.evaluateJavascript(
                buildDomAutomationScript(settings.verifyDelaySeconds),
                null,
              )
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("webview_step_run_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Analyser", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    Box(modifier = Modifier.weight(1f)) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
          WebView(ctx).apply {
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            this.settings.javaScriptEnabled = true
            this.settings.domStorageEnabled = true
            this.settings.loadWithOverviewMode = true
            this.settings.useWideViewPort = true
            addJavascriptInterface(jsBridge, "TurboBotBridge")

            webChromeClient = object : WebChromeClient() {
              override fun onProgressChanged(view: WebView?, newProgress: Int) {
                pageProgress = newProgress
              }
            }

            webViewClient = object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val uri = request?.url ?: return false
                val urlStr = uri.toString()
                if (urlStr.startsWith("intent://")) {
                  runCatching {
                    val intent = Intent.parseUri(urlStr, Intent.URI_INTENT_SCHEME)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                  }
                  return true
                }
                if (uri.host?.contains("instagram.com") == true) {
                  val igIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                  runCatching { context.startActivity(igIntent) }
                  return true
                }
                return false
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) {
                  currentUrl = url
                }
              }
            }

            loadUrl(settings.targetUrl)
            webViewRef = this
          }
        },
      )
    }
  }
}

private fun buildDomAutomationScript(verifyDelaySeconds: Int): String {
  val delayMs = verifyDelaySeconds * 1000
  return """
    (function() {
      try {
        if (window.__turboWaitLock) return;
        const norm = (s) => (s || '')
          .replace(/[’‘`]/g, "'")
          .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
          .toLowerCase().trim();

        const bodyText = norm(document.body ? document.body.innerText : '');
        const clickables = Array.from(document.querySelectorAll('a, button, input[type="button"], input[type="submit"], [role="button"], .btn'));

        const findByText = (patterns) => clickables.find(el => {
          const t = norm(el.innerText || el.value || el.getAttribute('aria-label') || '');
          return patterns.some(p => t.includes(p)) && el.offsetParent !== null;
        });

        if (bodyText.includes('place est deja occupee') || bodyText.includes('place occupee')) {
          const nextBtn = findByText(['tache suivante']);
          if (nextBtn) {
            TurboBotBridge.onOccupied('Place déjà occupée détectée -> clic sur tâche suivante.');
            nextBtn.click();
            return;
          }
        }

        const verifyBtn = findByText(['verifier mon abonnement']);
        if (verifyBtn) {
          TurboBotBridge.onAction(5, 'Clic sur « vérifier mon abonnement ».');
          verifyBtn.click();
          window.__turboWaitLock = true;
          setTimeout(() => {
            window.__turboWaitLock = false;
            const afterButtons = Array.from(document.querySelectorAll('a, button, [role="button"], .btn'));
            const nextBtn = afterButtons.find(el => norm(el.innerText).includes('tache suivante'));
            if (nextBtn) {
              TurboBotBridge.onAction(6, 'Attente terminée -> clic sur « tâche suivante ».');
              nextBtn.click();
            }
          }, $delayMs);
          return;
        }

        const startBtn = findByText(['commence', 'commencer']);
        if (startBtn) {
          TurboBotBridge.onAction(2, 'Clic sur « Commence ».');
          startBtn.click();
          return;
        }

        const selectBtn = findByText(["s'abonner sur instagram", 'abonner sur instagram']);
        if (selectBtn) {
          TurboBotBridge.onAction(1, 'Clic sur « s’abonner sur Instagram ».');
          selectBtn.click();
          return;
        }
      } catch (e) {}
    })();
  """.trimIndent()
}
