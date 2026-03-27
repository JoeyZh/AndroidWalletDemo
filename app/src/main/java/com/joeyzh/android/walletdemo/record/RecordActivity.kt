package com.joeyzh.android.walletdemo.record

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.joeyzh.android.walletdemo.R
import java.io.File
import kotlinx.coroutines.launch

/**
 * 录像 Activity
 * 使用 Camera2 API (通过 CameraX VideoCapture) 实现视频录制功能
 */
class RecordActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "RecordActivity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    }

    private lateinit var videoRecorder: VideoRecorder
    private lateinit var previewView: PreviewView
    private lateinit var btnRecord: ImageButton
    private lateinit var btnToggleCamera: ImageButton
    private lateinit var btnSwitchCamera: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record)

        videoRecorder = VideoRecorder(this)

        initViews()

        // 检查权限
        if (allPermissionsGranted()) {
            startRecording()
        } else {
            ActivityCompat.requestPermissions(
                this,
                REQUIRED_PERMISSIONS,
                REQUEST_CODE_PERMISSIONS
            )
        }
    }

    private fun initViews() {
        previewView = findViewById(R.id.previewView)
        previewView.scaleType = PreviewView.ScaleType.FILL_CENTER

        // 录制按钮
        btnRecord = findViewById(R.id.btnRecord)
        btnRecord.setOnClickListener {
            if (videoRecorder.isRecording()) {
                stopRecording()
            } else {
                startRecordingClick()
            }
        }

        // 切换摄像头按钮
        btnToggleCamera = findViewById(R.id.btnToggleCamera)
        btnToggleCamera.setOnClickListener {
            toggleCamera()
        }

        // 暂停/恢复按钮
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera)
        btnSwitchCamera.setOnClickListener {
            if (videoRecorder.isRecording()) {
                // 暂停/恢复功能可以在这里扩展
                Toast.makeText(this, "暂停/恢复功能", Toast.LENGTH_SHORT).show()
            }
        }

        // 监听录制状态
        videoRecorder.onRecordingStatusChanged = { state ->
            runOnUiThread {
                when (state) {
                    VideoRecorder.RecordingState.RECORDING -> {
                        btnRecord.setImageResource(android.R.drawable.ic_media_pause)
                        btnRecord.contentDescription = "停止录制"
                    }
                    else -> {
                        btnRecord.setImageResource(android.R.drawable.ic_media_play)
                        btnRecord.contentDescription = "开始录制"
                    }
                }
            }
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
                startRecording()
            } else {
                Toast.makeText(
                    this,
                    "需要相机和录音权限才能使用此功能",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }

    private fun startRecording() {
        videoRecorder.initCamera {
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    videoRecorder.bindPreview(previewView)
                    videoRecorder.prepareRecording()
                }
            }
        }
    }

    private fun startRecordingClick() {
        // 创建保存目录
        val saveDirectory = File(getExternalFilesDir(null), "video_records")
        if (!saveDirectory.exists()) {
            saveDirectory.mkdirs()
        }

        videoRecorder.startRecording(saveDirectory)
    }

    private fun stopRecording() {
        videoRecorder.stopRecording()
        Toast.makeText(this, "视频已保存", Toast.LENGTH_SHORT).show()
    }

    private fun toggleCamera() {
        videoRecorder.toggleCamera()
        videoRecorder.release()
        startRecording()
    }

    override fun onDestroy() {
        super.onDestroy()
        videoRecorder.release()
    }
}
