package com.joeyzh.android.walletdemo.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import android.widget.SeekBar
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
 * 相机预览 Activity
 * 使用 Camera2 API (通过 CameraX) 实现相机预览和拍照功能
 */
class CameraActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "CameraActivity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }

    private lateinit var cameraManager: CameraManager
    private lateinit var previewView: PreviewView
    private lateinit var btnToggleCamera: ImageButton
    private lateinit var btnTakePhoto: ImageButton
    private lateinit var btnFlash: ImageButton
    private lateinit var zoomSeekBar: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        cameraManager = CameraManager(this)

        initViews()

        // 检查权限
        if (allPermissionsGranted()) {
            startCamera()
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

        // 拍照按钮
        btnTakePhoto = findViewById(R.id.btnTakePhoto)
        btnTakePhoto.setOnClickListener {
            takePhoto()
        }

        // 切换摄像头按钮
        btnToggleCamera = findViewById(R.id.btnToggleCamera)
        btnToggleCamera.setOnClickListener {
            toggleCamera()
        }

        // 闪光灯按钮
        btnFlash = findViewById(R.id.btnFlash)
        btnFlash.setOnClickListener {
            toggleFlash()
        }

        // 缩放 SeekBar
        zoomSeekBar = findViewById(R.id.zoomSeekBar)
        zoomSeekBar.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val zoomRatio = calculateZoomRatio(progress)
                    cameraManager.setZoom(zoomRatio)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 点击预览区域手动对焦
        previewView.setOnClickListener {
            // 获取点击位置 - 使用 tag 来传递坐标
            previewView.getTag(android.R.id.primary)
        }

        // 使用触摸监听器进行对焦
        previewView.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                // 将像素坐标转换为归一化坐标 (0-1)
                val x = event.x / previewView.width
                val y = event.y / previewView.height
                cameraManager.manualFocus(x, y)
            }
            true
        }
    }

    /**
     * 计算缩放比例
     */
    private fun calculateZoomRatio(progress: Int): Float {
        val minZoom = cameraManager.getMinZoom()
        val maxZoom = cameraManager.getMaxZoom()
        return minZoom + (maxZoom - minZoom) * progress / 100f
    }

    /**
     * 切换闪光灯
     */
    private fun toggleFlash() {
        val mode = cameraManager.toggleFlashMode()
        updateFlashIcon(mode)
    }

    /**
     * 更新闪光灯图标
     */
    private fun updateFlashIcon(mode: Int) {
        val iconRes = when (mode) {
            androidx.camera.core.ImageCapture.FLASH_MODE_ON -> R.drawable.ic_flash_on
            androidx.camera.core.ImageCapture.FLASH_MODE_OFF -> R.drawable.ic_flash_off
            else -> R.drawable.ic_flash_auto // AUTO
        }
        btnFlash.setImageResource(iconRes)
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
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "需要相机权限才能使用此功能",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }

    private fun startCamera() {
        cameraManager.initCameraProvider { _ ->
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    cameraManager.bindPreviewWithCapture(previewView)
                    updateFlashIcon(cameraManager.getFlashMode())
                }
            }
        }

        // 监听相机状态
        cameraManager.onCameraStateChanged = { state ->
            runOnUiThread {
                when (state) {
                    CameraManager.CameraState.CAPTURING -> {
                        btnTakePhoto.isEnabled = false
                        btnTakePhoto.alpha = 0.5f
                    }
                    else -> {
                        btnTakePhoto.isEnabled = true
                        btnTakePhoto.alpha = 1.0f
                    }
                }
            }
        }
    }

    private fun takePhoto() {
        // 创建保存目录
        val saveDirectory = File(getExternalFilesDir(null), "camera_photos")
        if (!saveDirectory.exists()) {
            saveDirectory.mkdirs()
        }

        cameraManager.takePhoto(
            saveDirectory = saveDirectory,
            onCaptureSuccess = { photoFile ->
                Log.d(TAG, "照片已保存：${photoFile.absolutePath}")
                Toast.makeText(this, "照片已保存", Toast.LENGTH_SHORT).show()
            },
            onCaptureError = { exception ->
                Log.e(TAG, "拍照失败", exception)
                Toast.makeText(this, "拍照失败：${exception.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun toggleCamera() {
        cameraManager.toggleCamera()
        cameraManager.release()
        startCamera()
    }


    override fun onDestroy() {
        super.onDestroy()
        cameraManager.release()
    }
}
