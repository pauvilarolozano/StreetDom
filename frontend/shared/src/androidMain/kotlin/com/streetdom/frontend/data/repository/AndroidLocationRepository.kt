package com.streetdom.frontend.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.repository.LocationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AndroidLocationRepository(
    context: Context
) : LocationRepository {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)


    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): GpsPosition? {
        return try {
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(0L)
                .build()

            fusedLocationClient.getCurrentLocation(request, null).await()?.toGpsPosition()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    override fun locationStream(): Flow<GpsPosition> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(1_000L)
            .setMinUpdateDistanceMeters(0f)
            .setMaxUpdateAgeMillis(0L)
            .setWaitForAccurateLocation(true)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { trySend(it.toGpsPosition()) }
            }
        }

        val registration = fusedLocationClient.requestLocationUpdates(
            request, callback, Looper.getMainLooper()
        )
        registration.addOnFailureListener {
            close(it)
        }
        awaitClose {
            registration.addOnSuccessListener {
                fusedLocationClient.removeLocationUpdates(callback)
            }
        }
    }

    private fun Location.toGpsPosition(): GpsPosition {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return GpsPosition(
            latitude = latitude,
            longitude = longitude,
            recordedAt = formatter.format(Date(time)),
            accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else null,
        )
    }

    override fun isLocationEnabled(): Boolean {
        return locationManager.isProviderEnabled(
            LocationManager.GPS_PROVIDER
        ) || locationManager.isProviderEnabled(
            LocationManager.NETWORK_PROVIDER
        )
    }
}
