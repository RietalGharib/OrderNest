import { BotSession, CatalogItem, EngineResult, HandoffReason, Language, NormalizedInboundMessage, NormalizedOutboundMessage, PaymentChoice } from "./domain";
import { calculatePrice, matchCatalog, normalize, validateOptionAnswer } from "./catalog";
import { copy, menu, optionPrompt, summary } from "./copy";

const SESSION_TTL = 24 * 60 * 60 * 1000;
export function newSession(id: string, now: number, defaultLanguage: Language = "en"): BotSession {
  return { id, state: "Started", language: defaultLanguage, explicitLanguage: false, optionAnswers: {}, failedMatchAttempts: 0, invalidInputAttempts: 0, lastProcessedAt: 0, expiresAt: now + SESSION_TTL, version: 0 };
}
function out(session: BotSession, input: NormalizedInboundMessage, kind: NormalizedOutboundMessage["kind"], text: string, choices?: NormalizedOutboundMessage["choices"]): NormalizedOutboundMessage {
  return { idempotencyKey: `${input.idempotencyKey}:${session.version + 1}:${kind}`, kind, language: session.language, text, choices, replyToMessageId: input.externalMessageId };
}
function withReply(session: BotSession, input: NormalizedInboundMessage, text: string, kind: NormalizedOutboundMessage["kind"] = "Text", choices?: NormalizedOutboundMessage["choices"]): EngineResult {
  const next = { ...session, lastProcessedAt: input.timestamp, expiresAt: input.timestamp + SESSION_TTL, version: session.version + 1 };
  return { session: next, replies: [out(next, input, kind, text, choices)] };
}
function handoff(session: BotSession, input: NormalizedInboundMessage, reason: HandoffReason): EngineResult {
  const result = withReply({ ...session, state: "NeedsMerchant", handoffReason: reason }, input, copy(session.language).handoff, "HandoffAcknowledgement");
  return { ...result, command: { type: "NotifyMerchant", reason } };
}
function textOf(input: NormalizedInboundMessage): string { return input.structuredReply?.id ?? input.text ?? ""; }
function detectLanguage(value: string): Language | null { if (/\p{Script=Arabic}/u.test(value)) return "ar"; if (/[A-Za-z]/.test(value)) return "en"; return null; }
function isHuman(value: string): boolean { const n = normalize(value); return ["human", "person", "agent", "merchant", "موظف", "شخص", "التاجر", "اكلم حد"].some(x => n.includes(normalize(x))); }
function escalationReason(value: string): HandoffReason | null { const n = normalize(value); if (["refund","payment problem","charged twice","مشكله دفع","استرجاع"].some(v=>n.includes(normalize(v)))) return "PaymentProblem"; if (["custom design","special customization","تصميم خاص","تخصيص"].some(v=>n.includes(normalize(v)))) return "UnsupportedCustomization"; if (["is it available","availability","متاح","توافر"].some(v=>n.includes(normalize(v)))) return "AvailabilityUncertainty"; return null; }
function isCancel(value: string): boolean { const n = normalize(value); return ["cancel", "الغاء", "إلغاء"].some(x => n === normalize(x)); }
function isConfirm(input: NormalizedInboundMessage): boolean { const n = normalize(textOf(input)); return input.structuredReply?.id === "confirm" || ["confirm", "yes confirm", "تاكيد", "تأكيد", "اكد"].some(x => n === normalize(x)); }
function nextOption(item: CatalogItem, session: BotSession): string | undefined { return item.optionGroups.sort((a,b)=>a.sortOrder-b.sortOrder).find(group => !(group.key in session.optionAnswers))?.key; }
function paymentChoice(value: string): PaymentChoice | null {
  const n = normalize(value); if (n.includes("pickup") || n.includes("delivery") || n.includes("استلام")) return "CashOnFulfillment";
  if (n.includes("cash") || n.includes("نقد")) return "CashLater"; if (n.includes("link") || n.includes("رابط")) return "PaymentLink";
  if (n.includes("bank") || n.includes("تحويل")) return "BankTransfer"; if (n.includes("wallet") || n.includes("محفظ")) return "DigitalWallet"; return null;
}

export function advanceConversation(session: BotSession, input: NormalizedInboundMessage, catalog: CatalogItem[]): EngineResult {
  if (input.timestamp < session.lastProcessedAt) return { session, replies: [] };
  if (session.expiresAt < input.timestamp && !["Completed","Cancelled","NeedsMerchant","MerchantHandling"].includes(session.state)) return withReply({ ...session, state: "Expired" }, input, session.language === "ar" ? "انتهت الجلسة. ابدأ طلباً جديداً." : "This session expired. Start a new order.");
  if (["NeedsMerchant","MerchantHandling","Completed","Cancelled","Expired"].includes(session.state)) return { session, replies: [] };
  const raw = textOf(input).trim();
  if (input.messageType !== "Text" && input.messageType !== "StructuredReply") return handoff(session, input, "UnsupportedContent");
  if (isHuman(raw)) return handoff(session, input, "CustomerRequestedPerson");
  const unsafeRequest = escalationReason(raw); if (unsafeRequest) return handoff(session, input, unsafeRequest);
  if (isCancel(raw)) return withReply({ ...session, state: "Cancelled" }, input, copy(session.language).cancelled);
  if (["english", "انجليزي", "الانجليزية"].some(v => normalize(raw) === normalize(v))) return withReply({ ...session, language: "en", explicitLanguage: true }, input, copy("en").switched);
  if (["arabic", "عربي", "العربية"].some(v => normalize(raw) === normalize(v))) return withReply({ ...session, language: "ar", explicitLanguage: true }, input, copy("ar").switched);
  if (!session.explicitLanguage) session = { ...session, language: detectLanguage(raw) ?? session.language };
  const available = catalog.filter(item => item.active);
  if (!available.length) return handoff(session, input, "NoCatalogMatch");

  if (session.state === "Started" || session.state === "DiscoveringIntent" || session.state === "SelectingCatalogItem") {
    const matches = matchCatalog(raw, available);
    if (matches.length === 1) return withReply({ ...session, state: "CollectingQuantity", selectedItemId: matches[0].id, failedMatchAttempts: 0 }, input, copy(session.language).quantity);
    const attempts = session.failedMatchAttempts + 1;
    if (attempts >= 3) return handoff({ ...session, failedMatchAttempts: attempts }, input, "NoCatalogMatch");
    const choices = matches.length > 1 ? matches : available.slice(0, 5);
    return withReply({ ...session, state: "SelectingCatalogItem", failedMatchAttempts: attempts }, input, `${copy(session.language).welcome}\n${menu(choices, session.language)}`, "Choices", choices.map(item => ({ id: item.id, title: session.language === "ar" ? item.arabicName || item.englishName : item.englishName || item.arabicName })));
  }
  const item = available.find(candidate => candidate.id === session.selectedItemId);
  if (!item) return handoff(session, input, "NoCatalogMatch");
  if (session.state === "CollectingQuantity") {
    const quantity = Number(raw); if (!Number.isInteger(quantity) || quantity < item.minimumQuantity || item.maximumQuantity != null && quantity > item.maximumQuantity) return withReply({ ...session, invalidInputAttempts: session.invalidInputAttempts + 1 }, input, copy(session.language).invalid);
    const pending = nextOption(item, session); if (pending) return withReply({ ...session, quantity, state: item.optionGroups.find(g=>g.key===pending)!.required ? "CollectingRequiredOptions" : "CollectingOptionalOptions", currentOptionKey: pending }, input, optionPrompt(item, pending, session.language));
    return withReply({ ...session, quantity, state: "CollectingCustomerDetails" }, input, copy(session.language).name);
  }
  if (session.state === "CollectingRequiredOptions" || session.state === "CollectingOptionalOptions") {
    const key = session.currentOptionKey!; const group = item.optionGroups.find(g => g.key === key)!;
    const answer = !group.required && normalize(raw) === "skip" ? [] : validateOptionAnswer(item, key, raw);
    if (!answer) return withReply({ ...session, invalidInputAttempts: session.invalidInputAttempts + 1 }, input, copy(session.language).invalid);
    const updated = { ...session, optionAnswers: { ...session.optionAnswers, [key]: answer }, currentOptionKey: undefined };
    if (group.requiresMerchantReview) return handoff(updated, input, "MerchantReviewItem");
    const pending = nextOption(item, updated); if (pending) return withReply({ ...updated, state: item.optionGroups.find(g=>g.key===pending)!.required ? "CollectingRequiredOptions" : "CollectingOptionalOptions", currentOptionKey: pending }, input, optionPrompt(item, pending, session.language));
    return withReply({ ...updated, state: "CollectingCustomerDetails" }, input, copy(session.language).name);
  }
  if (session.state === "CollectingCustomerDetails") {
    const [name, phone, email] = raw.split("|").map(v=>v.trim()); if (!name) return withReply(session, input, copy(session.language).invalid);
    return withReply({ ...session, customerName: name, phone: phone || undefined, email: email || undefined, state: "CollectingFulfillmentDetails" }, input, copy(session.language).fulfillment);
  }
  if (session.state === "CollectingFulfillmentDetails") {
    if (raw.length < 2) return withReply(session, input, copy(session.language).invalid);
    return withReply({ ...session, fulfillmentDetails: raw, state: "SelectingPaymentMethod" }, input, copy(session.language).payment, "Choices", ["CashLater","CashOnFulfillment","PaymentLink","BankTransfer","DigitalWallet"].map(id=>({id,title:id})));
  }
  if (session.state === "SelectingPaymentMethod") {
    const payment = paymentChoice(raw); if (!payment) return withReply(session, input, copy(session.language).invalid);
    try {
      const price = calculatePrice(item, session.quantity!, session.optionAnswers, session.language);
      if (item.alwaysRequiresApproval) return handoff({ ...session, paymentChoice: payment, priceSnapshot: price }, input, "MerchantReviewItem");
      const next = { ...session, paymentChoice: payment, priceSnapshot: price, state: "AwaitingConfirmation" as const };
      return withReply(next, input, `${summary(price, session.customerName!, session.fulfillmentDetails!, payment, session.language)}\n\n${copy(session.language).confirm}`, "ConfirmationSummary", [{id:"confirm",title:session.language==="ar"?"تأكيد":"Confirm"},{id:"edit",title:session.language==="ar"?"تعديل":"Edit"},{id:"cancel",title:session.language==="ar"?"إلغاء":"Cancel"}]);
    } catch { return handoff(session, input, "PricingUncertainty"); }
  }
  if (session.state === "AwaitingConfirmation") {
    if (normalize(raw) === normalize("edit") || normalize(raw) === normalize("تعديل")) return withReply({ ...session, state: "SelectingCatalogItem", selectedItemId: undefined, quantity: undefined, optionAnswers: {}, priceSnapshot: undefined }, input, `${copy(session.language).welcome}\n${menu(available, session.language)}`);
    if (!isConfirm(input)) return withReply(session, input, copy(session.language).confirm);
    const next = { ...session, state: "CreatingOrder" as const, confirmedAt: input.timestamp };
    const result = withReply(next, input, copy(session.language).completed);
    return { ...result, command: { type: "CreateConfirmedOrder", snapshot: session.priceSnapshot! } };
  }
  return handoff(session, input, "SystemFailure");
}
