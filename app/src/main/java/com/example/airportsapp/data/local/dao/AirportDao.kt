package com.example.airportsapp.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.airportsapp.data.local.entity.AirportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AirportDao {

    @Query("""
        SELECT * FROM airport 
        WHERE iata_code LIKE '%' || :query || '%' 
        OR name LIKE '%' || :query || '%'
        ORDER BY 
            CASE 
                WHEN iata_code = :query THEN 0
                WHEN iata_code LIKE :query || '%' THEN 1
                WHEN name LIKE :query || '%' THEN 2
                ELSE 3
            END,
            passengers DESC
        LIMIT 10
    """)
    fun searchAirports(query: String): Flow<List<AirportEntity>>

    @Query("SELECT * FROM airport WHERE iata_code = :iataCode")
    suspend fun getAirportByCode(iataCode: String): AirportEntity?

    @Query("SELECT * FROM airport WHERE iata_code IN (:codes)")
    fun getAirportsByCodes(codes: List<String>): Flow<List<AirportEntity>>

    // Новый метод: получить все аэропорты кроме указанного
    @Query("SELECT * FROM airport WHERE iata_code != :excludeCode ORDER BY passengers DESC")
    fun getAllAirportsExcept(excludeCode: String): Flow<List<AirportEntity>>
}