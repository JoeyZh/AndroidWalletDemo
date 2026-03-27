package com.joeyzh.android.walletdemo.preview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.joeyzh.android.walletdemo.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 媒体文件列表 Adapter
 */
class MediaFileAdapter(
    private val onItemClick: (MediaFile) -> Unit,
    private val onDeleteClick: (MediaFile) -> Unit
) : ListAdapter<MediaFile, MediaFileAdapter.MediaFileViewHolder>(MediaFileDiffCallback()) {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaFileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_media_file, parent, false)
        return MediaFileViewHolder(view)
    }

    override fun onBindViewHolder(holder: MediaFileViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MediaFileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivThumbnail: ImageView = itemView.findViewById(R.id.ivThumbnail)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvInfo: TextView = itemView.findViewById(R.id.tvInfo)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        private val root: View = itemView

        fun bind(mediaFile: MediaFile) {
            tvName.text = mediaFile.name
            tvInfo.text = "${dateFormat.format(Date(mediaFile.createdAt))} | ${formatFileSize(mediaFile.size)}"

            // 设置类型图标
            val iconRes = when (mediaFile.type) {
                MediaType.PHOTO -> R.drawable.ic_photo
                MediaType.VIDEO -> R.drawable.ic_video
                MediaType.AUDIO -> R.drawable.ic_audio
            }
            ivThumbnail.setImageResource(iconRes)

            // 点击事件
            root.setOnClickListener {
                onItemClick(mediaFile)
            }

            btnDelete.setOnClickListener {
                onDeleteClick(mediaFile)
            }
        }

        private fun formatFileSize(size: Long): String {
            return when {
                size < 1024 -> "${size}B"
                size < 1024 * 1024 -> "${size / 1024}KB"
                else -> String.format("%.2fMB", size / (1024.0 * 1024.0))
            }
        }
    }

    class MediaFileDiffCallback : DiffUtil.ItemCallback<MediaFile>() {
        override fun areItemsTheSame(oldItem: MediaFile, newItem: MediaFile): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: MediaFile, newItem: MediaFile): Boolean {
            return oldItem == newItem
        }
    }
}
