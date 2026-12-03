package com.rietalgharib.ordernest.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import com.rietalgharib.ordernest.importing.ConfirmedOrderImport
import com.rietalgharib.ordernest.importing.OrderImportResult

class FirestoreBusinessRepository(
    private val userId: String,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : BusinessRepository {
    private val userDocument = firestore.collection("users").document(userId)

    override suspend fun importOrder(command: ConfirmedOrderImport): OrderImportResult {
        require(command.validationErrors().isEmpty())
        val marker = userDocument.collection("imports").document(command.operationId)
        val customerRef = command.existingCustomer?.let { userDocument.collection("customers").document(it.id) }
            ?: userDocument.collection("customers").document()
        val orderRef = userDocument.collection("orders").document()
        val paymentRef = command.initialPayment?.let { orderRef.collection("payments").document() }
        return firestore.runTransaction { transaction ->
            val previous = transaction.get(marker)
            if (previous.exists()) return@runTransaction OrderImportResult(
                customerId = previous.getString("customerId").orEmpty(),
                orderId = previous.getString("orderId").orEmpty(),
                paymentId = previous.getString("paymentId"),
                createdCustomer = previous.getBoolean("createdCustomer") ?: false,
            )
            val now = System.currentTimeMillis()
            val customer = command.existingCustomer ?: storedCustomer(customerRef.id, command.newCustomerName, command.newCustomerEmail, command.newCustomerPhone, now)
            if (command.existingCustomer == null) transaction.set(customerRef, customer)
            val paidCents = command.initialPayment?.amountCents ?: 0L
            transaction.set(orderRef, mapOf(
                "id" to "", "title" to command.orderTitle.trim(), "customerId" to customer.id,
                "customerName" to customer.name, "amountCents" to command.amountCents,
                "notes" to command.notes.trim(), "trackingUrl" to "", "trackingToken" to "",
                "status" to OrderStatus.Pending.name, "paymentStatus" to paymentSummary(command.amountCents, paidCents).status.name,
                "paidCents" to paidCents, "paymentLedgerInitialized" to true, "dueAt" to command.dueAt,
                "createdAt" to now, "updatedAt" to now,
                "creationSource" to OrderCreationSource.MessageImport.name,
            ))
            command.initialPayment?.let { transaction.set(paymentRef!!, paymentData(it)) }
            val result = OrderImportResult(customer.id, orderRef.id, paymentRef?.id, command.existingCustomer == null)
            transaction.set(marker, mapOf(
                "customerId" to result.customerId, "orderId" to result.orderId,
                "paymentId" to (result.paymentId ?: ""), "createdCustomer" to result.createdCustomer,
                "createdAt" to now,
            ))
            result
        }.await()
    }

    override fun settings(): Flow<BusinessSettings> = callbackFlow {
        val registration = userDocument.collection("settings").document("business")
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(
                    BusinessSettings(
                        businessName = snapshot?.getString("businessName").orEmpty(),
                        currencyCode = snapshot?.getString("currencyCode") ?: "USD",
                    ),
                )
            }
        awaitClose { registration.remove() }
    }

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

    override fun orderTemplates(): Flow<List<OrderTemplate>> = callbackFlow {
        val registration = userDocument.collection("orderTemplates")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document ->
                    OrderTemplate(
                        id = document.id,
                        title = document.getString("title").orEmpty(),
                        defaultNotes = document.getString("defaultNotes").orEmpty(),
                        defaultAmountCents = document.getLong("defaultAmountCents"),
                        defaultDurationDays = document.getLong("defaultDurationDays")?.toInt(),
                        createdAt = document.getLong("createdAt") ?: 0L,
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override fun catalogItems(): Flow<List<CatalogItem>> = callbackFlow {
        val registration = userDocument.collection("catalogItems")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { it.toCatalogItem() })
            }
        awaitClose { registration.remove() }
    }

    override fun conversations(): Flow<List<Conversation>> = callbackFlow {
        val registration = userDocument.collection("conversations")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document ->
                    Conversation(
                        id = document.id,
                        channel = document.getString("channel").orEmpty(),
                        status = document.getString("status") ?: ConversationStatus.Automated.name,
                        externalAccountId = document.getString("externalAccountId").orEmpty(),
                        externalCustomerId = document.getString("externalCustomerId").orEmpty(),
                        externalConversationId = document.getString("externalConversationId").orEmpty(),
                        latestExternalMessageId = document.getString("latestExternalMessageId").orEmpty(),
                        botSessionId = document.getString("botSessionId").orEmpty(),
                        lastMessagePreview = document.getString("lastMessagePreview").orEmpty(),
                        handoffReason = document.getString("handoffReason").orEmpty(),
                        externalOpenUrl = document.getString("externalOpenUrl").orEmpty(),
                        lastInboundAt = document.getLong("lastInboundAt") ?: 0L,
                        lastOutboundAt = document.getLong("lastOutboundAt") ?: 0L,
                        serviceWindowExpiresAt = document.getLong("serviceWindowExpiresAt") ?: 0L,
                        messageCount = document.getLong("messageCount")?.toInt() ?: 0,
                        createdAt = document.getLong("createdAt") ?: 0L,
                        updatedAt = document.getLong("updatedAt") ?: 0L,
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override fun conversationMessages(conversationId: String): Flow<List<ConversationMessage>> = callbackFlow {
        val registration = userDocument.collection("conversations").document(conversationId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document -> ConversationMessage(
                    id = document.id,
                    role = document.getString("role") ?: "System",
                    text = document.getString("text").orEmpty(),
                    messageType = document.getString("messageType") ?: "Text",
                    timestamp = document.getLong("timestamp") ?: 0L,
                ) })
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
                        trackingUrl = document.getString("trackingUrl").orEmpty(),
                        trackingToken = document.getString("trackingToken").orEmpty(),
                        status = document.getString("status") ?: OrderStatus.Pending.name,
                        paymentStatus = document.getString("paymentStatus") ?: PaymentStatus.Unpaid.name,
                        paidCents = document.getLong("paidCents") ?: 0L,
                        paymentLedgerInitialized = document.getBoolean("paymentLedgerInitialized") ?: false,
                        dueAt = document.getLong("dueAt") ?: 0L,
                        createdAt = document.getLong("createdAt") ?: 0L,
                        updatedAt = document.getLong("updatedAt") ?: document.getLong("createdAt") ?: 0L,
                        creationSource = document.getString("creationSource") ?: OrderCreationSource.Manual.name,
                        sourceChannel = document.getString("sourceChannel").orEmpty(),
                        conversationId = document.getString("conversationId").orEmpty(),
                        botSessionId = document.getString("botSessionId").orEmpty(),
                        externalConfirmationMessageId = document.getString("externalConfirmationMessageId").orEmpty(),
                        automationStatus = document.getString("automationStatus") ?: AutomationStatus.None.name,
                        handoffReason = document.getString("handoffReason").orEmpty(),
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override fun payments(orderId: String): Flow<List<Payment>> = callbackFlow {
        val registration = userDocument.collection("orders").document(orderId).collection("payments")
            .orderBy("paidAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else trySend(snapshot?.documents.orEmpty().map { document ->
                    Payment(
                        id = document.id,
                        amountCents = document.getLong("amountCents") ?: 0L,
                        paidAt = document.getLong("paidAt") ?: 0L,
                        paymentMethod = document.getString("paymentMethod") ?: PaymentMethod.Other.name,
                        note = document.getString("note").orEmpty(),
                    )
                })
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addCustomer(name: String, email: String, phone: String): Customer {
        val reference = userDocument.collection("customers").document()
        val customer = storedCustomer(reference.id, name, email, phone, System.currentTimeMillis())
        reference.set(customer).await()
        return customer
    }

    override suspend fun updateCustomer(customerId: String, name: String, email: String, phone: String) {
        userDocument.collection("customers").document(customerId).update(
            mapOf("name" to name.trim(), "email" to email.trim(), "phone" to phone.trim()),
        ).await()
    }

    override suspend fun deleteCustomer(customerId: String) {
        userDocument.collection("customers").document(customerId).delete().await()
    }

    override suspend fun addOrder(
        title: String,
        customer: Customer,
        amountCents: Long,
        notes: String,
        dueAt: Long,
        initialPayment: NewPayment?,
    ) {
        val orderReference = userDocument.collection("orders").document()
        val paidCents = initialPayment?.amountCents ?: 0L
        val status = paymentSummary(amountCents, paidCents).status
        val now = System.currentTimeMillis()
        val batch = firestore.batch().set(orderReference, mapOf(
            "id" to "", "title" to title.trim(), "customerId" to customer.id,
            "customerName" to customer.name, "amountCents" to amountCents,
            "notes" to notes.trim(), "trackingUrl" to "", "trackingToken" to "", "status" to OrderStatus.Pending.name,
            "paymentStatus" to status.name, "paidCents" to paidCents,
            "paymentLedgerInitialized" to true, "dueAt" to dueAt,
            "createdAt" to now, "updatedAt" to now,
            "creationSource" to OrderCreationSource.Manual.name,
        ))
        initialPayment?.let { payment ->
            batch.set(orderReference.collection("payments").document(), paymentData(payment))
        }
        batch.commit().await()
    }

    override suspend fun updateOrder(
        orderId: String,
        title: String,
        customer: Customer,
        amountCents: Long,
        notes: String,
        dueAt: Long,
        publicBusinessName: String,
    ) {
        val orderReference = userDocument.collection("orders").document(orderId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(orderReference)
            val ledgerInitialized = snapshot.getBoolean("paymentLedgerInitialized") ?: false
            val paidCents = snapshot.getLong("paidCents") ?: 0L
            val trackingToken = snapshot.getString("trackingToken").orEmpty()
            val now = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim(),
                "customerId" to customer.id,
                "customerName" to customer.name,
                "amountCents" to amountCents,
                "notes" to notes.trim(),
                "dueAt" to dueAt,
                "updatedAt" to now,
            )
            if (ledgerInitialized) updates["paymentStatus"] = paymentSummary(amountCents, paidCents).status.name
            transaction.update(orderReference, updates)
            if (trackingToken.isNotBlank()) transaction.set(
                firestore.collection("publicTracking").document(trackingToken),
                publicProjection(publicBusinessName.trim(), title.trim(), snapshot.getString("status") ?: OrderStatus.Pending.name, dueAt, now),
            )
        }.await()
    }

    override suspend fun updateOrderStatus(orderId: String, status: OrderStatus, publicBusinessName: String) {
        val orderReference = userDocument.collection("orders").document(orderId)
        firestore.runTransaction { transaction ->
            val order = transaction.get(orderReference)
            val token = order.getString("trackingToken").orEmpty()
            val now = System.currentTimeMillis()
            transaction.update(orderReference, mapOf("status" to status.name, "updatedAt" to now))
            if (token.isNotBlank()) transaction.set(
                firestore.collection("publicTracking").document(token),
                publicProjection(publicBusinessName.trim(), order.getString("title").orEmpty(), status.name, order.getLong("dueAt") ?: 0L, now),
            )
        }.await()
    }

    override suspend fun deleteOrder(orderId: String) {
        val orderReference = userDocument.collection("orders").document(orderId)
        firestore.runTransaction { transaction ->
            val order = transaction.get(orderReference)
            val token = order.getString("trackingToken").orEmpty()
            transaction.delete(orderReference)
            if (token.isNotBlank()) {
                transaction.delete(firestore.collection("publicTracking").document(token))
                transaction.delete(firestore.collection("trackingOwners").document(token))
            }
        }.await()
    }

    override suspend fun addPayment(orderId: String, payment: NewPayment) {
        val orderReference = userDocument.collection("orders").document(orderId)
        val paymentReference = orderReference.collection("payments").document()
        firestore.runTransaction { transaction ->
            val order = transaction.get(orderReference)
            val total = order.getLong("amountCents") ?: 0L
            val paid = Math.addExact(order.getLong("paidCents") ?: 0L, payment.amountCents)
            transaction.set(paymentReference, paymentData(payment))
            transaction.update(orderReference, ledgerUpdate(total, paid))
        }.await()
    }

    override suspend fun updatePayment(orderId: String, paymentId: String, payment: NewPayment) {
        val orderReference = userDocument.collection("orders").document(orderId)
        val paymentReference = orderReference.collection("payments").document(paymentId)
        firestore.runTransaction { transaction ->
            val existingPayment = transaction.get(paymentReference)
            val order = transaction.get(orderReference)
            val previousAmount = existingPayment.getLong("amountCents") ?: 0L
            val currentPaid = order.getLong("paidCents") ?: 0L
            val paid = Math.addExact(Math.subtractExact(currentPaid, previousAmount), payment.amountCents).coerceAtLeast(0L)
            transaction.set(paymentReference, paymentData(payment))
            transaction.update(orderReference, ledgerUpdate(order.getLong("amountCents") ?: 0L, paid))
        }.await()
    }

    override suspend fun deletePayment(orderId: String, paymentId: String) {
        val orderReference = userDocument.collection("orders").document(orderId)
        val paymentReference = orderReference.collection("payments").document(paymentId)
        firestore.runTransaction { transaction ->
            val existingPayment = transaction.get(paymentReference)
            val order = transaction.get(orderReference)
            val amount = existingPayment.getLong("amountCents") ?: 0L
            val paid = ((order.getLong("paidCents") ?: 0L) - amount).coerceAtLeast(0L)
            transaction.delete(paymentReference)
            transaction.update(orderReference, ledgerUpdate(order.getLong("amountCents") ?: 0L, paid))
        }.await()
    }

    override suspend fun enableTracking(orderId: String, publicBusinessName: String): String {
        val token = generateTrackingToken()
        val orderReference = userDocument.collection("orders").document(orderId)
        val ownerReference = firestore.collection("trackingOwners").document(token)
        val publicReference = firestore.collection("publicTracking").document(token)
        return firestore.runTransaction { transaction ->
            val order = transaction.get(orderReference)
            val existingToken = order.getString("trackingToken").orEmpty()
            if (existingToken.isNotBlank()) return@runTransaction trackingLink(existingToken)
            val now = System.currentTimeMillis()
            transaction.set(ownerReference, mapOf("ownerId" to userId))
            transaction.set(publicReference, publicProjection(
                publicBusinessName.trim(), order.getString("title").orEmpty(),
                order.getString("status") ?: OrderStatus.Pending.name,
                order.getLong("dueAt") ?: 0L, now,
            ))
            transaction.update(orderReference, mapOf("trackingToken" to token, "updatedAt" to now))
            trackingLink(token)
        }.await()
    }

    override suspend fun updateSettings(settings: BusinessSettings, publicBusinessName: String) {
        userDocument.collection("settings").document("business").set(settings).await()
        val trackedOrders = userDocument.collection("orders").get().await().documents.filter { it.getString("trackingToken").orEmpty().isNotBlank() }
        trackedOrders.chunked(450).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { order ->
                val token = order.getString("trackingToken").orEmpty()
                batch.update(firestore.collection("publicTracking").document(token), "businessName", publicBusinessName.trim())
            }
            batch.commit().await()
        }
    }

    override suspend fun addOrderTemplate(template: OrderTemplate) {
        userDocument.collection("orderTemplates").add(templateData(template, System.currentTimeMillis())).await()
    }

    override suspend fun updateOrderTemplate(template: OrderTemplate) {
        userDocument.collection("orderTemplates").document(template.id)
            .set(templateData(template, template.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis())).await()
    }

    override suspend fun deleteOrderTemplate(templateId: String) {
        userDocument.collection("orderTemplates").document(templateId).delete().await()
    }

    override suspend fun addCatalogItem(item: CatalogItem) {
        require(item.validationErrors().isEmpty())
        val now = System.currentTimeMillis()
        userDocument.collection("catalogItems").add(catalogData(item, now, now)).await()
    }

    override suspend fun updateCatalogItem(item: CatalogItem) {
        require(item.id.isNotBlank() && item.validationErrors().isEmpty())
        userDocument.collection("catalogItems").document(item.id)
            .set(catalogData(item, item.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(), System.currentTimeMillis())).await()
    }

    override suspend fun deleteCatalogItem(itemId: String) {
        userDocument.collection("catalogItems").document(itemId).delete().await()
    }

    private fun templateData(template: OrderTemplate, createdAt: Long): Map<String, Any> = buildMap {
        put("title", template.title.trim())
        put("defaultNotes", template.defaultNotes.trim())
        template.defaultAmountCents?.let { put("defaultAmountCents", it) }
        template.defaultDurationDays?.let { put("defaultDurationDays", it) }
        put("createdAt", createdAt)
    }

    private fun paymentData(payment: NewPayment): Map<String, Any> = mapOf(
        "amountCents" to payment.amountCents,
        "paidAt" to payment.paidAt,
        "paymentMethod" to payment.paymentMethod.name,
        "note" to payment.note.trim(),
    )

    private fun ledgerUpdate(totalCents: Long, paidCents: Long): Map<String, Any> = mapOf(
        "paidCents" to paidCents,
        "paymentLedgerInitialized" to true,
        "paymentStatus" to paymentSummary(totalCents, paidCents).status.name,
    )

    private fun publicProjection(businessName: String, orderTitle: String, status: String, dueAt: Long, updatedAt: Long): Map<String, Any> = mapOf(
        "businessName" to businessName,
        "orderTitle" to orderTitle,
        "status" to status,
        "dueAt" to dueAt,
        "updatedAt" to updatedAt,
    )
}

internal fun storedCustomer(documentId: String, name: String, email: String, phone: String, createdAt: Long) = Customer(
    id = documentId,
    name = name.trim(),
    email = email.trim(),
    phone = phone.trim(),
    createdAt = createdAt,
)

internal fun catalogData(item: CatalogItem, createdAt: Long, updatedAt: Long): Map<String, Any> = buildMap {
    put("active", item.active)
    put("englishName", item.englishName.trim()); put("arabicName", item.arabicName.trim())
    put("englishDescription", item.englishDescription.trim()); put("arabicDescription", item.arabicDescription.trim())
    put("basePriceCents", item.basePriceCents); put("currencyCode", item.currencyCode.trim().uppercase())
    item.preparationDays?.let { put("preparationDays", it) }
    put("minimumQuantity", item.minimumQuantity); item.maximumQuantity?.let { put("maximumQuantity", it) }
    put("depositRule", mapOf("type" to item.depositRule.type, "value" to item.depositRule.value))
    put("alwaysRequiresApproval", item.alwaysRequiresApproval)
    put("optionGroups", item.optionGroups.map { group -> buildMap<String, Any> {
        put("key", group.key); put("englishLabel", group.englishLabel.trim()); put("arabicLabel", group.arabicLabel.trim())
        put("type", group.type); put("required", group.required); put("minimumSelections", group.minimumSelections)
        group.maximumSelections?.let { put("maximumSelections", it) }; group.maximumTextLength?.let { put("maximumTextLength", it) }
        put("requiresMerchantReview", group.requiresMerchantReview); put("sortOrder", group.sortOrder)
        put("choices", group.choices.map { choice -> mapOf(
            "key" to choice.key, "englishLabel" to choice.englishLabel.trim(), "arabicLabel" to choice.arabicLabel.trim(),
            "priceAdjustmentCents" to choice.priceAdjustmentCents, "sortOrder" to choice.sortOrder,
        ) })
    } })
    put("sortOrder", item.sortOrder); put("createdAt", createdAt); put("updatedAt", updatedAt)
}

private fun DocumentSnapshot.toCatalogItem(): CatalogItem {
    val groups = (get("optionGroups") as? List<*>).orEmpty().mapNotNull { rawGroup ->
        val group = rawGroup as? Map<*, *> ?: return@mapNotNull null
        val choices = (group["choices"] as? List<*>).orEmpty().mapNotNull { rawChoice ->
            val choice = rawChoice as? Map<*, *> ?: return@mapNotNull null
            CatalogOptionChoice(
                key = choice["key"] as? String ?: "",
                englishLabel = choice["englishLabel"] as? String ?: "",
                arabicLabel = choice["arabicLabel"] as? String ?: "",
                priceAdjustmentCents = (choice["priceAdjustmentCents"] as? Number)?.toLong() ?: 0L,
                sortOrder = (choice["sortOrder"] as? Number)?.toInt() ?: 0,
            )
        }
        CatalogOptionGroup(
            key = group["key"] as? String ?: "",
            englishLabel = group["englishLabel"] as? String ?: "",
            arabicLabel = group["arabicLabel"] as? String ?: "",
            type = group["type"] as? String ?: CatalogOptionType.SingleSelect.name,
            required = group["required"] as? Boolean ?: false,
            minimumSelections = (group["minimumSelections"] as? Number)?.toInt() ?: 0,
            maximumSelections = (group["maximumSelections"] as? Number)?.toInt(),
            maximumTextLength = (group["maximumTextLength"] as? Number)?.toInt(),
            requiresMerchantReview = group["requiresMerchantReview"] as? Boolean ?: false,
            choices = choices,
            sortOrder = (group["sortOrder"] as? Number)?.toInt() ?: 0,
        )
    }
    val deposit = get("depositRule") as? Map<*, *>
    return CatalogItem(
        id = id,
        active = getBoolean("active") ?: true,
        englishName = getString("englishName").orEmpty(),
        arabicName = getString("arabicName").orEmpty(),
        englishDescription = getString("englishDescription").orEmpty(),
        arabicDescription = getString("arabicDescription").orEmpty(),
        basePriceCents = getLong("basePriceCents") ?: 0L,
        currencyCode = getString("currencyCode") ?: "USD",
        preparationDays = getLong("preparationDays")?.toInt(),
        minimumQuantity = getLong("minimumQuantity")?.toInt() ?: 1,
        maximumQuantity = getLong("maximumQuantity")?.toInt(),
        depositRule = DepositRule(
            type = deposit?.get("type") as? String ?: DepositType.None.name,
            value = (deposit?.get("value") as? Number)?.toLong() ?: 0L,
        ),
        alwaysRequiresApproval = getBoolean("alwaysRequiresApproval") ?: false,
        optionGroups = groups,
        sortOrder = getLong("sortOrder")?.toInt() ?: 0,
        createdAt = getLong("createdAt") ?: 0L,
        updatedAt = getLong("updatedAt") ?: 0L,
    )
}
