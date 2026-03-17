package com.joeyzh.android.walletdemo.watcher.imp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
 * @Description 监听屏幕开关锁屏
 */
class ScreenLockWatcher : IAliveWatcher {

    private var screenReceiver: ScreenReceiver? = null
    private var contextRef: WeakReference<Context>? = null
    private val _screenStatusFlow = MutableSharedFlow<AliveTraceModel>()
    val screenStatusFlow: SharedFlow<AliveTraceModel> = _screenStatusFlow.asSharedFlow()

    override fun actionWatcher(): AliveTraceModel = AliveTraceModel(
        type = AliveTraceType.SCREEN_LOCK_CHANGED,
        timescale = Date()
    )

    fun start(context: Context) {
        // 使用 WeakReference 避免内存泄漏
        contextRef = WeakReference(context.applicationContext)

        if (screenReceiver == null) {
            screenReceiver = ScreenReceiver()
            val intentFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }

            contextRef?.get()?.registerReceiver(screenReceiver, intentFilter)
        }
    }

    fun stop() {
        try {
            screenReceiver?.let { receiver ->
                contextRef?.get()?.unregisterReceiver(receiver)
            }
        } catch (e: IllegalArgumentException) {
            // 可能已经注销过了
        } finally {
            screenReceiver = null
            contextRef?.clear()
            contextRef = null
        }
    }

    private inner class ScreenReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // 屏幕关闭（锁屏）
                    emitScreenStatus(true)
                }

                Intent.ACTION_SCREEN_ON -> {
                    // 屏幕开启（解锁）
                    emitScreenStatus(false)
                }

                Intent.ACTION_USER_PRESENT -> {
                    // 用户解锁设备
                    emitScreenStatus(false)
                }
            }
        }

        private fun emitScreenStatus(isLocked: Boolean) {
            val model = AliveTraceModel(
                type = AliveTraceType.SCREEN_LOCK_CHANGED,
                timescale = Date(),
                typeName = if (isLocked) "SCREEN_LOCKED" else "SCREEN_UNLOCKED"
            )
            Log.d("alive变化", "emitScreenStatus: ${isLocked}")
            _screenStatusFlow.tryEmit(model)
        }
    }
}
