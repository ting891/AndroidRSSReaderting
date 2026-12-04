package com.ting.rssreader.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 网络可用性监听：为界面提供「在线 / 离线」状态，离线时降级为只读缓存。
 *
 * 系统回调只能反映链路状态，模拟器与部分网络会出现「有 INTERNET 能力但实际不通」
 * 的情况，因此在线状态以一次轻量 HTTP 探测为准：
 *  - 系统回调发现链路断开（无 INTERNET 能力）时立即置为离线；
 *  - 其余情况每 15 秒探测一次，探测失败即判定离线。
 */
class NetworkMonitor(context: Context) {

    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val _isOnline = MutableStateFlow(hasInternetCapability())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            scope.launch { _isOnline.value = probeNow() }
        }

        override fun onLost(network: Network) {
            scope.launch { _isOnline.value = probeNow() }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            if (!networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                _isOnline.value = false
            }
        }
    }

    init {
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        scope.launch {
            while (isActive) {
                _isOnline.value = probeNow()
                delay(15_000)
            }
        }
    }

    /** 立即探测一次真实可达性，并同步更新在线状态。 */
    suspend fun probeNow(): Boolean = withContext(Dispatchers.IO) {
        val ok = PROBE_URLS.firstOrNull { probe(it) } != null
        _isOnline.value = ok
        ok
    }

    /**
     * 单地址探测：先 HEAD，若服务器不允许 HEAD（405/403）再用带 Range 的 GET 兜底，
     * 避免「站点可用但拦 HEAD」被误判成离线。
     */
    private fun probe(url: String): Boolean {
        val headOk = runCatching {
            client.newCall(Request.Builder().url(url).head().build()).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        if (headOk) return true
        return runCatching {
            client.newCall(
                Request.Builder().url(url).header("Range", "bytes=0-1023").get().build()
            ).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun hasInternetCapability(): Boolean =
        cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

    private companion object {
        // 两个互不相关的公网地址，任一可达即视为在线
        val PROBE_URLS = listOf(
            "https://www.people.com.cn/rss/politics.xml",
            "https://www.solidot.org/index.rss"
        )
    }
}
