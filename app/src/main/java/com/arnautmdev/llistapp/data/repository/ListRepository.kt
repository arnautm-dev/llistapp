package com.arnautmdev.llistapp.data.repository

import com.arnautmdev.llistapp.data.model.ListItem
import com.arnautmdev.llistapp.data.model.ShoppingList
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ListRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private val listsCollection = firestore.collection("lists")

    fun getListsFlow(): Flow<List<ShoppingList>> = callbackFlow {
        val listener = listsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lists = snapshot?.documents?.mapNotNull { doc ->
                    val id = doc.id
                    val name = doc.getString("name") ?: ""
                    val color = doc.getString("color") ?: "teal"
                    val createdBy = doc.getString("createdBy") ?: ""
                    val createdAt = doc.getDate("createdAt")
                    ShoppingList(
                        id = id,
                        name = name,
                        color = color,
                        createdBy = createdBy,
                        createdAt = createdAt
                    )
                } ?: emptyList()
                trySend(lists)
            }
        awaitClose { listener.remove() }
    }

    fun getItemsFlow(listId: String): Flow<List<ListItem>> = callbackFlow {
        val listener = listsCollection.document(listId).collection("items")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val id = doc.id
                    val name = doc.getString("name") ?: ""
                    val quantity = doc.getLong("quantity")?.toInt() ?: 1
                    val status = doc.getString("status") ?: ListItem.STATUS_PENDING
                    val createdBy = doc.getString("createdBy") ?: ""
                    val createdAt = doc.getDate("createdAt")
                    val addedToCartAt = doc.getDate("addedToCartAt")
                    ListItem(
                        id = id,
                        listId = listId,
                        name = name,
                        quantity = quantity,
                        status = status,
                        createdBy = createdBy,
                        createdAt = createdAt,
                        addedToCartAt = addedToCartAt
                    )
                } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createList(name: String, color: String, createdBy: String): Result<String> {
        return try {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) return Result.failure(IllegalArgumentException("Name cannot be empty"))

            val existing = listsCollection.get().await()
            val duplicate = existing.documents.any {
                (it.getString("name") ?: "").trim().equals(trimmedName, ignoreCase = true)
            }
            if (duplicate) {
                return Result.failure(IllegalStateException("A list with this name already exists"))
            }

            val docRef = listsCollection.document()
            val data = hashMapOf(
                "name" to trimmedName,
                "color" to color,
                "createdBy" to createdBy,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateListName(listId: String, newName: String): Result<Unit> {
        return try {
            if (newName.isBlank()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
            listsCollection.document(listId).update("name", newName.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateListColor(listId: String, newColor: String): Result<Unit> {
        return try {
            listsCollection.document(listId).update("color", newColor).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteList(listId: String): Result<Unit> {
        return try {
            val itemsRef = listsCollection.document(listId).collection("items")
            val itemsSnapshot = itemsRef.get().await()
            val batch = firestore.batch()
            for (itemDoc in itemsSnapshot.documents) {
                batch.delete(itemDoc.reference)
            }
            batch.delete(listsCollection.document(listId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addItem(listId: String, name: String, quantity: Int, createdBy: String): Result<String> {
        return try {
            val trimmed = name.trim()
            if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Item name cannot be empty"))
            val normalizedName = trimmed.replaceFirstChar { it.lowercase() }
            val qty = if (quantity < 1) 1 else quantity

            val itemsCollection = listsCollection.document(listId).collection("items")
            val existingSnapshot = itemsCollection
                .whereEqualTo("status", ListItem.STATUS_PENDING)
                .get()
                .await()

            val duplicateDoc = existingSnapshot.documents.firstOrNull {
                (it.getString("name") ?: "").trim().equals(normalizedName, ignoreCase = true)
            }

            if (duplicateDoc != null) {
                val currentQty = duplicateDoc.getLong("quantity")?.toInt() ?: 1
                duplicateDoc.reference.update("quantity", currentQty + qty).await()
                return Result.success(duplicateDoc.id)
            }

            val itemRef = itemsCollection.document()
            val data = hashMapOf(
                "name" to normalizedName,
                "quantity" to qty,
                "status" to ListItem.STATUS_PENDING,
                "createdBy" to createdBy,
                "createdAt" to FieldValue.serverTimestamp(),
                "addedToCartAt" to null
            )
            itemRef.set(data).await()
            Result.success(itemRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markItemAsInCart(listId: String, itemId: String): Result<Unit> {
        return try {
            val itemRef = listsCollection.document(listId).collection("items").document(itemId)
            itemRef.update(
                mapOf(
                    "status" to ListItem.STATUS_IN_CART,
                    "addedToCartAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reopenItem(listId: String, itemId: String): Result<Unit> {
        return try {
            val itemRef = listsCollection.document(listId).collection("items").document(itemId)
            itemRef.update(
                mapOf(
                    "status" to ListItem.STATUS_PENDING,
                    "addedToCartAt" to FieldValue.delete()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteItem(listId: String, itemId: String): Result<Unit> {
        return try {
            listsCollection.document(listId).collection("items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Requirement 5.3: Automatic 1-hour deletion from Cart.
     * Deletes items in "in_cart" state where addedToCartAt was >= 1 hour ago (3600000 ms).
     */
    suspend fun cleanExpiredCartItems(): Int {
        var deletedCount = 0
        try {
            val listsSnapshot = listsCollection.get().await()
            val nowMs = System.currentTimeMillis()
            val oneHourAgoMs = nowMs - (60 * 60 * 1000)

            for (listDoc in listsSnapshot.documents) {
                val listId = listDoc.id
                val itemsSnapshot = listsCollection.document(listId).collection("items")
                    .whereEqualTo("status", ListItem.STATUS_IN_CART)
                    .get().await()

                val batch = firestore.batch()
                var batchCount = 0

                for (itemDoc in itemsSnapshot.documents) {
                    val addedToCartAt = itemDoc.getDate("addedToCartAt")
                    if (addedToCartAt != null && addedToCartAt.time <= oneHourAgoMs) {
                        batch.delete(itemDoc.reference)
                        batchCount++
                        deletedCount++
                    }
                }

                if (batchCount > 0) {
                    batch.commit().await()
                }
            }
        } catch (_: Exception) {
        }
        return deletedCount
    }

    /**
     * Requirement 5.5: Global Search across all lists.
     */
    suspend fun searchItemsGlobal(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()
        val results = mutableListOf<SearchResult>()
        try {
            val listsSnapshot = listsCollection.get().await()
            val searchQuery = query.trim().lowercase()

            for (listDoc in listsSnapshot.documents) {
                val listId = listDoc.id
                val listName = listDoc.getString("name") ?: ""
                val listColor = listDoc.getString("color") ?: "teal"

                val itemsSnapshot = listsCollection.document(listId).collection("items").get().await()
                for (itemDoc in itemsSnapshot.documents) {
                    val itemName = itemDoc.getString("name") ?: ""
                    if (itemName.lowercase().contains(searchQuery)) {
                        val quantity = itemDoc.getLong("quantity")?.toInt() ?: 1
                        val status = itemDoc.getString("status") ?: ListItem.STATUS_PENDING
                        results.add(
                            SearchResult(
                                item = ListItem(
                                    id = itemDoc.id,
                                    listId = listId,
                                    name = itemName,
                                    quantity = quantity,
                                    status = status
                                ),
                                listId = listId,
                                listName = listName,
                                listColor = listColor
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results
    }

    /**
     * Requirement 5.6: Export all shared lists & items as JSON.
     */
    suspend fun exportAllDataAsJson(): String {
        val root = JSONObject()
        val listsArray = JSONArray()

        val listsSnapshot = listsCollection.get().await()
        for (listDoc in listsSnapshot.documents) {
            val listObj = JSONObject()
            listObj.put("id", listDoc.id)
            listObj.put("name", listDoc.getString("name") ?: "")
            listObj.put("color", listDoc.getString("color") ?: "")
            listObj.put("createdBy", listDoc.getString("createdBy") ?: "")
            listObj.put("createdAt", listDoc.getDate("createdAt")?.time ?: 0L)

            val itemsArray = JSONArray()
            val itemsSnapshot = listsCollection.document(listDoc.id).collection("items").get().await()
            for (itemDoc in itemsSnapshot.documents) {
                val itemObj = JSONObject()
                itemObj.put("id", itemDoc.id)
                itemObj.put("name", itemDoc.getString("name") ?: "")
                itemObj.put("quantity", itemDoc.getLong("quantity")?.toInt() ?: 1)
                itemObj.put("status", itemDoc.getString("status") ?: ListItem.STATUS_PENDING)
                itemObj.put("createdBy", itemDoc.getString("createdBy") ?: "")
                itemObj.put("createdAt", itemDoc.getDate("createdAt")?.time ?: 0L)
                itemObj.put("addedToCartAt", itemDoc.getDate("addedToCartAt")?.time ?: 0L)
                itemsArray.put(itemObj)
            }
            listObj.put("items", itemsArray)
            listsArray.put(listObj)
        }

        root.put("app", "LlistApp")
        root.put("version", "1.0")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("lists", listsArray)
        return root.toString(2)
    }
}

data class SearchResult(
    val item: ListItem,
    val listId: String,
    val listName: String,
    val listColor: String
)
