package com.joeyzh.android.walletdemo.preview

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * 媒体文件 ViewPager Adapter
 */
class MediaPagerAdapter(
    fragmentActivity: FragmentActivity,
    private val mediaTypes: List<MediaType>,
    private val getDataForType: (MediaType) -> List<MediaFile>
) : FragmentStateAdapter(fragmentActivity) {

    override fun getItemCount(): Int = mediaTypes.size

    override fun createFragment(position: Int): Fragment {
        val mediaType = mediaTypes[position]
        val files = getDataForType(mediaType)
        return MediaListFragment.newInstance(mediaType, files)
    }

    fun refresh() {
        notifyItemChanged(0)
        notifyItemChanged(1)
        notifyItemChanged(2)
    }
}
