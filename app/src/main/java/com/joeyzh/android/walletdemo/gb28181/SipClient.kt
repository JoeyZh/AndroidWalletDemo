package com.joeyzh.android.walletdemo.gb28181

import android.util.Log
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * SIP 客户端
 * 用于 GB28181 协议中的会话发起
 *
 * 注意：这是一个简化实现，完整的 GB28181 需要使用专业的 SIP 库（如 PJSIP）
 */
class SipClient {

    companion object {
        private const val TAG = "SipClient"
        private const val DEFAULT_PORT = 5060
        private const val KEEP_ALIVE_INTERVAL = 30000L // 30 秒
        private const val RANDOM_PORT = 5060
        private const val RANDOM_TAG = "tag12345"
    }

    private var sipSocket: DatagramSocket? = null
    private var isRegistered = false
    private var keepAliveRunnable: Runnable? = null

    // SIP 配置
    data class SipConfig(
        val serverIp: String,
        val serverPort: Int = DEFAULT_PORT,
        val userId: String,
        val password: String,
        val domain: String
    )

    // 状态监听
    var onSipStatusChanged: ((SipStatus) -> Unit)? = null

    enum class SipStatus {
        IDLE,
        REGISTERING,
        REGISTERED,
        INVITING,
        CONNECTED,
        DISCONNECTED,
        ERROR
    }

    /**
     * 初始化 SIP
     */
    fun init(): Boolean {
        return try {
            sipSocket = DatagramSocket()
            Log.d(TAG, "SIP 初始化成功")
            true
        } catch (e: Exception) {
            Log.e(TAG, "SIP 初始化失败", e)
            false
        }
    }

    /**
     * 注册到 SIP 服务器
     */
    fun register(config: SipConfig): Boolean {
        return try {
            onSipStatusChanged?.invoke(SipStatus.REGISTERING)

            // 构建 REGISTER 消息
            val registerMessage = buildRegisterMessage(config)

            // 发送注册请求
            sendSipMessage(registerMessage, config.serverIp, config.serverPort)

            isRegistered = true
            onSipStatusChanged?.invoke(SipStatus.REGISTERED)

            // 启动心跳
            startKeepAlive(config)

            Log.d(TAG, "SIP 注册成功")
            true
        } catch (e: Exception) {
            Log.e(TAG, "SIP 注册失败", e)
            onSipStatusChanged?.invoke(SipStatus.ERROR)
            false
        }
    }

    /**
     * 发起 INVITE 会话
     */
    fun invite(config: SipConfig, targetId: String, sdpInfo: String): Boolean {
        return try {
            onSipStatusChanged?.invoke(SipStatus.INVITING)

            // 构建 INVITE 消息
            val inviteMessage = buildInviteMessage(config, targetId, sdpInfo)

            // 发送 INVITE 请求
            sendSipMessage(inviteMessage, config.serverIp, config.serverPort)

            Log.d(TAG, "SIP INVITE 已发送")
            true
        } catch (e: Exception) {
            Log.e(TAG, "SIP INVITE 失败", e)
            false
        }
    }

    /**
     * 发送 BYE 消息结束会话
     */
    fun bye(config: SipConfig, callId: String): Boolean {
        return try {
            val byeMessage = buildByeMessage(config, callId)
            sendSipMessage(byeMessage, config.serverIp, config.serverPort)

            isRegistered = false
            onSipStatusChanged?.invoke(SipStatus.DISCONNECTED)

            Log.d(TAG, "SIP 会话已结束")
            true
        } catch (e: Exception) {
            Log.e(TAG, "发送 BYE 失败", e)
            false
        }
    }

    /**
     * 发送 SIP 消息
     */
    private fun sendSipMessage(message: String, ip: String, port: Int) {
        try {
            val address = InetAddress.getByName(ip)
            val packet = DatagramPacket(
                message.toByteArray(),
                message.length,
                address,
                port
            )
            sipSocket?.send(packet)
            Log.d(TAG, "SIP 消息已发送：${message.lines().first()}")
        } catch (e: Exception) {
            Log.e(TAG, "发送 SIP 消息失败", e)
            throw e
        }
    }

    /**
     * 构建 REGISTER 消息
     */
    private fun buildRegisterMessage(config: SipConfig): String {
        val callId = generateCallId()
        val cseq = System.currentTimeMillis()

        return """REGISTER sip:${config.serverIp}:${config.serverPort} SIP/2.0
Via: SIP/2.0/UDP ${config.serverIp}:$RANDOM_PORT;branch=$callId
From: <sip:${config.userId}@${config.domain}>;tag=$RANDOM_TAG
To: <sip:${config.userId}@${config.domain}>
Call-ID: $callId
CSeq: $cseq REGISTER
Contact: <sip:${config.userId}@${config.serverIp}:$RANDOM_PORT>
Expires: 3600
Content-Length: 0

"""
    }

    /**
     * 构建 INVITE 消息
     */
    private fun buildInviteMessage(config: SipConfig, targetId: String, sdpInfo: String): String {
        val callId = generateCallId()
        val cseq = System.currentTimeMillis()

        return """INVITE sip:${targetId}@${config.serverIp}:${config.serverPort} SIP/2.0
Via: SIP/2.0/UDP ${config.serverIp}:$RANDOM_PORT;branch=$callId
From: <sip:${config.userId}@${config.domain}>;tag=$RANDOM_TAG
To: <sip:${targetId}@${config.domain}>
Call-ID: $callId
CSeq: $cseq INVITE
Contact: <sip:${config.userId}@${config.serverIp}:$RANDOM_PORT>
Content-Type: application/sdp
Content-Length: ${sdpInfo.length}

$sdpInfo
"""
    }

    /**
     * 构建 BYE 消息
     */
    private fun buildByeMessage(config: SipConfig, callId: String): String {
        val cseq = System.currentTimeMillis()

        return """BYE sip:${config.serverIp}:${config.serverPort} SIP/2.0
Via: SIP/2.0/UDP ${config.serverIp}:$RANDOM_PORT;branch=$callId
From: <sip:${config.userId}@${config.domain}>;tag=$RANDOM_TAG
To: <sip:${config.serverIp}@${config.domain}>
Call-ID: $callId
CSeq: $cseq BYE
Content-Length: 0

"""
    }

    /**
     * 构建 SDP 信息
     */
    fun buildSdpInfo(localIp: String, videoPort: Int, audioPort: Int): String {
        return """v=0
o=- 0 0 IN IP4 $localIp
s=GB28181 Session
c=IN IP4 $localIp
t=0 0
m=video $videoPort RTP/AVP 96
a=recvonly
a=rtpmap:96 PS/90000
m=audio $audioPort RTP/AVP 8
a=recvonly
a=rtpmap:8 PCMA/8000
"""
    }

    /**
     * 启动心跳保活
     */
    private fun startKeepAlive(config: SipConfig) {
        keepAliveRunnable = object : Runnable {
            override fun run() {
                try {
                    if (isRegistered) {
                        // 发送 NOTIFY 或 OPTIONS 作为心跳
                        val notifyMessage = buildNotifyMessage(config)
                        sendSipMessage(notifyMessage, config.serverIp, config.serverPort)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "心跳发送失败", e)
                }
            }
        }
        // 这里简化处理，实际需要使用 Handler 或线程池定期执行
    }

    /**
     * 构建 NOTIFY 消息（用于心跳）
     */
    private fun buildNotifyMessage(config: SipConfig): String {
        val callId = generateCallId()
        val cseq = System.currentTimeMillis()

        return """NOTIFY sip:${config.serverIp}:${config.serverPort} SIP/2.0
Via: SIP/2.0/UDP ${config.serverIp}:$RANDOM_PORT;branch=$callId
From: <sip:${config.userId}@${config.domain}>;tag=$RANDOM_TAG
To: <sip:${config.serverIp}@${config.domain}>
Call-ID: $callId
CSeq: $cseq NOTIFY
Contact: <sip:${config.userId}@${config.serverIp}:$RANDOM_PORT>
Event: keepalive
Content-Length: 0

"""
    }

    /**
     * 生成 Call-ID
     */
    private fun generateCallId(): String {
        return "${System.currentTimeMillis()}@${java.net.InetAddress.getLocalHost().hostAddress}"
    }

    /**
     * 释放资源
     */
    fun release() {
        try {
            sipSocket?.close()
            sipSocket = null
            isRegistered = false
            Log.d(TAG, "SIP 资源已释放")
        } catch (e: Exception) {
            Log.e(TAG, "释放 SIP 资源失败", e)
        }
    }

    /**
     * 是否已注册
     */
    fun isRegistered(): Boolean = isRegistered
}
