package com.joeyzh.android.walletdemo.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.joeyzh.android.walletdemo.R
import com.joeyzh.android.walletdemo.watcher.AliveWatcherManger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

/**
 * @Date 2024/1/16
 * @Create Joey 周晔
 * @Description 后台常驻服务，用于持续监控各种状态
 */
class AliveService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val CHANNEL_ID = "AliveServiceChannel"
    private val NOTIFICATION_ID = 1000
    private var timer: Timer? = null
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate() {
        super.onCreate()
        // 初始化 SharedPreferences
        sharedPreferences = getSharedPreferences("alive_service_prefs", Context.MODE_PRIVATE)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 启动前台服务
        startForeground(NOTIFICATION_ID, createNotification())
        Log.d("Alive", "==========onStartCommand: ")
        // 初始化状态监控管理器
        serviceScope.launch {
            AliveWatcherManger.initialize(this@AliveService)
        }

        // 启动计时器，每隔 5 秒打印一次数据
        startTimer()

        return START_STICKY // 服务被杀死后自动重启
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        // 停止计时器
        stopTimer()
        // 清理资源
        AliveWatcherManger.cleanup()
        serviceScope.cancel()
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("我很好")
            .setContentText("我在后台运行中，和家人保持联系注意身体")
            .setSmallIcon(R.drawable.ic_receive) // 需要准备通知图标
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true) // 设置为持续通知
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "我很好",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "用于监控网络连接和屏幕状态的后台服务"
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * 启动计时器，每隔 5 秒打印一次数据
     */
    private fun startTimer() {
        stopTimer()
        timer = Timer("AliveServiceTimer")
        timer?.schedule(object : TimerTask() {
            private var count = 0
            override fun run() {
                count++
                val currentTime = System.currentTimeMillis()
                val timestamp = formatTimestamp(currentTime)
                
                // 记录执行时间到 SharedPreferences
                saveTimerExecutionTime(count, timestamp)
                
                Log.d("Alive", "==========计时器第 $count 次执行：服务运行中...")
                Log.d("Alive", "执行时间：$timestamp")
            }
        }, 0, 5000) // 立即开始，每隔 5 秒执行一次
    }

    /**
     * 停止计时器，释放资源
     */
    private fun stopTimer() {
        timer?.cancel()
        timer = null
        Log.d("Alive", "==========计时器已停止")
    }

    /**
     * 格式化时间戳为可读格式
     */
    private fun formatTimestamp(timestamp: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestamp))
    }

    /**
     * 保存计时器执行时间到 SharedPreferences
     */
    private fun saveTimerExecutionTime(count: Int, timestamp: String) {
        sharedPreferences.edit().apply {
            // 更新最新执行时间
            putString("last_execution_time", timestamp)
            putInt("last_execution_count", count)
            // 记录总执行次数
            putInt("total_execution_count", count)
            apply()
        }
    }
}
