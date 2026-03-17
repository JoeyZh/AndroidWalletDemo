package com.joeyzh.android.walletdemo.watcher.model

import java.util.Date


/**
* @Date 2026/1/16 
* @Create Joey 周晔
* @Description 监听事件定义
*/data class AliveTraceModel(
    // 事件类型
    val type: AliveTraceType,
    // 发生时间
    val timescale: Date,

    val  typeName: String? = null,
)

/**
 * 触发事件类型枚举
 */
enum class AliveTraceType {
    /**
     * 联网状态类型变化，wifi边城蜂窝网，蜂窝网变 wifi
     */
    NET_CONNECTION_TYPE_CHANGED,

    /**
     * 锁屏状态变化,用户锁屏，用户解锁
     */
    SCREEN_LOCK_CHANGED,

    /**
     * 监听手机充电插拔
     */
    CHANGER_STATUE_CHANGED,
    /**
     * 监听手机的拿起放下
     */
    GESTURE_CHANGED,
    /**
     * 主动打卡
     */
    POSITIVE_CHECKED

}