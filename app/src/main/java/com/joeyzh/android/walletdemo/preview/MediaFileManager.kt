package com.joeyzh.android.walletdemo.preview

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * 媒体文件管理器
 * 扫描和管理拍照、录像、录音文件
 */
class MediaFileManager(private val context: Context) {

    companion object {
        private const val TAG = "MediaFileManager"
    }

    /**
     * 获取所有媒体文件
     */
    fun getAllMediaFiles(): List<MediaFile> {
        val allFiles = mutableListOf<MediaFile>()
        allFiles.addAll(getPhotos())
        allFiles.addAll(getVideos())
        allFiles.addAll(getAudios())
        // 按创建时间倒序排序
        return allFiles.sortedByDescending { it.createdAt }
    }

    /**
     * 获取照片列表
     */
    fun getPhotos(): List<MediaFile> {
        val photosDir = File(context.getExternalFilesDir(null), "camera_photos")
        if (!photosDir.exists()) return emptyList()

        return photosDir.listFiles { file ->
            file.extension.lowercase() in listOf("jpg", "jpeg", "png")
        }?.map { file ->
            MediaFile(
                id = file.lastModified(),
                name = file.name,
                path = file.absolutePath,
                type = MediaType.PHOTO,
                createdAt = file.lastModified(),
                size = file.length()
            )
        }?.toList() ?: emptyList()
    }

    /**
     * 获取视频列表
     */
    fun getVideos(): List<MediaFile> {
        val videosDir = File(context.getExternalFilesDir(null), "video_records")
        if (!videosDir.exists()) return emptyList()

        return videosDir.listFiles { file ->
            file.extension.lowercase() in listOf("mp4", "3gp")
        }?.map { file ->
            MediaFile(
                id = file.lastModified(),
                name = file.name,
                path = file.absolutePath,
                type = MediaType.VIDEO,
                createdAt = file.lastModified(),
                size = file.length()
            )
        }?.toList() ?: emptyList()
    }

    /**
     * 获取音频列表
     */
    fun getAudios(): List<MediaFile> {
        val audiosDir = File(context.getExternalFilesDir(null), "audio_records")
        if (!audiosDir.exists()) return emptyList()

        return audiosDir.listFiles { file ->
            file.extension.lowercase() in listOf("m4a", "aac", "mp3", "wav")
        }?.map { file ->
            MediaFile(
                id = file.lastModified(),
                name = file.name,
                path = file.absolutePath,
                type = MediaType.AUDIO,
                createdAt = file.lastModified(),
                size = file.length()
            )
        }?.toList() ?: emptyList()
    }

    /**
     * 根据类型获取文件列表
     */
    fun getFilesByType(type: MediaType): List<MediaFile> {
        return when (type) {
            MediaType.PHOTO -> getPhotos()
            MediaType.VIDEO -> getVideos()
            MediaType.AUDIO -> getAudios()
        }
    }

    /**
     * 删除文件
     */
    fun deleteFile(mediaFile: MediaFile): Boolean {
        return try {
            val file = File(mediaFile.path)
            if (file.exists()) {
                file.delete()
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 获取文件 URI
     */
    fun getFileUri(mediaFile: MediaFile): Uri {
        return Uri.fromFile(File(mediaFile.path))
    }

    /**
     * 格式化文件大小
     */
    fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "${size}B"
            size < 1024 * 1024 -> "${size / 1024}KB"
            else -> String.format("%.2fMB", size / (1024.0 * 1024.0))
        }
    }
}
