package com.example.airportsapp.domain.model

data class Airport(
    val id: Int,
    val iataCode: String,
    val name: String,
    val passengers: Int
)