import { createHash } from "node:crypto";
import { advanceConversation, newSession } from "./engine";
import { BotSession, CatalogItem, EngineResult, NormalizedInboundMessage, NormalizedOutboundMessage, PaymentIntentStatus, PriceSnapshot } from "./domain";

export interface StoredCustomer { id: string; name: string; phone?: string; email?: string; identities: string[]; }
export interface StoredOrder { id: string; customerId: string; sourceMessageId: string; snapshot: PriceSnapshot; paymentChoice: string; }
export interface StoredPaymentIntent { id: string; orderId: string; status: PaymentIntentStatus; requestedAmountCents: number; }
export interface StoredPayment { id: string; orderId: string; amountCents: number; verificationId: string; auditSource: string; }
export interface TranscriptEntry { id: string; role: "Customer" | "Bot" | "Merchant" | "System"; text: string; timestamp: number; }

/** Deterministic local simulator store. Production idempotency is implemented by FirestoreEngineProcessor. */
export class InMemoryEngineStore {
  readonly sessions = new Map<string, BotSession>(); readonly receipts = new Map<string, EngineResult>();
  readonly customers = new Map<string, StoredCustomer>(); readonly orders = new Map<string, StoredOrder>();
  readonly paymentIntents = new Map<string, StoredPaymentIntent>(); readonly payments = new Map<string, StoredPayment>();
  readonly transcripts = new Map<string, TranscriptEntry[]>(); readonly notifications: Array<{ type: string; conversationId: string }> = [];
  constructor(readonly catalog: CatalogItem[], readonly defaultLanguage: "en" | "ar" = "en") {}
  async deliver(input: NormalizedInboundMessage): Promise<EngineResult> {
    const duplicate = this.receipts.get(input.idempotencyKey); if (duplicate) return structuredClone(duplicate);
    const conversationId = `${input.channel}:${input.externalConversationId}`;
    const session = this.sessions.get(conversationId) ?? newSession(conversationId, input.timestamp, this.defaultLanguage);
    try {
      const result = advanceConversation(structuredClone(session), input, this.catalog);
      this.transcript(conversationId, { id: input.externalMessageId, role: "Customer", text: input.text ?? input.structuredReply?.title ?? input.structuredReply?.id ?? `[${input.messageType}]`, timestamp: input.timestamp });
      result.replies.forEach((reply, index) => this.transcript(conversationId, { id: `${input.externalMessageId}:reply:${index}`, role: "Bot", text: reply.text, timestamp: input.timestamp }));
      if (result.command?.type === "CreateConfirmedOrder") this.createConfirmedRecords(input, result, result.command.snapshot, conversationId);
      if (result.command?.type === "NotifyMerchant") this.notifications.push({ type: "Handoff", conversationId });
      this.sessions.set(conversationId, result.session); this.receipts.set(input.idempotencyKey, structuredClone(result)); return result;
    } catch (error) {
      const failed: EngineResult = { session: { ...session, state: "Failed", handoffReason: "SystemFailure" }, replies: [], command: { type: "NotifyMerchant", reason: "SystemFailure" } };
      this.receipts.set(input.idempotencyKey, failed); this.notifications.push({ type: "BotFailure", conversationId }); throw error;
    }
  }
  confirmTrustedPayment(orderId: string, amountCents: number, verificationId: string): StoredPayment {
    const existing = [...this.payments.values()].find(payment => payment.verificationId === verificationId); if (existing) return existing;
    if (!this.orders.has(orderId) || !Number.isSafeInteger(amountCents) || amountCents <= 0) throw new Error("invalid_verified_payment");
    const payment = { id: stableId("payment", verificationId), orderId, amountCents, verificationId, auditSource: "TrustedProviderOrMerchant" };
    this.payments.set(payment.id, payment); const intent = [...this.paymentIntents.values()].find(candidate => candidate.orderId === orderId); if (intent) intent.status = "Confirmed"; return payment;
  }
  transitionHandoff(conversationId: string, action: "handle" | "resolve" | "resume"): BotSession {
    const session = this.sessions.get(conversationId); if (!session) throw new Error("session not found");
    if (action === "handle" && session.state !== "NeedsMerchant") throw new Error("invalid handoff transition");
    if ((action === "resolve" || action === "resume") && !["NeedsMerchant","MerchantHandling"].includes(session.state)) throw new Error("invalid handoff transition");
    const state = action === "handle" ? "MerchantHandling" : action === "resolve" ? "Completed" : "SelectingCatalogItem";
    const updated = { ...session, state: state as BotSession["state"], handoffReason: action === "resume" ? undefined : session.handoffReason, version: session.version + 1 };
    this.sessions.set(conversationId, updated); return updated;
  }
  private createConfirmedRecords(input: NormalizedInboundMessage, result: EngineResult, snapshot: PriceSnapshot, conversationId: string): void {
    const orderId = stableId("order", input.idempotencyKey); if (this.orders.has(orderId)) return;
    const identity = `${input.channel}:${input.externalCustomerId}`;
    let customer = [...this.customers.values()].find(candidate => candidate.identities.includes(identity));
    const phone = result.session.phone?.replace(/\D/g, ""); const email = result.session.email?.trim().toLowerCase();
    const verifiedPhone = typeof input.providerDelivery?.verifiedPhone === "string" ? input.providerDelivery.verifiedPhone.replace(/\D/g, "") : undefined;
    if (!customer && verifiedPhone) customer = [...this.customers.values()].find(candidate => candidate.phone?.replace(/\D/g, "") === verifiedPhone);
    if (!customer && email) customer = [...this.customers.values()].find(candidate => candidate.email?.toLowerCase() === email);
    if (!customer) { customer = { id: stableId("customer", identity), name: result.session.customerName!, phone, email, identities: [identity] }; this.customers.set(customer.id, customer); }
    else if (!customer.identities.includes(identity)) customer.identities.push(identity);
    this.orders.set(orderId, { id: orderId, customerId: customer.id, sourceMessageId: input.externalMessageId, snapshot: structuredClone(snapshot), paymentChoice: result.session.paymentChoice! });
    const intentId = stableId("intent", input.idempotencyKey); this.paymentIntents.set(intentId, { id: intentId, orderId, status: result.session.paymentChoice === "PaymentLink" ? "PaymentLinkRequested" : "PaymentMethodSelected", requestedAmountCents: snapshot.depositCents });
    result.session = { ...result.session, state: result.session.paymentChoice === "PaymentLink" ? "AwaitingPayment" : "Completed", orderId, paymentIntentId: intentId };
    this.notifications.push({ type: "NewConfirmedBotOrder", conversationId });
  }
  private transcript(id: string, entry: TranscriptEntry): void { const entries = this.transcripts.get(id) ?? []; if (!entries.some(e => e.id === entry.id)) entries.push(entry); this.transcripts.set(id, entries); }
}
export function stableId(prefix: string, value: string): string { return `${prefix}_${createHash("sha256").update(value).digest("hex").slice(0, 24)}`; }
