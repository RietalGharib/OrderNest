import { createInterface } from "node:readline/promises";
import { stdin as input, stdout as output } from "node:process";
import { cakeCatalog } from "./fixtures";
import { InMemoryEngineStore } from "./processor";
import { NormalizedInboundMessage } from "./domain";

export async function runSimulator(): Promise<void> {
  const rl = createInterface({ input, output }); const store = new InMemoryEngineStore(cakeCatalog); let sequence = 0; let last: NormalizedInboundMessage | undefined;
  console.log("OrderNest local simulator. Commands: /duplicate, /state, /handle, /resolve, /resume, /paid <orderId> <cents> <verificationId>, /quit");
  while (true) {
    const line = await rl.question("customer> "); if (line === "/quit") break;
    if (line === "/state") { console.log([...store.sessions.values()][0] ?? "No session"); continue; }
    if (line === "/duplicate" && last) { console.log((await store.deliver(last)).replies); continue; }
    if (["/handle","/resolve","/resume"].includes(line)) { console.log(store.transitionHandoff("Simulator:conversation-1", line.slice(1) as "handle"|"resolve"|"resume")); continue; }
    if (line.startsWith("/paid ")) { const [, orderId, cents, verificationId] = line.split(/\s+/); console.log(store.confirmTrustedPayment(orderId, Number(cents), verificationId)); continue; }
    last = { merchantId: "simulated-merchant", channel: "Simulator", externalAccountId: "local", externalCustomerId: "customer-1", externalConversationId: "conversation-1", externalMessageId: `message-${++sequence}`, timestamp: Date.now() + sequence, messageType: "Text", text: line, idempotencyKey: `sim-${sequence}` };
    const result = await store.deliver(last); result.replies.forEach(reply => console.log(`bot> ${reply.text}`));
  }
  rl.close();
}
if (require.main === module) runSimulator().catch(error => { console.error(error); process.exitCode = 1; });
