package com.joeyzh.android.walletdemo

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.util.Log
import com.joeyzh.android.walletdemo.watcher.AliveWatcherManger

/**
 * @Date 2026/1/16
 * @Create Joey 周晔
 * @Description 基础Application
 */
class BaseApplication:Application () {

    companion object {
        @SuppressLint("StaticFieldLeak")
        @JvmStatic
        lateinit var mContext: Context

    }
    override fun onCreate() {
        super.onCreate()
        mContext = applicationContext
        Log.e("Alive", "==============onCreate: ", )
        AliveWatcherManger.initialize(mContext)
        // 启动后台监控服务
        ServiceHelper.startAliveService(this)
    }
}