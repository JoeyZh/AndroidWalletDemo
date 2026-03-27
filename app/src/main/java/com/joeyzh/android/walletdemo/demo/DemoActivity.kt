package com.joeyzh.android.walletdemo.demo

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.joeyzh.android.walletdemo.R
import com.joeyzh.android.walletdemo.audio.AudioRecordActivity
import com.joeyzh.android.walletdemo.camera.CameraActivity
import com.joeyzh.android.walletdemo.gb28181.GB28181Activity
import com.joeyzh.android.walletdemo.jni.JniDemoActivity
import com.joeyzh.android.walletdemo.preview.MediaPreviewActivity
import com.joeyzh.android.walletdemo.record.RecordActivity

/**
 * Demo 入口 Activity
 * 提供各个 Demo 的导航入口
 */
class DemoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_demo)

        // 媒体预览
        findViewById<Button>(R.id.btnMediaPreview).setOnClickListener {
            val intent = Intent(this, MediaPreviewActivity::class.java)
            startActivity(intent)
        }

        // 拍照 Demo
        findViewById<Button>(R.id.btnCameraDemo).setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java)
            startActivity(intent)
        }

        // 录像 Demo
        findViewById<Button>(R.id.btnRecordDemo).setOnClickListener {
            val intent = Intent(this, RecordActivity::class.java)
            startActivity(intent)
        }

        // 录音 Demo
        findViewById<Button>(R.id.btnAudioRecordDemo).setOnClickListener {
            val intent = Intent(this, AudioRecordActivity::class.java)
            startActivity(intent)
        }

        // GB28181 Demo
        findViewById<Button>(R.id.btnGB28181Demo).setOnClickListener {
            val intent = Intent(this, GB28181Activity::class.java)
            startActivity(intent)
        }

        // JNI Demo
        findViewById<Button>(R.id.btnJNIDemo).setOnClickListener {
            val intent = Intent(this, JniDemoActivity::class.java)
            startActivity(intent)
        }
    }
}
