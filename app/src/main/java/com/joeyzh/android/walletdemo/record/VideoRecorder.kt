package com.joeyzh.android.walletdemo.record

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor

/**
 * 基于 Camera2 API (通过 CameraX VideoCapture) 的录像管理类
 * 提供视频录制、停止、暂停等功能
 */
class VideoRecorder(private val context: Context) {

    companion object {
        private const val TAG = "VideoRecorder"
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var camera: androidx.camera.core.Camera? = null
    private val executor: Executor by lazy { ContextCompat.getMainExecutor(context) }

    // 是否使用后置摄像头
    private var useBackCamera = true

    // 录制状态
    private var isRecording = false
    private var recording: Recording? = null

    // 录制监听
    var onRecordingStatusChanged: ((RecordingState) -> Unit)? = null

    /**
     * 录制状态
     */
    enum class RecordingState {
        IDLE,
        RECORDING,
        PAUSED,
        STOPPED,
        ERROR
    }

    /**
     * 初始化相机
     */
    fun initCamera(callback: () -> Unit) {
        ProcessCameraProvider.getInstance(context).also { future ->
            future.addListener({
                try {
                    cameraProvider = future.get()
                    callback()
                    Log.d(TAG, "相机初始化成功")
                } catch (e: Exception) {
                    Log.e(TAG, "初始化相机失败", e)
                }
            }, executor)
        }
    }

    /**
     * 绑定预览
     */
    fun bindPreview(previewView: androidx.camera.view.PreviewView) {
        val cameraProvider = cameraProvider ?: return

        preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        try {
            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                context as LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                preview
            )
            Log.d(TAG, "预览绑定成功")
        } catch (e: Exception) {
            Log.e(TAG, "绑定预览失败", e)
        }
    }

    /**
     * 准备录制
     */
    fun prepareRecording() {
        val cameraProvider = cameraProvider ?: return

        // 创建录制配置
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()

        videoCapture = VideoCapture.withOutput(recorder)

        try {
            cameraProvider.unbindAll()

            // 重新绑定预览
            if (preview == null) {
                preview = Preview.Builder().build()
            }

            camera = cameraProvider.bindToLifecycle(
                context as LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                videoCapture
            )
            Log.d(TAG, "录制准备完成")
        } catch (e: Exception) {
            Log.e(TAG, "准备录制失败", e)
            onRecordingStatusChanged?.invoke(RecordingState.ERROR)
        }
    }

    /**
     * 开始录制
     * @param saveDirectory 保存目录
     */
    fun startRecording(saveDirectory: File) {
        if (isRecording) {
            Log.w(TAG, "正在录制中...")
            return
        }

        val videoCapture = videoCapture ?: run {
            Log.e(TAG, "videoCapture 未初始化")
            return
        }

        // 创建视频文件
        val videoFile = createVideoFile(saveDirectory)

        val outputOptions = FileOutputOptions.Builder(videoFile).build()

        recording = videoCapture.output
            .prepareRecording(context, outputOptions)
            .apply {
                // 请求音频权限
                withAudioEnabled()
            }
            .start(ContextCompat.getMainExecutor(context)) { event ->
                when (val type = event) {
                    is VideoRecordEvent.Start -> {
                        Log.d(TAG, "录制开始")
                        isRecording = true
                        onRecordingStatusChanged?.invoke(RecordingState.RECORDING)
                    }
                    is VideoRecordEvent.Status -> {
                        Log.d(TAG, "录制进度")
                    }
                    is VideoRecordEvent.Finalize -> {
                        if (!type.hasError()) {
                            Log.d(TAG, "录制完成：${type.outputResults.outputUri}")
                            isRecording = false
                            onRecordingStatusChanged?.invoke(RecordingState.STOPPED)
                        } else {
                            recording?.close()
                            recording = null
                            Log.e(TAG, "录制失败：${type.error}")
                            isRecording = false
                            onRecordingStatusChanged?.invoke(RecordingState.ERROR)
                        }
                    }
                }
            }
    }

    /**
     * 暂停录制
     */
    fun pauseRecording() {
        recording?.pause()
        onRecordingStatusChanged?.invoke(RecordingState.PAUSED)
        Log.d(TAG, "录制已暂停")
    }

    /**
     * 恢复录制
     */
    fun resumeRecording() {
        recording?.resume()
        onRecordingStatusChanged?.invoke(RecordingState.RECORDING)
        Log.d(TAG, "录制已恢复")
    }

    /**
     * 停止录制
     */
    fun stopRecording() {
        if (!isRecording) {
            return
        }
        recording?.stop()
        recording = null
        Log.d(TAG, "录制已停止")
    }

    /**
     * 切换摄像头
     */
    fun toggleCamera(): Boolean {
        useBackCamera = !useBackCamera
        return useBackCamera
    }

    /**
     * 判断是否后置摄像头
     */
    fun isBackCamera(): Boolean = useBackCamera

    /**
     * 判断是否正在录制
     */
    fun isRecording(): Boolean = isRecording

    /**
     * 创建视频文件
     */
    private fun createVideoFile(saveDirectory: File): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "MP4_${timeStamp}_"
        return File(saveDirectory, fileName + ".mp4")
    }

    /**
     * 释放资源
     */
    fun release() {
        if (isRecording) {
            stopRecording()
        }
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.e(TAG, "释放资源失败", e)
        }
    }
}
