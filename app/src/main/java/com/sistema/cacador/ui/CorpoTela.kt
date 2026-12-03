package com.sistema.cacador.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.sistema.cacador.AppViewModel
import com.sistema.cacador.data.Jogo
import org.json.JSONObject

/**
 * O corpo 3D é a mesma página do protótipo, empacotada em assets/corpo e servida por um endereço local
 * seguro (WebViewAssetLoader), tudo de dentro do app: funciona offline. O app manda a carga de cada músculo
 * para a página com window.setCarga.
 */
/** Guarda a página do corpo viva entre as abas: o personagem (45 MB) carrega uma vez só. */
class CorpoWeb {
    var web: WebView? = null
    val pronto = mutableStateOf(false)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CorpoTela(vm: AppViewModel, corpo: CorpoWeb) {
    val e by vm.estado.collectAsState()
    val perfil = e.perfil ?: return
    val carga = Jogo.cargaAtual(e)
    val dados = JSONObject().apply {
        put("nome", perfil.nome)
        put("rank", Jogo.rank(e))
        put("nivel", e.nivel)
        put("carga", JSONObject(carga))
    }.toString()
    val pronto by corpo.pronto

    DisposableEffect(Unit) {
        corpo.web?.onResume()
        onDispose { corpo.web?.onPause() }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            corpo.web?.also { (it.parent as? ViewGroup)?.removeView(it) } ?: run {
                val loader = WebViewAssetLoader.Builder()
                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(ctx))
                    .build()
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#0B0F1A"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                            loader.shouldInterceptRequest(request.url)

                        override fun onPageFinished(view: WebView, url: String?) {
                            corpo.pronto.value = true
                        }
                    }
                    loadUrl("https://appassets.androidplatform.net/assets/corpo/index.html?app=1")
                    corpo.web = this
                }
            }
        },
        update = { web ->
            if (pronto) web.evaluateJavascript("window.setCarga && window.setCarga($dados)", null)
        }
    )
}
