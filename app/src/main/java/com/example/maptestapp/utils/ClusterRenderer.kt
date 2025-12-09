package com.example.maptestapp.utils

import android.content.Context
import com.example.maptestapp.model.CarClusterItem
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.clustering.view.DefaultClusterRenderer

class ClusterRenderer(
    context: Context,
    map: GoogleMap,
    clusterManager: ClusterManager<CarClusterItem>
) : DefaultClusterRenderer<CarClusterItem>(context, map, clusterManager) {

    override fun onBeforeClusterItemRendered(item: CarClusterItem, markerOptions: MarkerOptions) {
        markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
    }
}