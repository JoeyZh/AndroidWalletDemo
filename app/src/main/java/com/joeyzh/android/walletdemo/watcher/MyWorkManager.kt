package com.joeyzh.android.walletdemo.watcher

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.joeyzh.android.walletdemo.watcher.imp.ChargerStatusWatcher
import com.joeyzh.android.walletdemo.watcher.imp.NetStatusWatcher
import java.util.concurrent.TimeUnit

/**
 * @Date 2026/3/16
 * @Create Joey 周晔
 * @Description 使用 WorkManager 实现网络连接和充电状态监控
 */
class MyWorkManager {

    companion object {
        private const val TAG = "MyWorkManager"
        
        // 网络状态监控 Worker 的唯一标识
        private const val NETWORK_WATCHER_WORK_NAME = "network_watcher_work"
        
        // 充电状态监控 Worker 的唯一标识
        private const val CHARGER_WATCHER_WORK_NAME = "charger_watcher_work"
        
        /**
         * 初始化并启动所有监控任务
         */
        fun initialize(context: Context) {
            Log.d(TAG, "初始化 WorkManager 监控任务")
            
            // 启动网络状态监控
            startNetworkWatcher(context)
            
            // 启动充电状态监控
            startChargerWatcher(context)
        }
        
        /**
         * 停止所有监控任务
         */
        fun stopAll(context: Context) {
            Log.d(TAG, "停止所有 WorkManager 监控任务")
            
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(NETWORK_WATCHER_WORK_NAME)
            workManager.cancelUniqueWork(CHARGER_WATCHER_WORK_NAME)
        }
        
        /**
         * 启动网络状态监控
         * 使用 Constraints 约束，仅在联网时执行
         */
        private fun startNetworkWatcher(context: Context) {
            Log.d(TAG, "启动网络状态监控")
            
            // 创建工作约束：需要网络连接
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            // 创建周期性工作请求，每 15 分钟执行一次（WorkManager 最小间隔）
            val workRequest = PeriodicWorkRequestBuilder<NetworkWatcherWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .addTag(NETWORK_WATCHER_WORK_NAME)
                .build()
            
            //  enqueue 唯一的工作，如果已存在则替换
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NETWORK_WATCHER_WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                workRequest
            )
        }
        
        /**
         * 启动充电状态监控
         * 使用 Constraints 约束，仅在充电时执行
         */
        private fun startChargerWatcher(context: Context) {
            Log.d(TAG, "启动充电状态监控")
            
            // 创建工作约束：需要充电
            val constraints = Constraints.Builder()
                .setRequiresCharging(true)
                .build()
            
            // 创建周期性工作请求，每 15 分钟执行一次
            val workRequest = PeriodicWorkRequestBuilder<ChargerWatcherWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .addTag(CHARGER_WATCHER_WORK_NAME)
                .build()
            
            // enqueue 唯一的工作，如果已存在则替换
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                CHARGER_WATCHER_WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                workRequest
            )
        }
    }
    
    /**
     * 网络状态监控 Worker
     */
    class NetworkWatcherWorker(
        context: Context,
        params: WorkerParameters
    ) : CoroutineWorker(context, params) {
        
        override suspend fun doWork(): Result {
            Log.d(TAG, "NetworkWatcherWorker 执行 - 网络状态检查")
            
            try {
                // 创建网络状态监控器并执行一次检查
                val netWatcher = NetStatusWatcher()
                val result = netWatcher.actionWatcher()
                
                Log.d(TAG, "NetworkWatcherWorker 执行成功：${result.type}")
                
                // 返回成功结果
                return Result.success()
            } catch (e: Exception) {
                Log.e(TAG, "NetworkWatcherWorker 执行失败", e)
                return Result.retry() // 重试
            }
        }
    }
    
    /**
     * 充电状态监控 Worker
     */
    class ChargerWatcherWorker(
        context: Context,
        params: WorkerParameters
    ) : CoroutineWorker(context, params) {
        
        override suspend fun doWork(): Result {
            Log.d(TAG, "ChargerWatcherWorker 执行 - 充电状态检查")
            
            try {
                // 创建充电状态监控器并执行一次检查
                val chargerWatcher = ChargerStatusWatcher()
                val result = chargerWatcher.actionWatcher()
                
                Log.d(TAG, "ChargerWatcherWorker 执行成功：${result.type}")
                
                // 返回成功结果
                return Result.success()
            } catch (e: Exception) {
                Log.e(TAG, "ChargerWatcherWorker 执行失败", e)
                return Result.retry() // 重试
            }
        }
    }
}
