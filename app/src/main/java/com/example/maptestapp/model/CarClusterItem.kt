package com.example.maptestapp.model

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem
import java.util.UUID

data class CarClusterItem(
    private val position: LatLng, private val title: String, private val snippet: String
) : ClusterItem {
    override fun getPosition(): LatLng = position
    override fun getTitle(): String = title
    override fun getSnippet(): String = snippet

    override fun getZIndex(): Float? {
        return null
    }

}