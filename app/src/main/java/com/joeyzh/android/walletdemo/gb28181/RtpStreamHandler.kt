package com.joeyzh.android.walletdemo.gb28181

import android.util.Log
import java.net.DatagramPacket
import java.net.DatagramSocket

/**
 * RTP 流处理器
 * 用于接收和处理 GB28181 协议中的 RTP 视频/音频流
 */
class RtpStreamHandler {

    companion object {
        private const val TAG = "RtpStreamHandler"
        private const val RTP_HEADER_SIZE = 12
        private const val PS_PACKET_SIZE = 188
    }

    private var videoSocket: DatagramSocket? = null
    private var audioSocket: DatagramSocket? = null
    private var isReceiving = false
    private var receiveThread: Thread? = null

    // RTP 回调
    var onRtpPacketReceived: ((RtpPacket) -> Unit)? = null
    var onPsPacketReceived: ((ByteArray) -> Unit)? = null

    // RTP 包数据类
    data class RtpPacket(
        val version: Int,
        val padding: Boolean,
        val extension: Boolean,
        val csrcCount: Int,
        val marker: Boolean,
        val payloadType: Int,
        val sequenceNumber: Int,
        val timestamp: Long,
        val ssrc: Long,
        val payload: ByteArray
    )

    /**
     * 开始接收 RTP 流
     * @param port RTP 接收端口
     */
    fun startReceiving(port: Int) {
        if (isReceiving) {
            Log.w(TAG, "正在接收中...")
            return
        }

        try {
            videoSocket = DatagramSocket(port)
            videoSocket?.soTimeout = 1000 // 1 秒超时

            isReceiving = true
            receiveThread = Thread {
                receiveRtpPackets()
            }
            receiveThread?.start()

            Log.d(TAG, "RTP 接收已启动，端口：$port")
        } catch (e: Exception) {
            Log.e(TAG, "启动 RTP 接收失败", e)
        }
    }

    /**
     * 停止接收
     */
    fun stopReceiving() {
        isReceiving = false
        receiveThread?.interrupt()
        receiveThread = null

        videoSocket?.close()
        videoSocket = null

        Log.d(TAG, "RTP 接收已停止")
    }

    /**
     * 接收 RTP 包
     */
    private fun receiveRtpPackets() {
        while (isReceiving && !Thread.currentThread().isInterrupted) {
            try {
                val buffer = ByteArray(2048)
                val packet = DatagramPacket(buffer, buffer.size)

                videoSocket?.receive(packet)

                if (packet.length > 0) {
                    val rtpPacket = parseRtpPacket(buffer, packet.length)
                    onRtpPacketReceived?.invoke(rtpPacket)

                    // 如果是 PS 流，进一步解析
                    if (rtpPacket.payloadType == 96) { // PS 流
                        parsePsStream(rtpPacket.payload)
                    }
                }
            } catch (e: Exception) {
                if (isReceiving) {
                    Log.e(TAG, "接收 RTP 包失败", e)
                }
            }
        }
    }

    /**
     * 解析 RTP 包
     */
    private fun parseRtpPacket(data: ByteArray, length: Int): RtpPacket {
        if (length < RTP_HEADER_SIZE) {
            throw IllegalArgumentException("RTP 包太小")
        }

        val firstByte = data[0].toInt() and 0xFF
        val secondByte = data[1].toInt() and 0xFF

        val version = (firstByte shr 6) and 0x03
        val padding = (firstByte shr 5) and 0x01 == 1
        val extension = (firstByte shr 4) and 0x01 == 1
        val csrcCount = firstByte and 0x0F

        val marker = (secondByte shr 7) and 0x01 == 1
        val payloadType = secondByte and 0x7F

        val sequenceNumber = ((data[2].toInt() and 0xFF) shl 8) or (data[3].toInt() and 0xFF)
        val timestamp = (((data[4].toInt() and 0xFF) shl 24) or
                ((data[5].toInt() and 0xFF) shl 16) or
                ((data[6].toInt() and 0xFF) shl 8) or
                (data[7].toInt() and 0xFF)).toLong()

        val ssrc = (((data[8].toInt() and 0xFF) shl 24) or
                ((data[9].toInt() and 0xFF) shl 16) or
                ((data[10].toInt() and 0xFF) shl 8) or
                (data[11].toInt() and 0xFF)).toLong()

        val payloadOffset = RTP_HEADER_SIZE + (csrcCount * 4)
        val payloadLength = length - payloadOffset

        val payload = if (payloadLength > 0) {
            data.copyOfRange(payloadOffset, length)
        } else {
            byteArrayOf()
        }

        return RtpPacket(
            version,
            padding,
            extension,
            csrcCount,
            marker,
            payloadType.toInt(),
            sequenceNumber,
            timestamp,
            ssrc,
            payload
        )
    }

    /**
     * 解析 PS 流
     */
    private fun parsePsStream(data: ByteArray) {
        // 查找 PS 包起始码 (0x000001BA)
        var i = 0
        while (i < data.size - 4) {
            if (data[i] == 0x00.toByte() &&
                data[i + 1] == 0x00.toByte() &&
                data[i + 2] == 0x01.toByte() &&
                data[i + 3] == 0xBA.toByte()
            ) {
                // 找到 PS 包头
                onPsPacketReceived?.invoke(data.copyOfRange(i, data.size))
                break
            }
            i++
        }
    }

    /**
     * 是否正在接收
     */
    fun isReceiving(): Boolean = isReceiving
}
