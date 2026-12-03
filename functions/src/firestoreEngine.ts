import { randomBytes } from "node:crypto";
import { DocumentReference, DocumentSnapshot, Firestore, FieldValue, Transaction, getFirestore } from "firebase-admin/firestore";
import { advanceConversation, newSession } from "./engine";
import { BotSession, CatalogItem, EngineResult, NormalizedInboundMessage, conversationDocumentId } from "./domain";
import { stableId } from "./processor";

export class FirestoreEngineProcessor {
  constructor(private readonly db: Firestore = getFirestore()) {}
  async process(input: NormalizedInboundMessage, defaultLanguage: "en" | "ar" = "en"): Promise<EngineResult> {
    if (!input.merchantId) throw new Error("trusted merchant routing is required");
    const base = this.db.doc(`users/${input.merchantId}`); const conversationId = conversationDocumentId(input.channel, input.externalConversationId);
    const receipt = base.collection("inboundEvents").doc(input.idempotencyKey); const sessionRef = base.collection("botSessions").doc(conversationId);
    const catalogSnapshot = await base.collection("catalogItems").where("active", "==", true).get();
    const catalog = catalogSnapshot.docs.map(doc => ({ id: doc.id, ...doc.data() } as CatalogItem));
    const trackingToken = randomBytes(24).toString("base64url");
    try {
      return await this.db.runTransaction(async transaction => {
        const previous = await transaction.get(receipt); if (previous.exists && previous.get("status") === "Processed") return previous.get("result") as EngineResult;
        const sessionDocument = await transaction.get(sessionRef); const session = sessionDocument.exists ? sessionDocument.data() as BotSession : newSession(conversationId, input.timestamp, defaultLanguage);
        const result = advanceConversation(session, input, catalog);
        const conversation = base.collection("conversations").doc(conversationId); const conversationSnapshot = await transaction.get(conversation);
        const identityRef = base.collection("channelIdentities").doc(stableId("identity", `${input.channel}:${input.externalCustomerId}`));
        const identity = result.command?.type === "CreateConfirmedOrder" ? await transaction.get(identityRef) : undefined;
        const contactIdentityRefs = result.command?.type === "CreateConfirmedOrder" ? [
          ...(result.session.email ? [base.collection("channelIdentities").doc(stableId("email", result.session.email.trim().toLowerCase()))] : []),
          ...(typeof input.providerDelivery?.verifiedPhone === "string" ? [base.collection("channelIdentities").doc(stableId("phone", input.providerDelivery.verifiedPhone.replace(/\D/g,"")))] : []),
        ] : [];
        const contactIdentities: DocumentSnapshot[] = []; for (const reference of contactIdentityRefs) contactIdentities.push(await transaction.get(reference));
        const inbound = conversation.collection("messages").doc(input.externalMessageId);
        transaction.set(inbound, { role: "Customer", messageType: input.messageType, text: input.text ?? "", structuredReply: input.structuredReply ?? null, timestamp: input.timestamp, externalMessageId: input.externalMessageId });
        result.replies.forEach(reply => transaction.set(conversation.collection("messages").doc(stableId("out", reply.idempotencyKey)), { role: "Bot", ...reply, timestamp: input.timestamp }));
        transaction.set(sessionRef, result.session); transaction.set(conversation, { channel: input.channel, externalAccountId: input.externalAccountId, externalCustomerId: input.externalCustomerId, externalConversationId: input.externalConversationId, latestExternalMessageId: input.externalMessageId, botSessionId: conversationId, status: result.session.state === "NeedsMerchant" ? "NeedsMerchant" : result.session.state === "Completed" ? "Completed" : "Automated", handoffReason: result.session.handoffReason ?? "", lastInboundAt: input.timestamp, lastMessagePreview: (input.text ?? "").slice(0,160), messageCount: FieldValue.increment(1), updatedAt: input.timestamp, createdAt: conversationSnapshot.exists ? conversationSnapshot.get("createdAt") : input.timestamp }, { merge: true });
        if (result.command?.type === "CreateConfirmedOrder") this.createOrder(transaction, base, conversationId, input, result, result.command.snapshot, trackingToken, identityRef, identity!, contactIdentityRefs, contactIdentities);
        if (result.command?.type === "NotifyMerchant") this.notify(transaction, base, stableId("handoff", input.idempotencyKey), "Handoff", conversationId, input.timestamp, result.command.reason);
        transaction.set(receipt, { status: "Processed", externalMessageId: input.externalMessageId, conversationId, result, processedAt: FieldValue.serverTimestamp() });
        return result;
      });
    } catch (error) {
      const detail = error instanceof Error ? error.message.slice(0,500) : "Unknown", batch = this.db.batch();
      batch.set(receipt, { status: "Failed", externalMessageId: input.externalMessageId, conversationId, error: detail, attempts: FieldValue.increment(1), failedAt: FieldValue.serverTimestamp() }, { merge: true });
      batch.set(base.collection("botSessions").doc(conversationId), { state: "Failed", handoffReason: "SystemFailure", updatedAt: FieldValue.serverTimestamp() }, { merge: true });
      batch.set(base.collection("conversations").doc(conversationId), { status: "Failed", handoffReason: "SystemFailure", updatedAt: Date.now() }, { merge: true });
      batch.set(base.collection("notifications").doc(stableId("failure", input.idempotencyKey)), { type: "BotFailure", conversationId, detail, read: false, createdAt: Date.now() }); await batch.commit(); throw error;
    }
  }
  private createOrder(transaction: Transaction, base: DocumentReference, conversationId: string, input: NormalizedInboundMessage, result: EngineResult, snapshot: import("./domain").PriceSnapshot, trackingToken: string, identityRef: DocumentReference, identity: DocumentSnapshot, contactRefs: DocumentReference[], contacts: DocumentSnapshot[]): void {
    const orderId = stableId("order", input.idempotencyKey), intentId = stableId("intent", input.idempotencyKey);
    const candidateIds = new Set<string>([...(identity.exists ? [identity.get("customerId") as string] : []), ...contacts.filter(doc=>doc.exists).map(doc=>doc.get("customerId") as string)]); if (candidateIds.size > 1) throw new Error("ambiguous customer identity");
    const existingCustomerId = [...candidateIds][0]; const customerRef = existingCustomerId ? base.collection("customers").doc(existingCustomerId) : base.collection("customers").doc(stableId("customer", `${input.channel}:${input.externalCustomerId}`));
    if (!existingCustomerId) transaction.set(customerRef, { id: customerRef.id, name: result.session.customerName, email: result.session.email ?? "", phone: result.session.phone ?? "", createdAt: input.timestamp });
    if (!identity.exists) transaction.set(identityRef, { type: "Platform", channel: input.channel, externalCustomerId: input.externalCustomerId, customerId: customerRef.id, createdAt: input.timestamp });
    contactRefs.forEach((reference,index) => { if (!contacts[index].exists) transaction.set(reference, { type: reference.id.startsWith("email_") ? "Email" : "VerifiedPhone", customerId: customerRef.id, createdAt: input.timestamp }); });
    const orderRef = base.collection("orders").doc(orderId);
    transaction.set(orderRef, { id: "", title: snapshot.itemName, customerId: customerRef.id, customerName: result.session.customerName, amountCents: snapshot.totalCents, notes: result.session.fulfillmentDetails ?? "", trackingUrl: "", trackingToken, status: "Pending", paymentStatus: "Unpaid", paidCents: 0, paymentLedgerInitialized: true, dueAt: 0, createdAt: input.timestamp, updatedAt: input.timestamp, creationSource: "Bot", sourceChannel: input.channel, conversationId, botSessionId: conversationId, paymentIntentId: intentId, externalConfirmationMessageId: input.externalMessageId, automationStatus: "Completed", handoffReason: "", catalogSnapshot: snapshot, paymentChoice: result.session.paymentChoice });
    transaction.set(base.collection("paymentIntents").doc(intentId), { orderId, conversationId, status: result.session.paymentChoice === "PaymentLink" ? "PaymentLinkRequested" : "PaymentMethodSelected", requestedAmountCents: snapshot.depositCents, currencyCode: snapshot.currencyCode, createdAt: input.timestamp, updatedAt: input.timestamp });
    transaction.set(this.db.collection("trackingOwners").doc(trackingToken), { ownerId: input.merchantId }); transaction.set(this.db.collection("publicTracking").doc(trackingToken), { businessName: "", orderTitle: snapshot.itemName, status: "Pending", dueAt: 0, updatedAt: input.timestamp });
    result.session = { ...result.session, state: result.session.paymentChoice === "PaymentLink" ? "AwaitingPayment" : "Completed", orderId, paymentIntentId: intentId };
    transaction.set(sessionRef(base, conversationId), result.session); transaction.update(base.collection("conversations").doc(conversationId), { status: "Completed", relatedOrderId: orderId });
    this.notify(transaction, base, stableId("notification", input.idempotencyKey), "NewConfirmedBotOrder", conversationId, input.timestamp, orderId);
  }
  async confirmTrustedPayment(merchantId: string, orderId: string, amountCents: number, verificationId: string, auditActor: string): Promise<string> {
    if (!Number.isSafeInteger(amountCents) || amountCents <= 0 || !verificationId || !auditActor) throw new Error("invalid trusted payment confirmation");
    const base = this.db.doc(`users/${merchantId}`), paymentId = stableId("payment", verificationId), audit = base.collection("paymentVerifications").doc(stableId("verification", verificationId));
    return this.db.runTransaction(async transaction => {
      const prior = await transaction.get(audit); if (prior.exists) return prior.get("paymentId") as string;
      const order = base.collection("orders").doc(orderId), orderSnapshot = await transaction.get(order); if (!orderSnapshot.exists) throw new Error("order not found");
      const paid = (orderSnapshot.get("paidCents") as number ?? 0) + amountCents, total = orderSnapshot.get("amountCents") as number; if (!Number.isSafeInteger(paid)) throw new Error("payment overflow");
      transaction.set(order.collection("payments").doc(paymentId), { amountCents, paidAt: Date.now(), paymentMethod: "Other", note: "Trusted verification", verificationId, auditActor });
      transaction.update(order, { paidCents: paid, paymentStatus: paid >= total ? "Paid" : "PartiallyPaid", updatedAt: Date.now() });
      const intentId = orderSnapshot.get("paymentIntentId") as string | undefined; if (intentId) transaction.update(base.collection("paymentIntents").doc(intentId), { status: "Confirmed", updatedAt: Date.now(), verificationId });
      transaction.set(audit, { orderId, paymentId, verificationId, auditActor, createdAt: FieldValue.serverTimestamp() }); return paymentId;
    });
  }
  async transitionHandoff(merchantId: string, conversationId: string, action: "handle" | "resolve" | "resume", auditActor: string): Promise<void> {
    if (!auditActor) throw new Error("audit actor required"); const base = this.db.doc(`users/${merchantId}`), session = base.collection("botSessions").doc(conversationId), conversation = base.collection("conversations").doc(conversationId);
    await this.db.runTransaction(async transaction => {
      const snapshot = await transaction.get(session); if (!snapshot.exists) throw new Error("session not found"); const current = snapshot.get("state") as string;
      if (action === "handle" && current !== "NeedsMerchant" || action !== "handle" && !["NeedsMerchant","MerchantHandling"].includes(current)) throw new Error("invalid handoff transition");
      const state = action === "handle" ? "MerchantHandling" : action === "resolve" ? "Completed" : "SelectingCatalogItem";
      transaction.update(session, { state, ...(action === "resume" ? { handoffReason: "" } : {}), version: FieldValue.increment(1), merchantActionAt: FieldValue.serverTimestamp(), merchantActionBy: auditActor });
      transaction.update(conversation, { status: state === "Completed" ? "Completed" : state === "SelectingCatalogItem" ? "Automated" : "MerchantHandling", ...(action === "resume" ? { handoffReason: "" } : {}), updatedAt: Date.now() });
    });
  }
  private notify(transaction: Transaction, base: DocumentReference, id: string, type: string, conversationId: string, createdAt: number, detail: string): void { transaction.set(base.collection("notifications").doc(id), { type, conversationId, detail, read: false, createdAt }); }
}
function sessionRef(base: DocumentReference, id: string) { return base.collection("botSessions").doc(id); }
