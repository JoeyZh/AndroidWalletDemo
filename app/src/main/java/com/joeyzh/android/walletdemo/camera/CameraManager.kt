package com.joeyzh.android.walletdemo.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor

/**
 * 基于 Camera2 API (通过 CameraX) 的相机管理类
 * 提供相机预览、拍照等功能
 */
class CameraManager(private val context: Context) {

    companion object {
        private const val TAG = "CameraManager"
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalyzer: ImageAnalysis? = null
    private var camera: Camera? = null
    private val executor by lazy { ContextCompat.getMainExecutor(context) }

    // 是否使用后置摄像头
    private var useBackCamera = true

    // 闪光灯模式
    private var flashMode = ImageCapture.FLASH_MODE_AUTO

    // 相机状态监听
    var onCameraStateChanged: ((CameraState) -> Unit)? = null

    /**
     * 相机状态
     */
    enum class CameraState {
        INITIALIZING,
        READY,
        CAPTURING,
        ERROR,
        RELEASED
    }

    /**
     * 拍照回调
     */
    interface PhotoCallback {
        fun onSuccess(photoFile: File, bitmap: Bitmap?)
        fun onError(exception: Exception)
    }

    /**
     * 初始化相机并提供 CameraProvider
     */
    fun initCameraProvider(callback: (ProcessCameraProvider) -> Unit) {
        onCameraStateChanged?.invoke(CameraState.INITIALIZING)
        ProcessCameraProvider.getInstance(context).also { future ->
            future.addListener({
                try {
                    cameraProvider = future.get()
                    callback(cameraProvider!!)
                    onCameraStateChanged?.invoke(CameraState.READY)
                } catch (e: Exception) {
                    Log.e(TAG, "初始化相机失败", e)
                    onCameraStateChanged?.invoke(CameraState.ERROR)
                }
            }, executor)
        }
    }

    /**
     * 绑定相机预览
     * @param previewView 预览视图
     * @param onPreviewStreamReady 预览流准备好回调
     */
    fun bindPreview(previewView: PreviewView, onPreviewStreamReady: (() -> Unit)? = null) {
        val cameraProvider = cameraProvider ?: return

        preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        try {
            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                context as androidx.lifecycle.LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                preview
            )
            onPreviewStreamReady?.invoke()
            Log.d(TAG, "相机预览绑定成功")
        } catch (e: Exception) {
            Log.e(TAG, "绑定相机预览失败", e)
            onCameraStateChanged?.invoke(CameraState.ERROR)
        }
    }

    /**
     * 绑定预览和图片捕获（拍照前调用）
     */
    fun bindPreviewWithCapture(previewView: PreviewView) {
        val cameraProvider = cameraProvider ?: return

        preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(flashMode)
            .build()

        try {
            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                context as androidx.lifecycle.LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageCapture
            )
            Log.d(TAG, "相机预览和拍照绑定成功")
        } catch (e: Exception) {
            Log.e(TAG, "绑定相机失败", e)
            onCameraStateChanged?.invoke(CameraState.ERROR)
        }
    }

    /**
     * 设置图片分析器（用于扫码检测等）
     * @param callback 图片分析回调
     */
    fun setImageAnalyzer(callback: (ImageProxy) -> Unit) {
        val cameraProvider = cameraProvider ?: return

        imageAnalyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(executor) { image ->
                    try {
                        callback(image)
                    } finally {
                        image.close()
                    }
                }
            }

        try {
            cameraProvider.unbindAll()
            val uses = mutableListOf<UseCase>(preview!!)
            if (imageCapture != null) uses.add(imageCapture!!)
            uses.add(imageAnalyzer!!)

            camera = cameraProvider.bindToLifecycle(
                context as androidx.lifecycle.LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                *uses.toTypedArray()
            )
            Log.d(TAG, "图片分析器绑定成功")
        } catch (e: Exception) {
            Log.e(TAG, "绑定图片分析器失败", e)
        }
    }

    /**
     * 移除图片分析器
     */
    fun removeImageAnalyzer() {
        val cameraProvider = cameraProvider ?: return
        imageAnalyzer = null

        try {
            cameraProvider.unbindAll()
            val uses = mutableListOf<UseCase>(preview!!)
            if (imageCapture != null) uses.add(imageCapture!!)

            camera = cameraProvider.bindToLifecycle(
                context as androidx.lifecycle.LifecycleOwner,
                if (useBackCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA,
                *uses.toTypedArray()
            )
        } catch (e: Exception) {
            Log.e(TAG, "移除图片分析器失败", e)
        }
    }

    /**
     * 拍照（带 Bitmap 返回）
     * @param saveDirectory 保存目录
     * @param photoCallback 拍照回调
     */
    fun takePhoto(
        saveDirectory: File,
        photoCallback: PhotoCallback
    ) {
        // 创建图片文件
        val photoFile = createImageFile(saveDirectory)
        onCameraStateChanged?.invoke(CameraState.CAPTURING)

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture?.takePicture(
            outputOptions,
            executor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "拍照成功：${output.savedUri ?: photoFile.absolutePath}")
                    // 解码 Bitmap 并校正旋转
                    val bitmap = decodeAndRotateBitmap(photoFile, output.savedUri)
                    photoCallback.onSuccess(photoFile, bitmap)
                    onCameraStateChanged?.invoke(CameraState.READY)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "拍照失败", exception)
                    photoCallback.onError(exception)
                    onCameraStateChanged?.invoke(CameraState.ERROR)
                }
            }
        )
    }

    /**
     * 拍照（简单回调版本）
     */
    fun takePhoto(
        saveDirectory: File,
        onCaptureSuccess: (File) -> Unit,
        onCaptureError: (Exception) -> Unit
    ) {
        takePhoto(saveDirectory, object : PhotoCallback {
            override fun onSuccess(photoFile: File, bitmap: Bitmap?) {
                onCaptureSuccess(photoFile)
            }
            override fun onError(exception: Exception) {
                onCaptureError(exception)
            }
        })
    }

    /**
     * 解码并旋转 Bitmap（校正方向）
     */
    private fun decodeAndRotateBitmap(photoFile: File, savedUri: Uri?): Bitmap? {
        return try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && savedUri != null) {
                val source = ImageDecoder.createSource(context.contentResolver, savedUri)
                ImageDecoder.decodeBitmap(source)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, savedUri ?: Uri.fromFile(photoFile))
            }

            // 获取相机信息来校正旋转
            val cameraInfo = camera?.cameraInfo
            val rotation = cameraInfo?.sensorRotationDegrees ?: 0

            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
        } catch (e: Exception) {
            Log.e(TAG, "解码 Bitmap 失败", e)
            null
        }
    }

    /**
     * 压缩图片
     * @param source 源文件
     * @param target 目标文件
     * @param quality 压缩质量 (0-100)
     */
    fun compressImage(source: File, target: File, quality: Int = 80) {
        try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source_uri = ImageDecoder.createSource(context.contentResolver, Uri.fromFile(source))
                ImageDecoder.decodeBitmap(source_uri)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, Uri.fromFile(source))
            }

            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            Log.d(TAG, "图片压缩完成：${target.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "图片压缩失败", e)
        }
    }

    /**
     * 设置闪光灯模式
     * @param mode 闪光灯模式：FLASH_MODE_AUTO, FLASH_MODE_ON, FLASH_MODE_OFF
     */
    fun setFlashMode(mode: Int) {
        flashMode = mode
        imageCapture?.flashMode = mode
        Log.d(TAG, "闪光灯模式：$mode")
    }

    /**
     * 获取当前闪光灯模式
     */
    fun getFlashMode(): Int = flashMode

    /**
     * 切换闪光灯模式
     */
    fun toggleFlashMode(): Int {
        flashMode = when (flashMode) {
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
            else -> ImageCapture.FLASH_MODE_AUTO
        }
        setFlashMode(flashMode)
        return flashMode
    }

    /**
     * 手动对焦
     * @param x 点击 X 坐标 (0-1)
     * @param y 点击 Y 坐标 (0-1)
     */
    fun manualFocus(x: Float, y: Float) {
        val camera = camera ?: return

        // 创建测量点进行对焦 (CameraX 1.3+ API)
        val pointFactory = SurfaceOrientedMeteringPointFactory(1f, 1f)
        val focusMetering = pointFactory.createPoint(x, y)

        camera.cameraControl.startFocusAndMetering(
            FocusMeteringAction.Builder(
                focusMetering,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
            ).build()
        )
        Log.d(TAG, "手动对焦：x=$x, y=$y")
    }

    /**
     * 设置缩放
     */
    fun setZoom(zoomRatio: Float) {
        val maxZoom = camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 5.0f
        camera?.cameraControl?.setZoomRatio(zoomRatio.coerceIn(0.5f, maxZoom))
    }

    /**
     * 切换摄像头（前置/后置）
     */
    fun toggleCamera(): Boolean {
        useBackCamera = !useBackCamera
        return useBackCamera
    }

    /**
     * 获取最大缩放值
     */
    fun getMaxZoom(): Float {
        return camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 5.0f
    }

    /**
     * 获取最小缩放值
     */
    fun getMinZoom(): Float {
        return camera?.cameraInfo?.zoomState?.value?.minZoomRatio ?: 1.0f
    }

    /**
     * 创建图片文件
     */
    private fun createImageFile(saveDirectory: File): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "JPEG_${timeStamp}_"
        return File(saveDirectory, fileName + ".jpg")
    }

    /**
     * 释放资源
     */
    fun release() {
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.e(TAG, "释放相机失败", e)
        }
    }
}
