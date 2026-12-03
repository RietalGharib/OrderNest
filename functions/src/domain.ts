export type Channel = "WhatsApp" | "Instagram" | "Messenger" | "Simulator";
export type Language = "en" | "ar";
export type MessageType = "Text" | "StructuredReply" | "Image" | "Document" | "Audio" | "Video" | "Location" | "Unknown";
export type ConversationStatus = "Automated" | "AwaitingCustomer" | "AwaitingConfirmation" | "NeedsMerchant" | "MerchantHandling" | "Completed" | "Abandoned" | "Failed";
export type BotState = "Started" | "DiscoveringIntent" | "SelectingCatalogItem" | "CollectingQuantity" | "CollectingRequiredOptions" | "CollectingOptionalOptions" | "CollectingCustomerDetails" | "CollectingFulfillmentDetails" | "SelectingPaymentMethod" | "ReviewingOrder" | "AwaitingConfirmation" | "CreatingOrder" | "AwaitingPayment" | "Completed" | "NeedsMerchant" | "MerchantHandling" | "Cancelled" | "Expired" | "Failed";
export type PaymentIntentStatus = "NotStarted" | "PaymentMethodSelected" | "PaymentLinkRequested" | "PaymentLinkSent" | "AwaitingPayment" | "ReceiptSubmitted" | "AwaitingVerification" | "Confirmed" | "Failed" | "Cancelled";
export type HandoffReason = "CustomerRequestedPerson" | "NoCatalogMatch" | "UnsupportedCustomization" | "PricingUncertainty" | "AvailabilityUncertainty" | "PaymentProblem" | "UnsupportedContent" | "RepeatedMisunderstanding" | "MerchantReviewItem" | "SystemFailure" | "Other";
export type PaymentChoice = "CashLater" | "CashOnFulfillment" | "PaymentLink" | "BankTransfer" | "DigitalWallet";
export type OutboundKind = "Text" | "Choices" | "ConfirmationSummary" | "HandoffAcknowledgement" | "PaymentLinkPlaceholder" | "UnsupportedContent";
export interface MediaMetadata { mimeType?: string; fileName?: string; providerMediaId?: string; sizeBytes?: number; }
export interface NormalizedInboundMessage {
  merchantId: string; channel: Channel; externalAccountId: string; externalCustomerId: string;
  externalConversationId: string; externalMessageId: string; replyToMessageId?: string;
  customerDisplayName?: string; timestamp: number; messageType: MessageType; text?: string;
  structuredReply?: { id: string; title?: string; payload?: Readonly<Record<string, string>> };
  media?: MediaMetadata; providerDelivery?: Readonly<Record<string, string | number | boolean>>; idempotencyKey: string;
}
export type IncomingEnvelope = NormalizedInboundMessage;
export interface NormalizedOutboundMessage {
  idempotencyKey: string; kind: OutboundKind; language: Language; text: string;
  choices?: ReadonlyArray<{ id: string; title: string }>; replyToMessageId?: string;
}
export interface ChannelAdapter {
  verifyWebhook(headers: Readonly<Record<string, string>>, rawBody: Buffer): Promise<boolean>;
  normalizeWebhook(rawBody: Buffer, merchantId: string): Promise<NormalizedInboundMessage[]>;
  send(externalAccountId: string, externalCustomerId: string, message: NormalizedOutboundMessage): Promise<{ externalMessageId: string }>;
}
export interface ChannelRoute { ownerId: string; channel: Channel; externalAccountId: string; enabled: boolean; }
export interface DepositRule { type: "None" | "Fixed" | "Percentage"; value: number; }
export interface CatalogChoice { key: string; englishLabel: string; arabicLabel: string; priceAdjustmentCents: number; sortOrder: number; }
export interface CatalogOptionGroup {
  key: string; englishLabel: string; arabicLabel: string; type: "SingleSelect" | "MultiSelect" | "FreeText" | "Number" | "Date";
  required: boolean; choices: CatalogChoice[]; minimumSelections: number; maximumSelections?: number;
  maximumTextLength?: number; requiresMerchantReview: boolean; sortOrder: number;
}
export interface CatalogItem {
  id: string; active: boolean; englishName: string; arabicName: string; englishDescription: string; arabicDescription: string; aliases?: string[];
  basePriceCents: number; currencyCode: string; preparationDays?: number; minimumQuantity: number; maximumQuantity?: number;
  depositRule: DepositRule; alwaysRequiresApproval: boolean; optionGroups: CatalogOptionGroup[]; sortOrder: number;
}
export interface PriceSnapshot {
  catalogItemId: string; itemName: string; quantity: number; baseUnitPriceCents: number;
  selectedOptions: Readonly<Record<string, string[]>>; optionAdjustmentPerUnitCents: number;
  totalCents: number; depositCents: number; remainingCents: number; currencyCode: string;
}
export interface BotSession {
  id: string; state: BotState; language: Language; explicitLanguage: boolean; selectedItemId?: string; quantity?: number;
  optionAnswers: Record<string, string[]>; currentOptionKey?: string; customerName?: string; phone?: string; email?: string;
  fulfillmentDetails?: string; paymentChoice?: PaymentChoice; priceSnapshot?: PriceSnapshot; failedMatchAttempts: number;
  invalidInputAttempts: number; handoffReason?: HandoffReason; confirmedAt?: number; orderId?: string; paymentIntentId?: string;
  lastProcessedAt: number; expiresAt: number; version: number;
}
export interface EngineResult {
  session: BotSession; replies: NormalizedOutboundMessage[];
  command?: { type: "CreateConfirmedOrder"; snapshot: PriceSnapshot } | { type: "NotifyMerchant"; reason: HandoffReason };
}
export interface CatalogSelection { itemId: string; quantity: number; selectedChoiceKeys: ReadonlyArray<string>; }
export interface PriceQuote { subtotalCents: number; depositCents: number; currencyCode: string; requiresMerchantApproval: boolean; }
export function routeDocumentId(channel: Channel, externalAccountId: string): string {
  if (!externalAccountId.trim()) throw new Error("externalAccountId is required");
  return `${channel.toLowerCase()}_${externalAccountId.replace(/[^a-zA-Z0-9_-]/g, "_")}`;
}
export function conversationDocumentId(channel: Channel, externalConversationId: string): string {
  if (!externalConversationId.trim()) throw new Error("externalConversationId is required");
  return `${channel.toLowerCase()}_${externalConversationId.replace(/[^a-zA-Z0-9_-]/g, "_")}`;
}
export function calculateDeposit(totalCents: number, type: DepositRule["type"], value: number): number {
  assertMoney(totalCents); assertMoney(value);
  if (type === "None") return 0;
  if (type === "Fixed") return Math.min(value, totalCents);
  if (value > 10000) throw new Error("Invalid percentage");
  return checkedRoundDivide(checkedMultiply(totalCents, value), 10000);
}
export function checkedAdd(a: number, b: number): number { const value = a + b; assertMoney(value, true); return value; }
export function checkedMultiply(a: number, b: number): number { const value = a * b; assertMoney(value, true); return value; }
function checkedRoundDivide(value: number, divisor: number): number { const result = Math.round(value / divisor); assertMoney(result); return result; }
export function assertMoney(value: number, allowNegative = false): void {
  if (!Number.isSafeInteger(value) || (!allowNegative && value < 0)) throw new Error("Invalid money");
}
