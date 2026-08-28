package com.rietalgharib.ordernest.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreBusinessRepository(
    private val userId: String,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : BusinessRepository {
    private val userDocument = firestore.collection("users").document(userId)

    override fun customers(): Flow<List<Customer>> = callbackFlow {
        val registration = userDocument.collection("customers")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document ->
                    Customer(
                        id = document.id,
                        name = document.getString("name").orEmpty(),
                        email = document.getString("email").orEmpty(),
                        phone = document.getString("phone").orEmpty(),
                        createdAt = document.getLong("createdAt") ?: 0L,
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override fun orders(): Flow<List<Order>> = callbackFlow {
        val registration = userDocument.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document ->
                    Order(
                        id = document.id,
                        title = document.getString("title").orEmpty(),
                        customerId = document.getString("customerId").orEmpty(),
                        customerName = document.getString("customerName").orEmpty(),
                        amountCents = document.getLong("amountCents") ?: 0L,
                        notes = document.getString("notes").orEmpty(),
                        status = document.getString("status") ?: OrderStatus.Pending.name,
                        createdAt = document.getLong("createdAt") ?: 0L,
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addCustomer(name: String, email: String, phone: String) {
        userDocument.collection("customers").add(
            Customer(name = name.trim(), email = email.trim(), phone = phone.trim(), createdAt = System.currentTimeMillis()),
        ).await()
    }

    override suspend fun addOrder(
        title: String,
        customer: Customer,
        amountCents: Long,
        notes: String,
    ) {
        userDocument.collection("orders").add(
            Order(
                title = title.trim(),
                customerId = customer.id,
                customerName = customer.name,
                amountCents = amountCents,
                notes = notes.trim(),
                createdAt = System.currentTimeMillis(),
            ),
        ).await()
    }

    override suspend fun updateOrderStatus(orderId: String, status: OrderStatus) {
        userDocument.collection("orders").document(orderId).update("status", status.name).await()
    }
}
