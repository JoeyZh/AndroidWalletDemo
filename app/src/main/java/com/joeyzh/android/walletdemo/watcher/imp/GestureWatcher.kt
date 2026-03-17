package com.joeyzh.android.walletdemo.watcher.imp

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
 * @Date 2026/3/17
 * @Create Joey 周晔
 * @Description 手机拿起放下手势监听
 */
class GestureWatcher : IAliveWatcher {

    companion object {
        private const val TAG = "GestureWatcher"
        
        // 传感器数据阈值（根据实际设备调整）
        private const val MOVEMENT_THRESHOLD = 0.3f      // 动作检测阈值（delta）- 检测到明显运动
        private const val STABLE_THRESHOLD = 0.08f       // 静止状态阈值（delta）- 判定为静止
        private const val TIME_INTERVAL = 100L           // 时间间隔（毫秒）
        private const val STABLE_COUNT_THRESHOLD = 8     // 连续静止次数判定为放下（约 0.8 秒）
        
        // Y 轴变化阈值 - 用于辅助判断拿起动作（从日志看，拿起时 Y 轴变化明显：0.37 → 4.5-5.4）
        private const val Y_AXIS_MOVEMENT_THRESHOLD = 1.5f  // Y 轴变化超过此值判定为有动作
    }

    private var sensorManager: SensorManager? = null
    private var accelerometerSensor: Sensor? = null
    private var contextRef: WeakReference<Context>? = null
    
    private var lastUpdate = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var isPhonePickedUp = false  // 当前是否处于拿起状态
    private var stableCount = 0          // 连续静止计数
    private var lastYForPickup = 0f      // 用于检测拿起时的 Y 轴基准值

    private val _gestureStatusFlow = MutableSharedFlow<AliveTraceModel>()
    val gestureStatusFlow: SharedFlow<AliveTraceModel> = _gestureStatusFlow.asSharedFlow()

    override fun actionWatcher(): AliveTraceModel = AliveTraceModel(
        type = AliveTraceType.GESTURE_CHANGED,
        timescale = Date()
    )

    fun start(context: Context) {
        // 使用 WeakReference 避免内存泄漏
        contextRef = WeakReference(context.applicationContext)
        
        contextRef?.get()?.let {
            sensorManager = it.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            accelerometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            
            if (accelerometerSensor == null) {
                Log.e(TAG, "设备不支持加速度传感器")
                return
            }
            
            // 注册传感器监听器，使用最快更新频率
            sensorManager?.registerListener(
                sensorEventListener,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
            
            Log.d(TAG, "GestureWatcher 启动")
        }
    }

    fun stop() {
        sensorEventListener.let { listener ->
            sensorManager?.unregisterListener(listener)
        }
        sensorManager = null
        contextRef?.clear()
        contextRef = null
        Log.d(TAG, "GestureWatcher 停止")
    }

    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null) return
            
            val currentTime = System.currentTimeMillis()
            
            // 限制更新频率，避免过于频繁
            if ((currentTime - lastUpdate) < TIME_INTERVAL) {
                return
            }
            
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            
            // 计算加速度变化
            val deltaX = kotlin.math.abs(x - lastX)
            val deltaY = kotlin.math.abs(y - lastY)
            val deltaZ = kotlin.math.abs(z - lastZ)
            
            // 计算总加速度变化
            val totalDelta = sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)
            
            // 计算 Y 轴的变化量（用于辅助判断拿起动作）
            val yDelta = if (lastY != 0f) kotlin.math.abs(y - lastYForPickup) else 0f
            
//            Log.d(TAG, "onSensorChanged: x=$x, y=$y, z=$z, delta=$totalDelta, yDelta=$yDelta, pickedUp=$isPhonePickedUp, stableCount=$stableCount")
            
            // 检测拿起动作：检测到明显的运动
            // 条件 1：总加速度变化超过阈值
            // 条件 2：Y 轴有明显变化（从日志看，拿起时 Y 轴从 0.37 变到 4.5-5.4）
            if (!isPhonePickedUp && (totalDelta > MOVEMENT_THRESHOLD || yDelta > Y_AXIS_MOVEMENT_THRESHOLD)) {
                isPhonePickedUp = true
                stableCount = 0
                emitGestureStatus(true, "PHONE_PICKED_UP")
                Log.i(TAG, ">>> 检测到手机被拿起 (delta=$totalDelta, yDelta=$yDelta)")
            }
            
            // 检测放下动作：连续多次检测到静止状态
            if (isPhonePickedUp) {
                if (totalDelta < STABLE_THRESHOLD) {
                    stableCount++
                    Log.d(TAG, "静止计数：$stableCount / $STABLE_COUNT_THRESHOLD")
                    
                    // 连续多次静止，判定为已放下
                    if (stableCount >= STABLE_COUNT_THRESHOLD) {
                        isPhonePickedUp = false
                        stableCount = 0
                        lastYForPickup = y  // 更新 Y 轴基准值
                        emitGestureStatus(false, "PHONE_PUT_DOWN")
                        Log.i(TAG, "<<< 检测到手机被放下 (连续静止 $stableCount 次)")
                    }
                } else {
                    // 如果又有动作，重置计数
                    stableCount = 0
                }
            }
            
            // 更新上次的值
            lastX = x
            // 只在静止或刚拿起时更新 Y 轴基准值
            if (!isPhonePickedUp || stableCount == 0) {
                lastYForPickup = y
            }
            lastY = y
            lastZ = z
            lastUpdate = currentTime
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // 传感器精度变化
            Log.d(TAG, "onAccuracyChanged: $accuracy")
        }
    }
    
    /**
     * 发射手势状态变化事件
     */
    private fun emitGestureStatus(isPickedUp: Boolean, status: String) {
        val model = AliveTraceModel(
            type = AliveTraceType.GESTURE_CHANGED,
            timescale = Date(),
            typeName = status
        )
        _gestureStatusFlow.tryEmit(model)
        Log.i("alive 变化", "emitGestureStatus: ${isPickedUp}. ${status}")
    }
}

// 辅助函数：计算平方根
private fun sqrt(value: Float): Float {
    return kotlin.math.sqrt(value.toDouble()).toFloat()
}
