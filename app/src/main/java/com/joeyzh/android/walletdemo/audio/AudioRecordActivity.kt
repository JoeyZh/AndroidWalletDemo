package com.joeyzh.android.walletdemo.audio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.joeyzh.android.walletdemo.R
import java.io.File

/**
 * 录音 Activity
 * 使用 MediaRecorder 实现录音功能
 */
class AudioRecordActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "AudioRecordActivity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.RECORD_AUDIO)
    }

    private lateinit var audioRecorder: AudioRecorder
    private lateinit var btnRecord: ImageButton
    private lateinit var btnPause: ImageButton
    private lateinit var tvStatus: TextView
    private lateinit var tvAmplitude: TextView
    private lateinit var amplitudeSeekBar: SeekBar

    private val handler = Handler(Looper.getMainLooper())
    private var updateAmplitudeRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_record)

        audioRecorder = AudioRecorder()

        initViews()

        // 检查权限
        if (allPermissionsGranted()) {
            // 权限已有，不自动开始录音，等用户操作
        } else {
            ActivityCompat.requestPermissions(
                this,
                REQUIRED_PERMISSIONS,
                REQUEST_CODE_PERMISSIONS
            )
        }
    }

    private fun initViews() {
        tvStatus = findViewById(R.id.tvStatus)
        tvAmplitude = findViewById(R.id.tvAmplitude)
        btnRecord = findViewById(R.id.btnRecord)
        btnPause = findViewById(R.id.btnPause)
        amplitudeSeekBar = findViewById(R.id.amplitudeSeekBar)

        // 录音按钮
        btnRecord.setOnClickListener {
            if (audioRecorder.isRecording()) {
                stopRecording()
            } else {
                startRecording()
            }
        }

        // 暂停/恢复按钮
        btnPause.setOnClickListener {
            if (audioRecorder.isRecording()) {
                // 检查是否已暂停
                // 这里简化处理，点击暂停，再次点击恢复
                Toast.makeText(this, "暂停/恢复功能", Toast.LENGTH_SHORT).show()
            }
        }

        // 监听录音状态
        audioRecorder.onRecordingStatusChanged = { state ->
            runOnUiThread {
                when (state) {
                    AudioRecorder.RecordingState.RECORDING -> {
                        btnRecord.setImageResource(android.R.drawable.ic_media_pause)
                        tvStatus.text = "正在录音..."
                        startAmplitudeUpdate()
                    }
                    AudioRecorder.RecordingState.PAUSED -> {
                        tvStatus.text = "已暂停"
                        stopAmplitudeUpdate()
                    }
                    AudioRecorder.RecordingState.STOPPED -> {
                        btnRecord.setImageResource(android.R.drawable.ic_media_play)
                        tvStatus.text = "准备录音"
                        tvAmplitude.text = "振幅：0"
                        stopAmplitudeUpdate()
                        Toast.makeText(this, "录音已保存", Toast.LENGTH_SHORT).show()
                    }
                    AudioRecorder.RecordingState.ERROR -> {
                        btnRecord.setImageResource(android.R.drawable.ic_media_play)
                        tvStatus.text = "录音错误"
                        stopAmplitudeUpdate()
                        Toast.makeText(this, "录音失败", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        tvStatus.text = "准备录音"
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
                Toast.makeText(this, "权限已获取", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "需要录音权限才能使用此功能",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }

    private fun startRecording() {
        // 创建保存目录
        val saveDirectory = File(getExternalFilesDir(null), "audio_records")
        if (!saveDirectory.exists()) {
            saveDirectory.mkdirs()
        }

        if (audioRecorder.startRecording(saveDirectory)) {
            Log.d(TAG, "开始录音")
        } else {
            Toast.makeText(this, "录音启动失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        audioRecorder.stopRecording()
    }

    private fun startAmplitudeUpdate() {
        updateAmplitudeRunnable = object : Runnable {
            override fun run() {
                val amplitude = audioRecorder.getMaxAmplitude()
                tvAmplitude.text = "振幅：$amplitude"
                // SeekBar 显示相对振幅 (0-100)
                val relativeAmplitude = (amplitude.toFloat() / 32768f * 100).toInt().coerceIn(0, 100)
                amplitudeSeekBar.progress = relativeAmplitude
                handler.postDelayed(this, 100)
            }
        }
        handler.post(updateAmplitudeRunnable!!)
    }

    private fun stopAmplitudeUpdate() {
        updateAmplitudeRunnable?.let { handler.removeCallbacks(it) }
        updateAmplitudeRunnable = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAmplitudeUpdate()
        if (audioRecorder.isRecording()) {
            audioRecorder.stopRecording()
        }
        audioRecorder.release()
    }
}
