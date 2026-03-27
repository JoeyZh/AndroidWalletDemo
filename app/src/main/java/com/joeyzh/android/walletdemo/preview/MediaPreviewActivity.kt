package com.joeyzh.android.walletdemo.preview

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.joeyzh.android.walletdemo.R
import java.io.File

/**
 * 媒体文件预览列表 Activity
 * 显示照片、视频、录音文件列表，支持查看/播放
 */
class MediaPreviewActivity : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout
    private lateinit var viewPager: ViewPager2
    private lateinit var mediaFileManager: MediaFileManager

    private val mediaTypes = listOf(MediaType.PHOTO, MediaType.VIDEO, MediaType.AUDIO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_media_preview)

        mediaFileManager = MediaFileManager(this)

        initViews()
    }

    private fun initViews() {
        tabLayout = findViewById(R.id.tabLayout)
        viewPager = findViewById(R.id.viewPager)

        // 设置 ViewPager
        val adapter = MediaPagerAdapter(this, mediaTypes) { type ->
            mediaFileManager.getFilesByType(type)
        }
        viewPager.adapter = adapter

        // Tab 和 ViewPager 关联
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (mediaTypes[position]) {
                MediaType.PHOTO -> "照片"
                MediaType.VIDEO -> "视频"
                MediaType.AUDIO -> "录音"
            }
        }.attach()

        // 设置默认选中第一个
        viewPager.currentItem = 0
    }

    /**
     * 打开文件查看器
     */
    fun openFileViewer(mediaFile: MediaFile) {
        when (mediaFile.type) {
            MediaType.PHOTO -> {
                viewPhoto(mediaFile)
            }
            MediaType.VIDEO -> {
                playVideo(mediaFile)
            }
            MediaType.AUDIO -> {
                playAudio(mediaFile)
            }
        }
    }

    /**
     * 查看照片
     */
    private fun viewPhoto(mediaFile: MediaFile) {
        val intent = Intent(this, PhotoViewerActivity::class.java)
        intent.putExtra("file_path", mediaFile.path)
        intent.putExtra("file_name", mediaFile.name)
        startActivity(intent)
    }

    /**
     * 播放视频
     */
    private fun playVideo(mediaFile: MediaFile) {
        val intent = Intent(this, VideoPlayerActivity::class.java)
        intent.putExtra("file_path", mediaFile.path)
        intent.putExtra("file_name", mediaFile.name)
        startActivity(intent)
    }

    /**
     * 播放音频
     */
    private fun playAudio(mediaFile: MediaFile) {
        val intent = Intent(this, AudioPlayerActivity::class.java)
        intent.putExtra("file_path", mediaFile.path)
        intent.putExtra("file_name", mediaFile.name)
        startActivity(intent)
    }

    /**
     * 确认删除对话框
     */
    fun showDeleteConfirmDialog(mediaFile: MediaFile, onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除文件 \"${mediaFile.name}\" 吗？")
            .setPositiveButton("删除") { _, _ ->
                onConfirm()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 显示删除成功提示
     */
    fun showDeleteSuccess() {
        Toast.makeText(this, "文件已删除", Toast.LENGTH_SHORT).show()
    }

    /**
     * 刷新列表
     */
    fun refreshList() {
        val adapter = viewPager.adapter as? MediaPagerAdapter
        adapter?.refresh()
    }
}
