package com.example.maptestapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PersistableBundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.maptestapp.databinding.ActivityMainBinding
import com.example.maptestapp.model.CarClusterItem
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.maps.android.clustering.ClusterManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMainBinding
    private lateinit var googleMap: GoogleMap
    private lateinit var fusedLocation: FusedLocationProviderClient
    private lateinit var locationRequest: LocationRequest
    private lateinit var locationCallback: LocationCallback
    private var shouldFollow = true
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) enableMyLocation()
        }
    private val httpClient = OkHttpClient()
    private var routeDrawn = false
    private lateinit var clusterManager: ClusterManager<CarClusterItem>
    val coordinate1 = LatLng(28.657024, 77.149415)
    val coordinate2 = LatLng(28.659224, 77.145572)
    val coordinate3 = LatLng(28.661426, 77.150696)
    var coordinate4 = LatLng(28.659707, 77.151536)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fusedLocation = LocationServices.getFusedLocationProviderClient(this)

        binding.mapFrag.onCreate(savedInstanceState)

        if (BuildConfig.MAPS_API_KEY.isEmpty()) {
            Toast.makeText(this, "Add Maps Api Key", Toast.LENGTH_SHORT).show()
        }

        binding.mapFrag.getMapAsync(this)

//        setupLocationRequest()
//        setupLocationCallback()
    }

    private fun setupLocationRequest() {
        locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,   // GPS + Network
            1500                                // Update interval (ms)
        )
            .setMinUpdateIntervalMillis(800)
            .setWaitForAccurateLocation(true)
            .build()
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return

                val pos = LatLng(location.latitude, location.longitude)

                if (shouldFollow) {
                    googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(pos, 17f)
                    )
                }

                if (!routeDrawn) {
                    routeDrawn = true
                    lifecycleScope.launch(Dispatchers.IO) {
//                        drawRoute(pos, coordinate3)
                    }
                }
            }
        }
    }

    private fun requestLocationPermission() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        val granted =
            ActivityCompat.checkSelfPermission(this, fine) == PackageManager.PERMISSION_GRANTED ||
                    ActivityCompat.checkSelfPermission(
                        this,
                        coarse
                    ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            locationPermissionRequest.launch(arrayOf(fine, coarse))
        } else {
            enableMyLocation()
//            startLocationUpdates()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        requestLocationPermission()
        setupClusterer()

        googleMap.setOnMapClickListener {
            MarkerOptions().position(it)
                .title("Destination")
                .flat(true)
                .icon(BitmapDescriptorFactory.fromResource(R.drawable.car_mark))
        }

        lifecycleScope.launch(Dispatchers.Main) {
            drawRoute(coordinate1, coordinate2)
            drawRoute(coordinate4, coordinate3)
            googleMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(coordinate1, 15f)
            )
//            drawRoute(coordinate1,coordinate3)
        }

    }

    override fun onStart() {
        super.onStart()
        binding.mapFrag.onStart()
    }

    override fun onPause() {
        super.onPause()
        binding.mapFrag.onPause()
//        stopLocationUpdates()
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.mapFrag.onDestroy()
//        stopLocationUpdates()
    }

    override fun onResume() {
        super.onResume()
        binding.mapFrag.onResume()
//        startLocationUpdates()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        binding.mapFrag.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle, outPersistentState: PersistableBundle) {
        super.onSaveInstanceState(outState, outPersistentState)
        binding.mapFrag.onSaveInstanceState(outState)
    }

    private fun enableMyLocation() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ActivityCompat.checkSelfPermission(this, fine) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, coarse) != PackageManager.PERMISSION_GRANTED
        ) return

        googleMap.isMyLocationEnabled = true

        // Move camera to user's current location
        val fused = LocationServices.getFusedLocationProviderClient(this)
        fused.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val current = LatLng(location.latitude, location.longitude)
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 16f))
            }
        }
    }

    private fun startLocationUpdates() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ActivityCompat.checkSelfPermission(this, fine) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, coarse) != PackageManager.PERMISSION_GRANTED
        ) return

        googleMap.isMyLocationEnabled = true

        fusedLocation.requestLocationUpdates(
            locationRequest,
            locationCallback,
            mainLooper
        )
    }

    private fun stopLocationUpdates() {
        fusedLocation.removeLocationUpdates(locationCallback)
    }

    private fun drawRoute(origin: LatLng, destination: LatLng) {
        val apiKey = BuildConfig.MAPS_API_KEY

        val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=${origin.latitude},${origin.longitude}" +
                "&destination=${destination.latitude},${destination.longitude}" +
                "&mode=driving&key=$apiKey"

        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                Log.e("TAG", "onFailure: ", e)
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {

                val body = response.body?.string() ?: return

                val json = org.json.JSONObject(body)
                val routes = json.getJSONArray("routes")
                if (routes.length() == 0) return

                val polyline =
                    routes.getJSONObject(0)
                        .getJSONObject("overview_polyline")
                        .getString("points")

                val points = PolylineDecoder.decode(polyline)

                runOnUiThread {
                    googleMap.addPolyline(
                        PolylineOptions()
                            .addAll(points)
                            .width(12f)
                            .color(0xFF0A84FF.toInt())
                            .geodesic(true)
                    )
                }
            }
        })
    }

    private fun setupClusterer() {
        clusterManager = ClusterManager(this, googleMap)

        // Required to make clustering work when you move the map
        googleMap.setOnCameraIdleListener(clusterManager)
        googleMap.setOnMarkerClickListener(clusterManager)

        addItems()
    }

    private fun addItems() {
        val markers = listOf(
            CarClusterItem(coordinate1, "First", "City"),
            CarClusterItem(coordinate2, "Second", "City"),
            CarClusterItem(coordinate3, "Third", "City"),
            CarClusterItem(coordinate4, "Third", "City"),
            CarClusterItem(LatLng(28.669707, 77.161536), "Third", "City"),
            CarClusterItem(LatLng(28.669807, 77.161536), "Third", "City"),
            CarClusterItem(LatLng(28.669907, 77.161636), "Third", "City"),
            CarClusterItem(LatLng(28.669707, 77.161736), "Third", "City"),
            CarClusterItem(LatLng(28.669707, 77.161836), "Third", "City"),
            CarClusterItem(LatLng(28.679707, 77.171936), "Third", "City")
        )

        clusterManager.addItems(markers)
        clusterManager.cluster()
    }

}