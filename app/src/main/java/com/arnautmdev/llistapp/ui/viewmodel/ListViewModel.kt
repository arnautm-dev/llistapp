package com.arnautmdev.llistapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arnautmdev.llistapp.data.local.UserPreferencesRepository
import com.arnautmdev.llistapp.data.model.ListItem
import com.arnautmdev.llistapp.data.model.ShoppingList
import com.arnautmdev.llistapp.data.repository.AuthRepository
import com.arnautmdev.llistapp.data.repository.ListRepository
import com.arnautmdev.llistapp.data.repository.SearchResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ListViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val listRepository = ListRepository()
    private val preferencesRepository = UserPreferencesRepository(application.applicationContext)

    // Master list of all lists combined with local drag-and-drop order
    private val _lists = MutableStateFlow<List<ShoppingList>>(emptyList())
    val lists: StateFlow<List<ShoppingList>> = _lists.asStateFlow()

    // Items for currently opened list
    private val _currentListItems = MutableStateFlow<List<ListItem>>(emptyList())
    val currentListItems: StateFlow<List<ListItem>> = _currentListItems.asStateFlow()

    // Items map for counts: listId -> List<ListItem>
    private val _itemsMap = MutableStateFlow<Map<String, List<ListItem>>>(emptyMap())

    // Search query & results
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val searchResults: StateFlow<List<SearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var itemsJob: Job? = null
    private val listItemJobs = mutableMapOf<String, Job>()
    private var periodicCleanJob: Job? = null

    init {
        observeListsAndOrder()
        startPeriodicCartCleanup()
    }

    private fun observeListsAndOrder() {
        viewModelScope.launch {
            val remoteListsFlow = authRepository.authStateFlow.flatMapLatest { user ->
                if (user == null) {
                    listItemJobs.values.forEach { it.cancel() }
                    listItemJobs.clear()
                    _itemsMap.value = emptyMap()
                    flowOf(emptyList())
                } else {
                    listRepository.getListsFlow().catch { e ->
                        _error.value = e.message
                        emit(emptyList())
                    }
                }
            }

            combine(
                remoteListsFlow,
                preferencesRepository.listOrderFlow,
                _itemsMap
            ) { remoteLists, savedOrder, itemsMap ->
                // Sync item listeners for all lists so counts stay live on app open
                val currentIds = remoteLists.map { it.id }.toSet()
                val removedIds = listItemJobs.keys.filter { it !in currentIds }
                removedIds.forEach { id ->
                    listItemJobs.remove(id)?.cancel()
                }
                remoteLists.forEach { list ->
                    if (list.id !in listItemJobs) {
                        listItemJobs[list.id] = viewModelScope.launch {
                            listRepository.getItemsFlow(list.id)
                                .catch { e -> _error.value = e.message }
                                .collect { items ->
                                val updatedMap = _itemsMap.value.toMutableMap()
                                updatedMap[list.id] = items
                                _itemsMap.value = updatedMap
                            }
                        }
                    }
                }

                val orderedLists = if (savedOrder.isEmpty()) {
                    remoteLists
                } else {
                    val listMap = remoteLists.associateBy { it.id }
                    val sorted = savedOrder.mapNotNull { listMap[it] }
                    val remaining = remoteLists.filter { it.id !in savedOrder }
                    sorted + remaining
                }

                // Update items for each list to get exact counts
                orderedLists.map { list ->
                    val items = itemsMap[list.id] ?: emptyList()
                    val pending = items.count { it.status == ListItem.STATUS_PENDING }
                    val inCart = items.count { it.status == ListItem.STATUS_IN_CART }
                    list.copy(pendingCount = pending, inCartCount = inCart)
                }
            }.collect { listsWithCounts ->
                _lists.value = listsWithCounts
            }
        }
    }

    fun observeListItems(listId: String) {
        itemsJob?.cancel()
        itemsJob = viewModelScope.launch {
            // Clean expired cart items on list view
            listRepository.cleanExpiredCartItems()

            listRepository.getItemsFlow(listId)
                .catch { e -> _error.value = e.message }
                .collect { items ->
                _currentListItems.value = items

                // Update items map for counts
                val updatedMap = _itemsMap.value.toMutableMap()
                updatedMap[listId] = items
                _itemsMap.value = updatedMap

                // Refresh counts on main list
                _lists.value = _lists.value.map { list ->
                    if (list.id == listId) {
                        val pending = items.count { it.status == ListItem.STATUS_PENDING }
                        val inCart = items.count { it.status == ListItem.STATUS_IN_CART }
                        list.copy(pendingCount = pending, inCartCount = inCart)
                    } else {
                        list
                    }
                }
            }
        }
    }

    private fun startPeriodicCartCleanup() {
        periodicCleanJob?.cancel()
        periodicCleanJob = viewModelScope.launch {
            while (true) {
                delay(60 * 1000L) // Every 1 minute check
                listRepository.cleanExpiredCartItems()
            }
        }
    }

    fun reorderLists(newOrderLists: List<ShoppingList>) {
        _lists.value = newOrderLists
        viewModelScope.launch {
            preferencesRepository.saveListOrder(newOrderLists.map { it.id })
        }
    }

    fun createList(name: String, color: String, createdBy: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val result = listRepository.createList(name, color, createdBy)
            result.fold(
                onSuccess = { newId ->
                    // Add new ID to order
                    val currentOrder = _lists.value.map { it.id }.toMutableList()
                    if (newId !in currentOrder) {
                        currentOrder.add(0, newId)
                        preferencesRepository.saveListOrder(currentOrder)
                    }
                    onCreated(newId)
                },
                onFailure = { err ->
                    _error.value = err.localizedMessage
                }
            )
        }
    }

    fun updateListName(listId: String, newName: String) {
        viewModelScope.launch {
            val result = listRepository.updateListName(listId, newName)
            if (result.isFailure) {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun updateListColor(listId: String, newColor: String) {
        viewModelScope.launch {
            val result = listRepository.updateListColor(listId, newColor)
            if (result.isFailure) {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch {
            val result = listRepository.deleteList(listId)
            result.fold(
                onSuccess = {
                    val updatedOrder = _lists.value.map { it.id }.filter { it != listId }
                    preferencesRepository.saveListOrder(updatedOrder)
                },
                onFailure = { err ->
                    _error.value = err.localizedMessage
                }
            )
        }
    }

    fun addItem(listId: String, name: String, quantity: Int, createdBy: String) {
        viewModelScope.launch {
            val result = listRepository.addItem(listId, name, quantity, createdBy)
            if (result.isFailure) {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun markItemAsInCart(listId: String, itemId: String) {
        viewModelScope.launch {
            val result = listRepository.markItemAsInCart(listId, itemId)
            if (result.isSuccess) {
                _searchResults.value = _searchResults.value.map {
                    if (it.listId == listId && it.item.id == itemId) {
                        it.copy(item = it.item.copy(status = ListItem.STATUS_IN_CART))
                    } else it
                }
            } else {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun reopenItem(listId: String, itemId: String) {
        viewModelScope.launch {
            val result = listRepository.reopenItem(listId, itemId)
            if (result.isSuccess) {
                _searchResults.value = _searchResults.value.map {
                    if (it.listId == listId && it.item.id == itemId) {
                        it.copy(item = it.item.copy(status = ListItem.STATUS_PENDING))
                    } else it
                }
            } else {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteItem(listId: String, itemId: String) {
        viewModelScope.launch {
            val result = listRepository.deleteItem(listId, itemId)
            if (result.isFailure) {
                _error.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            val results = listRepository.searchItemsGlobal(query)
            _searchResults.value = results
            _isSearching.value = false
        }
    }

    fun buildShareText(list: ShoppingList, items: List<ListItem>, headerText: String): String {
        val sb = StringBuilder()
        sb.append(headerText.format(list.name))
        sb.append("\n")

        val pending = items.filter { it.status == ListItem.STATUS_PENDING }
        if (pending.isNotEmpty()) {
            sb.append("PRODUCTES PENDENTS\n")
            pending.forEach { item ->
                sb.append("- ${item.name} (x${item.quantity})\n")
            }
            sb.append("\n")
        }

        val inCart = items.filter { it.status == ListItem.STATUS_IN_CART }
        if (inCart.isNotEmpty()) {
            sb.append("JA A LA CISTELLA\n")
            inCart.forEach { item ->
                sb.append("- ${item.name} (x${item.quantity})\n")
            }
        }

        return sb.toString().trimEnd()
    }

    fun clearError() {
        _error.value = null
    }
}
