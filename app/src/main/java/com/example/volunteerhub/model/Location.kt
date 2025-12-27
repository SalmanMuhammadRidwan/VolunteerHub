package com.example.volunteerhub.model

import com.google.firebase.firestore.GeoPoint

data class Location(
    val address: String = "",
    val geopoint: GeoPoint? = null
)
