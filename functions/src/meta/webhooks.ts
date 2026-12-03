import { onRequest } from "firebase-functions/v2/https";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { defineSecret } from "firebase-functions/params";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { MetaAdapter } from "./adapter";
import { WhatsAppAdapter } from "./whatsapp";
import { InstagramAdapter } from "./instagram";
import { MessengerAdapter } from "./messenger";
import { parseSafeJson, safeCorrelationId, verifyChallenge, verifyMetaSignature } from "./security";
import { resolveChannelRoute } from "../channelRouting";
import { processRoutedInbound } from "../automation";
import { stableId } from "../processor";

const metaAppSecret=defineSecret("META_APP_SECRET"), metaVerifyToken=defineSecret("META_WEBHOOK_VERIFY_TOKEN");
const adapters={whatsapp:new WhatsAppAdapter(),instagram:new InstagramAdapter(),messenger:new MessengerAdapter()} as const;
function endpoint(adapter:MetaAdapter){return onRequest({secrets:[metaAppSecret,metaVerifyToken],timeoutSeconds:30,memory:"256MiB",cors:false},async(req,res)=>{
  if(req.method==="GET"){const challenge=verifyChallenge(req.query as Record<string,string|undefined>,metaVerifyToken.value());if(challenge){res.status(200).type("text/plain").send(challenge);}else res.sendStatus(403);return;}
  if(req.method!=="POST"){res.sendStatus(405);return;} const raw=req.rawBody;
  if(!verifyMetaSignature(raw,req.header("x-hub-signature-256"),metaAppSecret.value())){res.sendStatus(401);return;}
  let payload:unknown;try{payload=parseSafeJson(raw);}catch(error){res.status(error instanceof Error&&error.message==="payload_too_large"?413:400).send();return;}
  const preliminary=adapter.normalize(payload,"pending-route"),db=getFirestore();
  for(const message of preliminary.messages){const route=await resolveChannelRoute(adapter.channel,message.externalAccountId);const correlation=safeCorrelationId(message.idempotencyKey),eventRef=db.collection("providerEvents").doc(stableId("event",message.idempotencyKey));await db.runTransaction(async transaction=>{if((await transaction.get(eventRef)).exists)return;if(!route?.enabled){transaction.create(eventRef,{status:"Rejected",channel:adapter.channel,correlation,errorCategory:"DisconnectedOrUnknownRoute",receivedAt:FieldValue.serverTimestamp()});return;}const routed={...message,merchantId:route.ownerId};transaction.create(eventRef,{status:"Pending",channel:adapter.channel,merchantId:route.ownerId,externalAccountId:message.externalAccountId,idempotencyKey:message.idempotencyKey,correlation,message:routed,attempts:0,receivedAt:FieldValue.serverTimestamp()});});}
  for(const status of preliminary.statuses)await db.collection("providerStatusEvents").doc(stableId("status",`${adapter.channel}:${status.externalMessageId}:${status.status}`)).set({channel:adapter.channel,...status,receivedAt:FieldValue.serverTimestamp()},{merge:true});
  res.sendStatus(200);
});}
export const whatsappWebhook=endpoint(adapters.whatsapp);
export const instagramWebhook=endpoint(adapters.instagram);
export const messengerWebhook=endpoint(adapters.messenger);

export const processProviderEvent=onDocumentCreated({document:"providerEvents/{eventId}",retry:true,timeoutSeconds:120},async event=>{
  const ref=event.data?.ref,data=event.data?.data();if(!ref||!data||data.status!=="Pending")return;
  try{const result=await processRoutedInbound(data.message);await ref.update({status:"Processed",processedAt:FieldValue.serverTimestamp(),replyCount:result.replies.length,engineState:result.session.state});}
  catch(error){const attempts=Number(data.attempts??0)+1,category=error instanceof Error?error.message.slice(0,120):"Unknown";if(attempts>=5){const db=getFirestore();await db.collection("providerDeadLetters").doc(ref.id).set({channel:data.channel,merchantId:data.merchantId,correlation:data.correlation,errorCategory:category,attempts,createdAt:FieldValue.serverTimestamp()});await ref.update({status:"DeadLetter",attempts,errorCategory:category});return;}await ref.update({status:"Retrying",attempts,errorCategory:category});throw error;}
});
