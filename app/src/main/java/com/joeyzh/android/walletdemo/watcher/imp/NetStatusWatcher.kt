package com.joeyzh.android.walletdemo.watcher.imp

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.joeyzh.android.walletdemo.watcher.IAliveWatcher
import com.joeyzh.android.walletdemo.watcher.model.AliveTraceModel
import com.joeyzh.android.walletdemo.watcher.model.AliveTraceType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.lang.ref.WeakReference
import java.util.Date

data class NetworkStatus(
    val netWorkType: Int,
    val networkTypeName: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * @Date 2024/1/16
 * @Create Joey 周晔
 * @Description 监控网络联网变化，比如从wifi切换成4G
 */
class NetStatusWatcher : IAliveWatcher {

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: NetworkCallback? = null
    private var currentStatus: NetworkStatus? = null


    private val _networkStatusFlow = MutableSharedFlow<AliveTraceModel>()
    val networkStatusFlow: SharedFlow<AliveTraceModel> = _networkStatusFlow.asSharedFlow()

    override fun actionWatcher(): AliveTraceModel {
        // 实现网络状态监控的具体逻辑
        return AliveTraceModel(AliveTraceType.NET_CONNECTION_TYPE_CHANGED, Date(), currentStatus?.networkTypeName ?: "UNKNOWN")
    }

    fun start(context: Context) {
        // 使用 WeakReference 避免内存泄漏
        val contextRef = WeakReference(context.applicationContext)
        // 启动网络状态监听
        if (connectivityManager == null) {
            contextRef.get()?.let {
                connectivityManager =
                    it.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            }
        }
        if (connectivityManager == null) {
            return
        }

        if (networkCallback == null) {
            networkCallback = NetworkCallback()
            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            connectivityManager?.registerNetworkCallback(networkRequest, networkCallback!!)
        }
    }

    fun stop() {
        networkCallback?.let {
            connectivityManager?.unregisterNetworkCallback(it)
        }
    }

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    inner class NetworkCallback : ConnectivityManager.NetworkCallback() {

        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            Log.i("Alive", "onAvailable")
            val newNetworkType = getNetworkType(network)
            if (currentStatus == null||currentStatus?.netWorkType != newNetworkType) {
                // 网络类型发生变化
                onNetworkChanged(newNetworkType, newNetworkType)
            }
        }

        override fun onLost(network: Network) {
            super.onLost(network)
            Log.i("Alive", "onLost: ")

            // 网络连接丢失
            onNetworkDisconnected()
            currentStatus = null
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            super.onCapabilitiesChanged(network, networkCapabilities)
//            Log.i("Alive", "onCapabilitiesChanged: ")
            // 网络功能发生变化
            onNetworkCapabilitiesChanged(network, networkCapabilities)
//            val newNetworkType = getNetworkType(network)
//            if (currentStatus == null||currentStatus?.netWorkType != newNetworkType) {
//                // 网络类型发生变化
//                onNetworkChanged(newNetworkType, newNetworkType)
//            }
        }
    }

    private fun getNetworkType(network: Network): Int {
        val capabilities = connectivityManager?.getNetworkCapabilities(network)
        return when {
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> {
                1 // WIFI
            }

            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> {
                2 // CELLULAR
            }

            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> {
                3 // ETHERNET
            }

            else -> -1 // UNKNOWN
        }
    }

    private fun onNetworkChanged(oldType: Int, newType: Int) {
        // 处理网络类型变化事件
        val networkTypeName = when (newType) {
            1 -> "WIFI"
            2 -> "CELLULAR"
            3 -> "ETHERNET"
            else -> "UNKNOWN"
        }

        currentStatus?.let {
            if(it.netWorkType != newType){
                currentStatus = NetworkStatus(newType, networkTypeName)
                // 不会阻塞，使用 tryEmit
                _networkStatusFlow.tryEmit(actionWatcher())
            }
        }
        Log.d("Alive变化","Network changed from $oldType to $newType ($networkTypeName)")

    }

    private fun onNetworkDisconnected() {
        // 处理网络断开事件
        println("Network disconnected")
    }

    private fun onNetworkCapabilitiesChanged(
        network: Network,
        capabilities: NetworkCapabilities
    ) {
        // 处理网络功能变化事件
        println("Network capabilities changed")
    }
}
