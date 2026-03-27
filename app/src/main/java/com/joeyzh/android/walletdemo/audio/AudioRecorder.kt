package com.joeyzh.android.walletdemo.audio

import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 录音管理类
 * 使用 MediaRecorder 实现音频录制
 */
class AudioRecorder {

    companion object {
        private const val TAG = "AudioRecorder"
    }

    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private var currentOutputFile: File? = null

    // 录音状态监听
    var onRecordingStatusChanged: ((RecordingState) -> Unit)? = null

    /**
     * 录音状态
     */
    enum class RecordingState {
        IDLE,
        RECORDING,
        PAUSED,
        STOPPED,
        ERROR
    }

    /**
     * 准备录音
     */
    fun prepareRecording(outputDirectory: File): Boolean {
        if (isRecording) {
            Log.w(TAG, "正在录音中...")
            return false
        }

        try {
            // 释放之前的资源
            release()

            // 创建录音文件
            currentOutputFile = createAudioFile(outputDirectory)

            // 创建 MediaRecorder 并配置
            mediaRecorder = MediaRecorder()

            // 配置录音参数
            mediaRecorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(currentOutputFile?.absolutePath)

                prepare()
            }

            Log.d(TAG, "录音准备完成：${currentOutputFile?.absolutePath}")
            return true
        } catch (e: IOException) {
            Log.e(TAG, "准备录音失败", e)
            onRecordingStatusChanged?.invoke(RecordingState.ERROR)
            return false
        } catch (e: Exception) {
            Log.e(TAG, "准备录音失败", e)
            onRecordingStatusChanged?.invoke(RecordingState.ERROR)
            return false
        }
    }

    /**
     * 开始录音
     */
    fun startRecording(outputDirectory: File): Boolean {
        if (isRecording) {
            Log.w(TAG, "正在录音中...")
            return false
        }

        if (!prepareRecording(outputDirectory)) {
            return false
        }

        try {
            mediaRecorder?.start()
            isRecording = true
            onRecordingStatusChanged?.invoke(RecordingState.RECORDING)
            Log.d(TAG, "录音开始")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "开始录音失败", e)
            onRecordingStatusChanged?.invoke(RecordingState.ERROR)
            return false
        }
    }

    /**
     * 停止录音
     */
    fun stopRecording() {
        if (!isRecording) {
            return
        }

        try {
            mediaRecorder?.apply {
                stop()
                reset()
            }
            isRecording = false
            onRecordingStatusChanged?.invoke(RecordingState.STOPPED)
            Log.d(TAG, "录音停止：${currentOutputFile?.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "停止录音失败", e)
        } finally {
            release()
        }
    }

    /**
     * 暂停录音 (API 24+)
     */
    fun pauseRecording() {
        if (!isRecording) {
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.pause()
                onRecordingStatusChanged?.invoke(RecordingState.PAUSED)
                Log.d(TAG, "录音暂停")
            }
        } catch (e: Exception) {
            Log.e(TAG, "暂停录音失败", e)
        }
    }

    /**
     * 恢复录音 (API 24+)
     */
    fun resumeRecording() {
        if (!isRecording) {
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.resume()
                onRecordingStatusChanged?.invoke(RecordingState.RECORDING)
                Log.d(TAG, "录音恢复")
            }
        } catch (e: Exception) {
            Log.e(TAG, "恢复录音失败", e)
        }
    }

    /**
     * 是否正在录音
     */
    fun isRecording(): Boolean = isRecording

    /**
     * 获取当前录音文件
     */
    fun getCurrentOutputFile(): File? = currentOutputFile

    /**
     * 获取最大振幅
     */
    fun getMaxAmplitude(): Int {
        return try {
            mediaRecorder?.maxAmplitude ?: 0
        } catch (e: Exception) {
            0
        }
    }

    /**
     * 释放资源
     */
    fun release() {
        try {
            mediaRecorder?.apply {
                reset()
                release()
            }
            mediaRecorder = null
            Log.d(TAG, "资源已释放")
        } catch (e: Exception) {
            Log.e(TAG, "释放资源失败", e)
        }
    }

    /**
     * 创建音频文件
     */
    private fun createAudioFile(saveDirectory: File): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "AAC_${timeStamp}_"
        return File(saveDirectory, fileName + ".m4a")
    }
}
