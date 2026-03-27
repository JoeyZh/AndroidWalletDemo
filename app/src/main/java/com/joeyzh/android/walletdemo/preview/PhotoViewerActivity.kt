package com.joeyzh.android.walletdemo.preview

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.joeyzh.android.walletdemo.R
import java.io.File

/**
 * 照片查看器 Activity
 */
class PhotoViewerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_viewer)

        val filePath = intent.getStringExtra("file_path") ?: ""
        val fileName = intent.getStringExtra("file_name") ?: ""

        val ivPhoto: ImageView = findViewById(R.id.ivPhoto)
        val tvFileName: TextView = findViewById(R.id.tvFileName)

        tvFileName.text = fileName

        // 加载照片
        val file = File(filePath)
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(filePath)
            ivPhoto.setImageBitmap(bitmap)
        }
    }
}
