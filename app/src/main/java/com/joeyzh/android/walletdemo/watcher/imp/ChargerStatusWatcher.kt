package com.joeyzh.android.walletdemo.watcher.imp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import com.joeyzh.android.walletdemo.watcher.IAliveWatcher
import com.joeyzh.android.walletdemo.watcher.model.AliveTraceModel
import com.joeyzh.android.walletdemo.watcher.model.AliveTraceType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.lang.ref.WeakReference
import java.util.Date


/**
 * @Date 2024/1/16
 * @Create Joey 周晔
 * @Description 充电线插拔监听
 */
class ChargerStatusWatcher: IAliveWatcher {

    private var chargerReceiver: ChargerReceiver? = null
    private var contextRef: WeakReference<Context>? = null

    private val _chargerStatusFlow = MutableSharedFlow<AliveTraceModel>()
    val chargerStatusFlow: SharedFlow<AliveTraceModel> = _chargerStatusFlow.asSharedFlow()

    override fun actionWatcher(): AliveTraceModel = AliveTraceModel(
        type = AliveTraceType.CHANGER_STATUE_CHANGED,
        timescale = Date()
    )

    fun start(context: Context) {
        // 使用 WeakReference 避免内存泄漏
        contextRef = WeakReference(context.applicationContext)

        if (chargerReceiver == null) {
            chargerReceiver = ChargerReceiver()
            val intentFilter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
            }

            contextRef?.get()?.registerReceiver(chargerReceiver, intentFilter)
        }
    }

    fun stop() {
        try {
            chargerReceiver?.let { receiver ->
                contextRef?.get()?.unregisterReceiver(receiver)
            }
        } catch (e: IllegalArgumentException) {
            // 可能已经注销过了
        } finally {
            chargerReceiver = null
            contextRef?.clear()
            contextRef = null
        }
    }

    private inner class ChargerReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    // 充电连接
                    emitChargerStatus(true, "POWER_CONNECTED")
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    // 充电断开
                    emitChargerStatus(false, "POWER_DISCONNECTED")
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    // 电池状态变化，可以获取充电类型
                    val chargePlug = intent.getIntExtra("plugged", -1)
                    val isWireless = chargePlug == BatteryManager.BATTERY_PLUGGED_WIRELESS
                    if (isWireless) {
                        emitChargerStatus(true, "WIRELESS_CHARGING")
                    }
                }
            }
        }

        private fun emitChargerStatus(isConnected: Boolean, status: String) {
            val model = AliveTraceModel(
                type = AliveTraceType.CHANGER_STATUE_CHANGED,
                timescale = Date(),
                typeName = status
            )
            _chargerStatusFlow.tryEmit(model)
            Log.i("alive变化", "emitChargerStatus: ${isConnected}. ${status}")
        }
    }
}
