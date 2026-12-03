import test from "node:test";
import assert from "node:assert/strict";
import { cakeCatalog } from "./fixtures";
import { InMemoryEngineStore } from "./processor";
import { CatalogItem, NormalizedInboundMessage } from "./domain";
import { calculatePrice, matchCatalog } from "./catalog";

function message(text: string, sequence: number, overrides: Partial<NormalizedInboundMessage> = {}): NormalizedInboundMessage {
  return { merchantId: "merchant", channel: "Simulator", externalAccountId: "local", externalCustomerId: "customer-1", externalConversationId: "conversation-1", externalMessageId: `m${sequence}`, timestamp: 1000 + sequence, messageType: "Text", text, idempotencyKey: `event-${sequence}`, ...overrides };
}
async function send(store: InMemoryEngineStore, texts: string[], start = 1, overrides: Partial<NormalizedInboundMessage> = {}) {
  let result; for (let i=0;i<texts.length;i++) result = await store.deliver(message(texts[i], start+i, overrides)); return result!;
}
const englishFlow = ["cake", "2", "large", "Sarah|+201000000000|sarah@example.com", "Pickup tomorrow", "cash", "confirm"];

test("English standard order creates one order and intent after explicit confirmation", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); const result = await send(store, englishFlow);
  assert.equal(result.session.state, "Completed"); assert.equal(store.orders.size, 1); assert.equal(store.paymentIntents.size, 1); assert.equal(store.payments.size, 0);
  const order = [...store.orders.values()][0]; assert.equal(order.snapshot.totalCents, 30000); assert.equal(order.snapshot.depositCents, 7500);
});
test("Arabic standard order uses Arabic deterministic copy", async () => {
  const store = new InMemoryEngineStore(cakeCatalog, "ar"); const result = await send(store, ["كعكة عيد ميلاد","1","كبير","سارة","استلام غدا","نقد","تأكيد"]);
  assert.equal(result.session.state, "Completed"); assert.equal(result.session.language, "ar"); assert.match(result.replies[0].text, /تم إنشاء/);
});
test("language can switch explicitly", async () => { const store = new InMemoryEngineStore(cakeCatalog); const result = await send(store,["عربي"]); assert.equal(result.session.language,"ar"); assert.equal(result.session.explicitLanguage,true); });
test("catalog matching supports exact alias, numeric menu, and ambiguity", () => {
  const other = { ...cakeCatalog[0], id:"cake2", englishName:"Birthday Cake Deluxe", aliases:[] };
  assert.equal(matchCatalog("كيكة", cakeCatalog)[0].id,"cake"); assert.equal(matchCatalog("1",cakeCatalog)[0].id,"cake"); assert.equal(matchCatalog("birthday",[...cakeCatalog,other]).length,2);
});
test("invalid option and quantity do not corrupt state", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,["cake"]); let result = await send(store,["99"],2); assert.equal(result.session.state,"CollectingQuantity");
  await send(store,["1"],3); result = await send(store,["gigantic"],4); assert.equal(result.session.state,"CollectingRequiredOptions"); assert.deepEqual(result.session.optionAnswers,{});
});
test("price adjustments, quantity and deposit are checked integer arithmetic", () => {
  const price = calculatePrice(cakeCatalog[0],2,{size:["large"]},"en"); assert.deepEqual([price.optionAdjustmentPerUnitCents,price.totalCents,price.depositCents],[5000,30000,7500]);
  assert.throws(()=>calculatePrice(cakeCatalog[0],6,{size:["large"]},"en"));
});
test("edit before confirmation creates no records and restarts selection", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); const result = await send(store,[...englishFlow.slice(0,-1),"edit"]); assert.equal(result.session.state,"SelectingCatalogItem"); assert.equal(store.orders.size,0);
});
test("cancellation and expiry never create orders", async () => {
  const cancelled = new InMemoryEngineStore(cakeCatalog); assert.equal((await send(cancelled,["cancel"])).session.state,"Cancelled");
  const expired = new InMemoryEngineStore(cakeCatalog); await send(expired,["cake"]); const result = await expired.deliver(message("1",2,{timestamp:90_000_000})); assert.equal(result.session.state,"Expired"); assert.equal(expired.orders.size,0);
});
test("human request and repeated mismatch hand off once", async () => {
  const direct = new InMemoryEngineStore(cakeCatalog); assert.equal((await send(direct,["I need a person"])).session.handoffReason,"CustomerRequestedPerson");
  const repeated = new InMemoryEngineStore(cakeCatalog); const result = await send(repeated,["zzz","yyy","xxx"]); assert.equal(result.session.state,"NeedsMerchant"); assert.equal(repeated.notifications.filter(n=>n.type==="Handoff").length,1);
});
test("unsafe customization, availability, and payment disputes hand off deterministically", async () => {
  for (const [text, reason] of [["I need a custom design","UnsupportedCustomization"],["Is it available?","AvailabilityUncertainty"],["I have a payment problem","PaymentProblem"]] as const) {
    const store = new InMemoryEngineStore(cakeCatalog); const result = await send(store,[text]); assert.equal(result.session.handoffReason,reason);
  }
});
test("merchant handoff requires explicit valid transitions", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,["human"]); const id = "Simulator:conversation-1";
  assert.equal(store.transitionHandoff(id,"handle").state,"MerchantHandling"); assert.equal(store.transitionHandoff(id,"resume").state,"SelectingCatalogItem");
  assert.throws(()=>store.transitionHandoff(id,"resolve"));
});
test("merchant approval options force handoff", async () => {
  const approval: CatalogItem = { ...cakeCatalog[0], optionGroups: [{...cakeCatalog[0].optionGroups[0], requiresMerchantReview:true}] };
  const store = new InMemoryEngineStore([approval]); const result = await send(store,["cake","1","large"]); assert.equal(result.session.handoffReason,"MerchantReviewItem"); assert.equal(store.orders.size,0);
});
test("duplicate webhook and confirmation are idempotent", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,englishFlow); const confirmation = message("confirm",7); await store.deliver(confirmation); await store.deliver(confirmation);
  assert.equal(store.orders.size,1); assert.equal(store.paymentIntents.size,1); assert.equal(store.customers.size,1);
});
test("platform identity and verified contacts match but name alone never merges", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,englishFlow);
  await send(store,englishFlow,20,{externalConversationId:"conversation-2",externalCustomerId:"customer-2"}); assert.equal(store.customers.size,1);
  await send(store,["cake","1","small","Sarah|+201000000000","Delivery","cash","confirm"],40,{externalConversationId:"conversation-3",externalCustomerId:"customer-3",providerDelivery:{verifiedPhone:"+201000000000"}}); assert.equal(store.customers.size,1);
  await send(store,["cake","1","small","Sarah","Delivery","cash","confirm"],60,{externalConversationId:"conversation-4",externalCustomerId:"customer-4"}); assert.equal(store.customers.size,2);
});
test("unverified claims and receipts never create payment; trusted verification is idempotent", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,englishFlow); const order = [...store.orders.values()][0]; assert.equal(store.payments.size,0);
  const first = store.confirmTrustedPayment(order.id,7500,"provider-123"); const again = store.confirmTrustedPayment(order.id,7500,"provider-123"); assert.equal(first.id,again.id); assert.equal(store.payments.size,1);
});
test("transcript distinguishes customer and bot and ignores out-of-order messages", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); await send(store,["cake"]); const before = store.sessions.values().next().value!; const result = await store.deliver(message("1",2,{timestamp:before.lastProcessedAt-1}));
  assert.equal(result.replies.length,0); const roles = new Set([...store.transcripts.values()][0].map(entry=>entry.role)); assert.deepEqual(roles,new Set(["Customer","Bot"]));
});
test("unsupported content and unsafe pricing hand off instead of guessing", async () => {
  const media = new InMemoryEngineStore(cakeCatalog); const result = await media.deliver(message("",1,{messageType:"Image"})); assert.equal(result.session.handoffReason,"UnsupportedContent");
  const unsafe = new InMemoryEngineStore([{...cakeCatalog[0],basePriceCents:Number.MAX_SAFE_INTEGER}]); const priced = await send(unsafe,["cake","2","small","A","Pickup","cash"]); assert.equal(priced.session.handoffReason,"PricingUncertainty");
});
test("concurrent duplicate deliveries still create one durable result", async () => {
  const store = new InMemoryEngineStore(cakeCatalog); const same = message("cake",1); const results = await Promise.all([store.deliver(same),store.deliver(same)]); assert.deepEqual(results[0],results[1]); assert.equal(store.receipts.size,1);
});
