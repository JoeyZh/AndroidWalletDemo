package com.joeyzh.android.walletdemo.preview

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.joeyzh.android.walletdemo.R
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 音频播放器 Activity
 */
class AudioPlayerActivity : AppCompatActivity() {

    private lateinit var mediaPlayer: MediaPlayer
    private lateinit var tvFileName: TextView
    private lateinit var btnPlayPause: ImageButton
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_player)

        val filePath = intent.getStringExtra("file_path") ?: ""
        val fileName = intent.getStringExtra("file_name") ?: ""

        tvFileName = findViewById(R.id.tvFileName)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalTime = findViewById(R.id.tvTotalTime)

        tvFileName.text = fileName

        // 初始化 MediaPlayer
        mediaPlayer = MediaPlayer().apply {
            setDataSource(filePath)
            prepare()
        }

        // 设置 SeekBar 最大值
        seekBar.max = mediaPlayer.duration

        // 设置总时长
        tvTotalTime.text = formatTime(mediaPlayer.duration.toLong())

        // 播放/暂停按钮
        btnPlayPause.setOnClickListener {
            if (isPlaying) {
                pauseAudio()
            } else {
                playAudio()
            }
        }

        // SeekBar 进度变化
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    mediaPlayer.seekTo(progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 播放完成监听
        mediaPlayer.setOnCompletionListener {
            isPlaying = false
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play)
            seekBar.progress = 0
            tvCurrentTime.text = formatTime(0)
        }

        // 开始更新进度
        startProgressUpdate()
    }

    private fun playAudio() {
        mediaPlayer.start()
        isPlaying = true
        btnPlayPause.setImageResource(android.R.drawable.ic_media_pause)
        startProgressUpdate()
    }

    private fun pauseAudio() {
        mediaPlayer.pause()
        isPlaying = false
        btnPlayPause.setImageResource(android.R.drawable.ic_media_play)
    }

    private fun startProgressUpdate() {
        handler.postDelayed(object : Runnable {
            override fun run() {
                if (isPlaying) {
                    seekBar.progress = mediaPlayer.currentPosition
                    tvCurrentTime.text = formatTime(mediaPlayer.currentPosition.toLong())
                    handler.postDelayed(this, 1000)
                }
            }
        }, 1000)
    }

    private fun formatTime(milliseconds: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds) - minutes * 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        mediaPlayer.release()
    }
}
