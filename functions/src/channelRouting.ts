import { getFirestore } from "firebase-admin/firestore";
import { Channel, ChannelRoute, routeDocumentId } from "./domain";

/** Server-only. Security rules deny all client access to channelRouting. */
export async function resolveChannelRoute(channel: Channel, externalAccountId: string): Promise<ChannelRoute | null> {
  const snapshot = await getFirestore().collection("channelRouting").doc(routeDocumentId(channel, externalAccountId)).get();
  if (!snapshot.exists) return null;
  const data = snapshot.data() as Partial<ChannelRoute>;
  if (!data.enabled || !data.ownerId || data.channel !== channel || data.externalAccountId !== externalAccountId) return null;
  return data as ChannelRoute;
}
