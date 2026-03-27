package com.joeyzh.android.walletdemo.preview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.joeyzh.android.walletdemo.R

/**
 * 媒体文件列表 Fragment
 */
class MediaListFragment : Fragment() {

    companion object {
        private const val ARG_MEDIA_TYPE = "media_type"

        fun newInstance(mediaType: MediaType, files: List<MediaFile>): MediaListFragment {
            val fragment = MediaListFragment()
            val args = Bundle()
            args.putSerializable(ARG_MEDIA_TYPE, mediaType)
            // 文件列表通过 Activity 获取
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private var mediaType: MediaType? = null
    private var adapter: MediaFileAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_media_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mediaType = arguments?.getSerializable(ARG_MEDIA_TYPE) as? MediaType

        recyclerView = view.findViewById(R.id.recyclerView)
        emptyView = view.findViewById(R.id.emptyView)

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val activity = activity as? MediaPreviewActivity ?: return
        val mediaType = mediaType ?: return

        adapter = MediaFileAdapter(
            onItemClick = { mediaFile ->
                activity.openFileViewer(mediaFile)
            },
            onDeleteClick = { mediaFile ->
                activity.showDeleteConfirmDialog(mediaFile) {
                    // 删除文件
                    val fileManager = MediaFileManager(requireContext())
                    if (fileManager.deleteFile(mediaFile)) {
                        activity.showDeleteSuccess()
                        activity.refreshList()
                    }
                }
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // 加载数据
        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val activity = activity as? MediaPreviewActivity ?: return
        val mediaType = mediaType ?: return
        val fileManager = MediaFileManager(requireContext())

        val files = fileManager.getFilesByType(mediaType)
        adapter?.submitList(files)

        // 显示/隐藏空视图
        if (files.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
        }
    }
}
