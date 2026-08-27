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
                else trySend(snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.toObject(Customer::class.java)?.copy(id = document.id)
                })
            }
        awaitClose { registration.remove() }
    }

    override fun orders(): Flow<List<Order>> = callbackFlow {
        val registration = userDocument.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.toObject(Order::class.java)?.copy(id = document.id)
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
