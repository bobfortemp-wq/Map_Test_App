package com.example.maptestapp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.maptestapp.databinding.ActivityOpenStreetBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.config.IConfigurationProvider
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

class OpenStreetActivity : AppCompatActivity(), MapListener {
    private lateinit var binding: ActivityOpenStreetBinding
    private lateinit var controller: IMapController
    private lateinit var firstMarker: Marker
    private lateinit var fusedLocation: FusedLocationProviderClient
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) enableMyLocation()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOpenStreetBinding.inflate(layoutInflater)
        val provider: IConfigurationProvider = Configuration.getInstance()
        provider.userAgentValue = BuildConfig.APPLICATION_ID
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val geoPoint = GeoPoint(28.66814, 77.14203)
        firstMarker = Marker(binding.osMap)
        firstMarker.icon = ContextCompat.getDrawable(applicationContext, R.drawable.ic_location)
        firstMarker.position = geoPoint
        binding.osMap.overlays.add(firstMarker)
        binding.osMap.invalidate()
        controller = binding.osMap.controller
        binding.osMap.setTileSource(TileSourceFactory.DEFAULT_TILE_SOURCE)
        binding.osMap.setMultiTouchControls(true)
        binding.osMap.getLocalVisibleRect(Rect())
        controller.setZoom(18.0)
        controller.setCenter(geoPoint)

    }

    override fun onResume() {
        super.onResume()
        binding.osMap.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.osMap.onPause()
    }

    override fun onScroll(event: ScrollEvent?): Boolean {
        TODO("Not yet implemented")
    }

    override fun onZoom(event: ZoomEvent?): Boolean {
        TODO("Not yet implemented")
    }

    private fun enableMyLocation() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ActivityCompat.checkSelfPermission(this, fine) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, coarse) != PackageManager.PERMISSION_GRANTED
        ) return

//        googleMap.isMyLocationEnabled = true

        // Move camera to user's current location
        val fused = LocationServices.getFusedLocationProviderClient(this)
        fused.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val current = LatLng(location.latitude, location.longitude)
//                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 16f))
            }
        }
    }
}