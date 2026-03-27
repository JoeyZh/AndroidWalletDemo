package com.joeyzh.android.walletdemo.gb28181

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.joeyzh.android.walletdemo.R
import java.net.InetAddress

/**
 * GB28181 直播 Activity
 * 实现 SIP 会话发起 + RTP 流传输
 */
class GB28181Activity : AppCompatActivity() {

    companion object {
        private const val TAG = "GB28181Activity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET
        )
    }

    private lateinit var sipClient: SipClient
    private lateinit var rtpStreamHandler: RtpStreamHandler

    // UI 组件
    private lateinit var etServerIp: EditText
    private lateinit var etUserId: EditText
    private lateinit var etPassword: EditText
    private lateinit var etTargetId: EditText
    private lateinit var tvStatus: TextView
    private lateinit var btnConnect: Button
    private lateinit var btnDisconnect: Button

    private var isConnected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gb28181)

        sipClient = SipClient()
        rtpStreamHandler = RtpStreamHandler()

        initViews()

        // 检查权限
        if (allPermissionsGranted()) {
            // 权限已有
        } else {
            ActivityCompat.requestPermissions(
                this,
                REQUIRED_PERMISSIONS,
                REQUEST_CODE_PERMISSIONS
            )
        }
    }

    private fun initViews() {
        etServerIp = findViewById(R.id.etServerIp)
        etUserId = findViewById(R.id.etUserId)
        etPassword = findViewById(R.id.etPassword)
        etTargetId = findViewById(R.id.etTargetId)
        tvStatus = findViewById(R.id.tvStatus)
        btnConnect = findViewById(R.id.btnConnect)
        btnDisconnect = findViewById(R.id.btnDisconnect)

        // 默认值
        etServerIp.setText("192.168.1.100")
        etUserId.setText("34020000002000000001")
        etPassword.setText("123456")
        etTargetId.setText("34020000001110000001")

        // 连接按钮
        btnConnect.setOnClickListener {
            connectToServer()
        }

        // 断开按钮
        btnDisconnect.setOnClickListener {
            disconnectFromServer()
        }

        // SIP 状态监听
        sipClient.onSipStatusChanged = { status ->
            runOnUiThread {
                when (status) {
                    SipClient.SipStatus.REGISTERING -> {
                        tvStatus.text = "状态：正在注册..."
                    }
                    SipClient.SipStatus.REGISTERED -> {
                        tvStatus.text = "状态：已注册"
                    }
                    SipClient.SipStatus.INVITING -> {
                        tvStatus.text = "状态：正在邀请..."
                    }
                    SipClient.SipStatus.CONNECTED -> {
                        tvStatus.text = "状态：已连接"
                        isConnected = true
                        btnConnect.isEnabled = false
                        btnDisconnect.isEnabled = true
                    }
                    SipClient.SipStatus.DISCONNECTED -> {
                        tvStatus.text = "状态：已断开"
                        isConnected = false
                        btnConnect.isEnabled = true
                        btnDisconnect.isEnabled = false
                    }
                    SipClient.SipStatus.ERROR -> {
                        tvStatus.text = "状态：错误"
                        Toast.makeText(this, "SIP 连接错误", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        tvStatus.text = "状态：空闲"
                    }
                }
            }
        }

        // RTP 包接收监听
        rtpStreamHandler.onRtpPacketReceived = { packet ->
            Log.d(TAG, "收到 RTP 包：seq=${packet.sequenceNumber}, ts=${packet.timestamp}")
        }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                Toast.makeText(this, "权限已获取", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "需要相关权限", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun connectToServer() {
        val serverIp = etServerIp.text.toString().trim()
        val userId = etUserId.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val targetId = etTargetId.text.toString().trim()

        if (serverIp.isEmpty() || userId.isEmpty()) {
            Toast.makeText(this, "请填写服务器地址和用户 ID", Toast.LENGTH_SHORT).show()
            return
        }

        // 初始化 SIP
        if (!sipClient.init()) {
            Toast.makeText(this, "SIP 初始化失败", Toast.LENGTH_SHORT).show()
            return
        }

        // 创建配置
        val config = SipClient.SipConfig(
            serverIp = serverIp,
            userId = userId,
            password = password,
            domain = serverIp
        )

        // 注册
        if (!sipClient.register(config)) {
            Toast.makeText(this, "SIP 注册失败", Toast.LENGTH_SHORT).show()
            return
        }

        // 获取本地 IP
        val localIp = try {
            InetAddress.getLocalHost().hostAddress
        } catch (e: Exception) {
            "127.0.0.1"
        }

        // 构建 SDP
        val videoPort = 10000 // 视频接收端口
        val audioPort = 10002 // 音频接收端口
        val sdpInfo = sipClient.buildSdpInfo(localIp, videoPort, audioPort)

        // 发送 INVITE
        sipClient.invite(config, targetId, sdpInfo)

        // 开始接收 RTP 流
        rtpStreamHandler.startReceiving(videoPort)

        Toast.makeText(this, "正在连接...", Toast.LENGTH_SHORT).show()
    }

    private fun disconnectFromServer() {
        val serverIp = etServerIp.text.toString().trim()
        val userId = etUserId.text.toString().trim()

        val config = SipClient.SipConfig(
            serverIp = serverIp,
            userId = userId,
            password = "",
            domain = serverIp
        )

        // 发送 BYE 结束会话
        sipClient.bye(config, "")

        // 停止接收
        rtpStreamHandler.stopReceiving()

        // 释放资源
        sipClient.release()

        isConnected = false
        btnConnect.isEnabled = true
        btnDisconnect.isEnabled = false

        Toast.makeText(this, "已断开连接", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        rtpStreamHandler.stopReceiving()
        sipClient.release()
    }
}
