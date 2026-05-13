package com.example.airportsapp.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.airportsapp.AirportsApp
import com.example.airportsapp.data.repository.AirportRepository
import com.example.airportsapp.domain.model.Airport
import com.example.airportsapp.domain.model.FavoriteFlight
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AirportsApp
    private val repository = AirportRepository(
        app.database.airportDao(),
        app.database.favoriteDao(),
        app.userPreferences
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _airportSuggestions = MutableStateFlow<List<Airport>>(emptyList())
    val airportSuggestions: StateFlow<List<Airport>> = _airportSuggestions.asStateFlow()

    private val _selectedAirport = MutableStateFlow<Airport?>(null)
    val selectedAirport: StateFlow<Airport?> = _selectedAirport.asStateFlow()

    private val _displayedRoutes = MutableStateFlow<List<FavoriteFlight>>(emptyList())
    val displayedRoutes: StateFlow<List<FavoriteFlight>> = _displayedRoutes.asStateFlow()

    private val _favoriteCount = MutableStateFlow(0)
    val favoriteCount: StateFlow<Int> = _favoriteCount.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Отдельный Flow для отслеживания избранного
    private var favoriteFlow: Flow<List<FavoriteFlight>> = emptyFlow()

    init {
        // Инициализируем Flow для избранного
        favoriteFlow = repository.getFavoriteFlights()

        loadLastSearch()
        observeFavorites()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoriteFlow.catch { e ->
                _errorMessage.value = "Ошибка загрузки избранного: ${e.message}"
            }.collect { favorites ->
                _favoriteCount.value = favorites.size
                // Если поиск не активен, показываем избранное
                if (!_isSearchActive.value) {
                    _displayedRoutes.value = favorites
                }
            }
        }
    }

    private fun loadLastSearch() {
        viewModelScope.launch {
            try {
                val lastQuery = repository.getLastSearchQuery().first()
                if (lastQuery.isNotEmpty()) {
                    _searchQuery.value = lastQuery
                    val airport = repository.getAirportByCode(lastQuery)
                    if (airport != null) {
                        onAirportSelected(airport)
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки данных: ${e.message}"
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        _errorMessage.value = null

        if (query.isEmpty()) {
            _airportSuggestions.value = emptyList()
            if (_isSearchActive.value) {
                _isSearchActive.value = false
                _selectedAirport.value = null
                // Возвращаемся к отображению избранного
                viewModelScope.launch {
                    val favorites = favoriteFlow.first()
                    _displayedRoutes.value = favorites
                }
            }
            return
        }

        viewModelScope.launch {
            repository.searchAirports(query).catch { e ->
                _errorMessage.value = "Ошибка поиска: ${e.message}"
                _airportSuggestions.value = emptyList()
            }.collect { airports ->
                _airportSuggestions.value = airports
            }
        }
    }

    fun onAirportSelected(airport: Airport) {
        _selectedAirport.value = airport
        _searchQuery.value = airport.iataCode
        _airportSuggestions.value = emptyList()
        _isSearchActive.value = true
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.saveLastSearchQuery(airport.iataCode)
                // Загружаем все возможные рейсы ОДИН РАЗ
                val flights = repository.getAvailableFlightsFrom(airport.iataCode).first()
                _displayedRoutes.value = flights
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки рейсов: ${e.message}"
                _displayedRoutes.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _selectedAirport.value = null
        _airportSuggestions.value = emptyList()
        _isSearchActive.value = false
        _isLoading.value = false
        _errorMessage.value = null

        viewModelScope.launch {
            repository.saveLastSearchQuery("")
            // Показываем избранное
            val favorites = favoriteFlow.first()
            _displayedRoutes.value = favorites
        }
    }

    fun toggleFavorite(departureCode: String, destinationCode: String) {
        viewModelScope.launch {
            try {
                val isFav = repository.isFavorite(departureCode, destinationCode).first()
                repository.toggleFavorite(departureCode, destinationCode, isFav)
                // Flow автоматически обновит список через observeFavorites()
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка избранного: ${e.message}"
            }
        }
    }

    fun isFavoriteFlight(departureCode: String, destinationCode: String): Flow<Boolean> {
        return repository.isFavorite(departureCode, destinationCode)
    }
}