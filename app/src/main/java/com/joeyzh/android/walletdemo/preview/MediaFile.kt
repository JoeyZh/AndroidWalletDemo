package com.joeyzh.android.walletdemo.preview

/**
 * 媒体文件数据类
 */
data class MediaFile(
    val id: Long,
    val name: String,
    val path: String,
    val type: MediaType,
    val createdAt: Long,
    val size: Long = 0
)

enum class MediaType {
    PHOTO,
    VIDEO,
    AUDIO
}
