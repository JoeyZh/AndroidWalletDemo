package com.joeyzh.android.walletdemo.watcher

import com.joeyzh.android.walletdemo.watcher.model.AliveTraceModel

/**
 * @Date 2025/1/16  (修正年份为当前年份)
 * @Create Joey 周晔
 * @Description 状态监听接口
 */
interface IAliveWatcher {

    /**
     * 执行状态监控操作
     * @param model 监控模型数据
     * @return 返回更新后的监控模型数据
     */
    fun actionWatcher(): AliveTraceModel
}
