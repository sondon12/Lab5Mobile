package com.example.airportsapp.data.repository

import com.example.airportsapp.data.local.dao.AirportDao
import com.example.airportsapp.data.local.dao.FavoriteDao
import com.example.airportsapp.data.local.entity.FavoriteEntity
import com.example.airportsapp.data.preferences.UserPreferences
import com.example.airportsapp.domain.model.Airport
import com.example.airportsapp.domain.model.FavoriteFlight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AirportRepository(
    private val airportDao: AirportDao,
    private val favoriteDao: FavoriteDao,
    private val userPreferences: UserPreferences
) {
    fun searchAirports(query: String): Flow<List<Airport>> {
        return airportDao.searchAirports(query).map { entities ->
            entities.map { entity ->
                Airport(
                    id = entity.id,
                    iataCode = entity.iataCode,
                    name = entity.name,
                    passengers = entity.passengers
                )
            }
        }
    }

    suspend fun getAirportByCode(iataCode: String): Airport? {
        return airportDao.getAirportByCode(iataCode)?.let { entity ->
            Airport(
                id = entity.id,
                iataCode = entity.iataCode,
                name = entity.name,
                passengers = entity.passengers
            )
        }
    }

    // Получить все возможные рейсы из выбранного аэропорта
    fun getAvailableFlightsFrom(departureCode: String): Flow<List<FavoriteFlight>> {
        return airportDao.getAllAirportsExcept(departureCode).map { airports ->
            airports.map { destination ->
                FavoriteFlight(
                    departureCode = departureCode,
                    destinationCode = destination.iataCode,
                    departureName = departureCode,
                    destinationName = destination.name
                )
            }
        }
    }

    fun getFavoriteFlights(): Flow<List<FavoriteFlight>> {
        return favoriteDao.getAllFavorites().map { favorites ->
            if (favorites.isEmpty()) {
                return@map emptyList<FavoriteFlight>()
            }

            val destinationCodes = favorites.map { it.destinationCode }
            val allAirports = airportDao.getAirportsByCodes(destinationCodes).first()
            val airportMap = allAirports.associateBy { it.iataCode }

            favorites.mapNotNull { favorite ->
                val destinationAirport = airportMap[favorite.destinationCode]
                if (destinationAirport != null) {
                    FavoriteFlight(
                        departureCode = favorite.departureCode,
                        destinationCode = favorite.destinationCode,
                        departureName = favorite.departureCode,
                        destinationName = destinationAirport.name
                    )
                } else {
                    FavoriteFlight(
                        departureCode = favorite.departureCode,
                        destinationCode = favorite.destinationCode,
                        departureName = favorite.departureCode,
                        destinationName = favorite.destinationCode
                    )
                }
            }
        }
    }

    fun isFavorite(departureCode: String, destinationCode: String): Flow<Boolean> {
        return favoriteDao.isFavorite(departureCode, destinationCode)
    }

    suspend fun toggleFavorite(departureCode: String, destinationCode: String, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteDao.deleteFavorite(departureCode, destinationCode)
        } else {
            favoriteDao.insertFavorite(
                FavoriteEntity(
                    departureCode = departureCode,
                    destinationCode = destinationCode
                )
            )
        }
    }

    fun getLastSearchQuery(): Flow<String> {
        return userPreferences.lastSearchQuery
    }

    suspend fun saveLastSearchQuery(query: String) {
        userPreferences.saveLastSearchQuery(query)
    }
}