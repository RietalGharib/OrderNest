import { NormalizedInboundMessage, NormalizedOutboundMessage } from "../domain";
import { MetaAdapter, NormalizationBatch, idempotency, timestamp } from "./adapter";
export class WhatsAppAdapter implements MetaAdapter {
  readonly channel = "WhatsApp" as const;
  normalize(payload: any, merchantId: string): NormalizationBatch {
    const messages: NormalizedInboundMessage[] = [], statuses: NormalizationBatch["statuses"] = []; let unknownEvents=0;
    if (payload?.object !== "whatsapp_business_account" || !Array.isArray(payload.entry)) return {messages,statuses,unknownEvents:1};
    for (const entry of payload.entry) for (const change of entry.changes ?? []) { const value=change.value, account=String(value?.metadata?.phone_number_id ?? entry.id ?? "");
      for (const raw of value?.messages ?? []) { const type=raw.type, interactive=raw.interactive, reply=interactive?.button_reply ?? interactive?.list_reply;
        messages.push({merchantId,channel:this.channel,externalAccountId:account,externalCustomerId:String(raw.from),externalConversationId:String(raw.from),externalMessageId:String(raw.id),replyToMessageId:raw.context?.id,customerDisplayName:value?.contacts?.[0]?.profile?.name,timestamp:timestamp(raw.timestamp),messageType:type==="text"?"Text":reply?"StructuredReply":["image","document","audio","video","location"].includes(type)?(type[0].toUpperCase()+type.slice(1)) as any:"Unknown",text:raw.text?.body,structuredReply:reply?{id:String(reply.id),title:reply.title}:undefined,media:raw[type]?.id?{providerMediaId:String(raw[type].id),mimeType:raw[type].mime_type}:undefined,idempotencyKey:idempotency(this.channel,account,String(raw.id))}); }
      for (const status of value?.statuses ?? []) statuses.push({externalAccountId:account,externalMessageId:String(status.id),status:String(status.status),timestamp:timestamp(status.timestamp),errorCategory:status.errors?.[0]?.code?String(status.errors[0].code):undefined});
      if (!(value?.messages?.length || value?.statuses?.length)) unknownEvents++;
    } return {messages,statuses,unknownEvents};
  }
  outbound(to:string,message:NormalizedOutboundMessage,approvedTemplate?:string):Record<string,unknown>{ if(approvedTemplate) return {messaging_product:"whatsapp",to,type:"template",template:{name:approvedTemplate,language:{code:message.language}}}; if(message.choices?.length) return {messaging_product:"whatsapp",to,type:"interactive",interactive:{type:"button",body:{text:message.text},action:{buttons:message.choices.slice(0,3).map(c=>({type:"reply",reply:{id:c.id,title:c.title}}))}}}; return {messaging_product:"whatsapp",to,type:"text",text:{body:message.text}}; }
  graphPath(account:string){return `/${encodeURIComponent(account)}/messages`;}
}
