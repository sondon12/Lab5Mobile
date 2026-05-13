package com.example.airportsapp.domain.model

data class FavoriteFlight(
    val departureCode: String,
    val destinationCode: String,
    val departureName: String,
    val destinationName: String
)