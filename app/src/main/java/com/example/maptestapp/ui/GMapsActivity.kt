package com.example.maptestapp.ui

import android.Manifest
import android.animation.ValueAnimator
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.util.Log
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.maptestapp.BuildConfig
import com.example.maptestapp.PolylineDecoder
import com.example.maptestapp.R
import com.example.maptestapp.databinding.ActivityGmapsBinding
import com.example.maptestapp.databinding.BottomGeofenceDetailBinding
import com.example.maptestapp.receiver.GeofenceBroadcastReceiver
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polygon
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class GMapsActivity : AppCompatActivity(), OnMapReadyCallback {
    private val TAG = GMapsActivity::class.simpleName
    private lateinit var binding: ActivityGmapsBinding
    private lateinit var fusedLocation: FusedLocationProviderClient
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            val granted =
                perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true || perms[Manifest.permission.ACCESS_BACKGROUND_LOCATION] == true

            if (granted) {
                enableMyLocation()
                addGeofence()
            }
        }
    private lateinit var googleMap: GoogleMap
    lateinit var polylinePoints: List<LatLng>
    lateinit var vehicleMarker: Marker
    private val httpClient = OkHttpClient()
    private val clickedPoints = mutableListOf<LatLng>()
    private var drawnPolyline: Polygon? = null
    private var isDrawn = false
    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(this, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }
    private lateinit var geoFencingClient: GeofencingClient
    private val geofenceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val name = intent?.getStringExtra("locationName") ?: ""
            val lat = intent?.getDoubleExtra("latitude", 0.0) ?: 0.0
            val lng = intent?.getDoubleExtra("longitude", 0.0) ?: 0.0

            showBottomPopup(name, lat, lng)
        }
    }

    override fun onStart() {
        super.onStart()
        binding.mapView.onStart()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.mapView.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        binding.mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle, outPersistentState: PersistableBundle) {
        super.onSaveInstanceState(outState, outPersistentState)
        binding.mapView.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGmapsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fusedLocation = LocationServices.getFusedLocationProviderClient(this)
        geoFencingClient = LocationServices.getGeofencingClient(this)
        if (BuildConfig.MAPS_API_KEY.isEmpty()) {
            Toast.makeText(this, "Add Maps Api Key", Toast.LENGTH_SHORT).show()
        }
        binding.mapView.onCreate(savedInstanceState)
        binding.mapView.getMapAsync(this)

        polylinePoints = listOf(
            LatLng(28.657024, 77.149415),
            LatLng(28.659224, 77.145572),
            LatLng(28.661426, 77.150696),
            LatLng(28.659707, 77.151536)
        )

        binding.draw.setOnClickListener {
            if (!isDrawn) {
                drawClosedPolyline()
                isDrawn = true
            }
        }

    }

    override fun onMapReady(map: GoogleMap) {
        Log.i(TAG, "onMapReady: ")
        googleMap = map
        requestLocationPermission()
        googleMap.addPolyline(
            PolylineOptions().addAll(polylinePoints).width(12f).color(0xFF0A84FF.toInt())
                .geodesic(true).clickable(true)
        )
        vehicleMarker = googleMap.addMarker(
            MarkerOptions().position(polylinePoints.first()).flat(true)
                .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_car))
        )!!
        googleMap.setOnPolylineClickListener { polyline ->
            if (polyline == vehicleMarker) {
                animateVehicle()
            }
        }

        googleMap.setOnMapClickListener { latLng ->
            isDrawn = false
            googleMap.addMarker(
                MarkerOptions().position(latLng)
                    .title("Point ${clickedPoints.size}")
            )

            clickedPoints.add(latLng)
        }

        googleMap.setOnMarkerClickListener { marker ->
            reverseGeocode(this, marker.position.latitude, marker.position.longitude) { address ->
                runOnUiThread {
                    showBottomPopup(
                        address ?: "Unknown Name",
                        marker.position.latitude,
                        marker.position.longitude
                    )
                }
            }
        }

    }

    private fun drawClosedPolyline() {

        if (clickedPoints.size < 3) {
            Toast.makeText(this, "Need at least 3 points to close shape", Toast.LENGTH_SHORT).show()
            return
        }

        // Close the shape
        val closedList = clickedPoints.toMutableList()
        closedList.add(clickedPoints.first())   // ⬅ closes the polyline

        // Remove old polyline if any
        drawnPolyline?.remove()

        drawnPolyline = googleMap.addPolygon(
            PolygonOptions()
                .addAll(closedList)
                .strokeWidth(4f)
                .strokeColor(0xFF0A84FF.toInt())
                .fillColor(Color.argb(100, 10, 132, 255))
                .geodesic(true)
        )
    }

    private fun requestLocationPermission() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }

        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        val backgroundLocation = Manifest.permission.ACCESS_BACKGROUND_LOCATION


        val granted = ActivityCompat.checkSelfPermission(
            this,
            fine
        ) == PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
            this, coarse
        ) == PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
            this,
            backgroundLocation
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            locationPermissionRequest.launch(arrayOf(fine, coarse, backgroundLocation))
        } else {
            enableMyLocation()
            addGeofence()
        }
    }

    private fun enableMyLocation() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ActivityCompat.checkSelfPermission(
                this,
                fine
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                coarse
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        googleMap.isMyLocationEnabled = true

        // Move camera to user's current location
        moveToCurrentLocation()
    }

    private fun moveToCurrentLocation() {

        val fused = LocationServices.getFusedLocationProviderClient(this)
        fused.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val current = LatLng(location.latitude, location.longitude)
                val circleOptions =
                    CircleOptions().strokeColor(Color.BLUE).center(current).radius(100.0)
                        .strokeWidth(5f)
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 16f))
                googleMap.addCircle(circleOptions)
            }
        }
    }

    private fun animateVehicle() {
        var index = 0

        val handler = Handler(Looper.getMainLooper())

        val runnable = object : Runnable {
            override fun run() {
                if (index < polylinePoints.size - 1) {

                    val start = polylinePoints[index]
                    val end = polylinePoints[index + 1]

                    val valueAnimator = ValueAnimator.ofFloat(0f, 1f)
                    valueAnimator.duration = 1500L  // duration per segment
                    valueAnimator.interpolator = LinearInterpolator()

                    valueAnimator.addUpdateListener { animation ->
                        val fraction = animation.animatedValue as Float

                        // Compute interpolated position
                        val lng = fraction * end.longitude + (1 - fraction) * start.longitude
                        val lat = fraction * end.latitude + (1 - fraction) * start.latitude
                        val newPos = LatLng(lat, lng)

                        // Update marker
                        vehicleMarker.position = newPos
                        vehicleMarker.rotation = bearingBetween(start, end)

                        googleMap.animateCamera(CameraUpdateFactory.newLatLng(newPos))
                    }

                    valueAnimator.start()
                    index++
                    handler.postDelayed(this, 1500L)
                }
            }
        }

        handler.post(runnable)
    }

    private fun bearingBetween(start: LatLng, end: LatLng): Float {
        val lat1 = Math.toRadians(start.latitude)
        val lon1 = Math.toRadians(start.longitude)
        val lat2 = Math.toRadians(end.latitude)
        val lon2 = Math.toRadians(end.longitude)

        val dLon = lon2 - lon1

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)

        return ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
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
                Log.e(TAG, "onFailure: ", e)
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

    private fun addGeofence() {
//        28.658103, 77.150388
        val geofence = Geofence.Builder()
            .setRequestId("ITG")
            .setCircularRegion(
                28.658103, 77.150388,
                100f             // radius in meters
            )
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(
                Geofence.GEOFENCE_TRANSITION_ENTER or
                        Geofence.GEOFENCE_TRANSITION_EXIT
            )
            .build()

        val geofenceRequest = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        geoFencingClient.addGeofences(
            geofenceRequest,
            geofencePendingIntent
        ).addOnSuccessListener {
            Log.d(TAG, "Geofence added successfully!")
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to add geofence: ${e.message}")
        }
    }

    private fun reverseGeocode(
        context: Context,
        lat: Double,
        lng: Double,
        callback: (String?) -> Unit
    ): Boolean {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            geocoder.getFromLocation(lat, lng, 1) {
                val address = it.firstOrNull()?.getAddressLine(0)
                callback(address)
            }
            return true
        } catch (e: Exception) {
            callback(null)
        }

        return false
    }


    private fun showBottomPopup(name: String, lat: Double, lng: Double) {
        val geofenceBinding = BottomGeofenceDetailBinding.inflate(layoutInflater)
        val bottomSheet = BottomSheetDialog(this)
        bottomSheet.setContentView(geofenceBinding.root)
        geofenceBinding.locationName.text = name
        geofenceBinding.latitude.text = lat.toString()
        geofenceBinding.longitude.text = lng.toString()
        bottomSheet.setOnDismissListener { bottomSheet.dismiss() }
        if (!bottomSheet.isShowing)
            bottomSheet.show()
    }
}