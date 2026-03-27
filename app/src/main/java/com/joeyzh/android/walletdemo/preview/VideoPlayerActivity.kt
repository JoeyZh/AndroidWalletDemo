package com.joeyzh.android.walletdemo.preview

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.joeyzh.android.walletdemo.R
import java.io.File

/**
 * 视频播放器 Activity
 */
class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var videoView: VideoView
    private lateinit var tvFileName: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_player)

        val filePath = intent.getStringExtra("file_path") ?: ""
        val fileName = intent.getStringExtra("file_name") ?: ""

        videoView = findViewById(R.id.videoView)
        tvFileName = findViewById(R.id.tvFileName)

        tvFileName.text = fileName

        // 设置视频路径
        val uri = Uri.fromFile(File(filePath))
        videoView.setVideoURI(uri)

        // 添加媒体控制器
        val mediaController = MediaController(this)
        mediaController.setAnchorView(videoView)
        videoView.setMediaController(mediaController)

        // 准备完成后播放
        videoView.setOnPreparedListener { mp ->
            mp.isLooping = false
            videoView.start()
        }

        videoView.setOnErrorListener { mp, what, extra ->
            // 错误处理
            true
        }
    }

    override fun onPause() {
        super.onPause()
        // 可选：暂停视频
        // videoView.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        videoView.stopPlayback()
    }
}
