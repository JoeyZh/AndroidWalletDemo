package com.joeyzh.android.walletdemo.watcher

import android.content.Context
import com.joeyzh.android.walletdemo.watcher.imp.ChargerStatusWatcher
import com.joeyzh.android.walletdemo.watcher.imp.GestureWatcher
import com.joeyzh.android.walletdemo.watcher.imp.NetStatusWatcher
import com.joeyzh.android.walletdemo.watcher.imp.ScreenLockWatcher
import com.joeyzh.android.walletdemo.watcher.model.AliveTraceModel
import kotlinx.coroutines.flow.SharedFlow

/**
 * @Date 2024/1/16
 * @Create Joey 周晔
 * @Description 生命监听管理器
 */
object AliveWatcherManger {
    private val netStatusWatcher = NetStatusWatcher()
    private val screenLockWatcher = ScreenLockWatcher()
    private val chargerStatusWatcher = ChargerStatusWatcher()
    private val gestureWatcher = GestureWatcher()

    fun initialize(context: Context) {
//        netStatusWatcher.start(context)
//        screenLockWatcher.start(context)
//        chargerStatusWatcher.start(context)
        gestureWatcher.start(context)
    }

    fun getNetworkStatusFlow(): SharedFlow<AliveTraceModel> {
        return netStatusWatcher.networkStatusFlow
    }

    fun getScreenStatusFlow(): SharedFlow<AliveTraceModel> {
        return screenLockWatcher.screenStatusFlow
    }

    fun getChargerStatusFlow(): SharedFlow<AliveTraceModel> {
        return chargerStatusWatcher.chargerStatusFlow
    }
    fun getGestureStatusFlow(): SharedFlow<AliveTraceModel> {
        return gestureWatcher.gestureStatusFlow
    }

    fun cleanup() {
//        netStatusWatcher.stop()
//        screenLockWatcher.stop()
//        chargerStatusWatcher.stop()
        gestureWatcher.stop()
    }
}
