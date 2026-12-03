import { NormalizedInboundMessage } from "./domain";
import { resolveChannelRoute } from "./channelRouting";
import { FirestoreEngineProcessor } from "./firestoreEngine";

/** Called only by a future signature-verifying channel adapter. No public webhook is exported in this phase. */
export async function processRoutedInbound(message: Omit<NormalizedInboundMessage, "merchantId">) {
  const route = await resolveChannelRoute(message.channel, message.externalAccountId);
  if (!route) throw new Error("No enabled channel route");
  return new FirestoreEngineProcessor().process({ ...message, merchantId: route.ownerId });
}
