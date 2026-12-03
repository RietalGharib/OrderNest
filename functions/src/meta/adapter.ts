import { Channel, NormalizedInboundMessage, NormalizedOutboundMessage } from "../domain";
export interface ProviderStatus { externalAccountId: string; externalMessageId: string; status: string; timestamp: number; errorCategory?: string; }
export interface NormalizationBatch { messages: NormalizedInboundMessage[]; statuses: ProviderStatus[]; unknownEvents: number; }
export interface MetaAdapter {
  readonly channel: Channel;
  normalize(payload: unknown, merchantId: string): NormalizationBatch;
  outbound(externalCustomerId: string, message: NormalizedOutboundMessage, approvedTemplate?: string): Record<string,unknown>;
  graphPath(externalAccountId: string): string;
}
export function idempotency(channel: Channel, account: string, event: string) { return `${channel}:${account}:${event}`; }
export function timestamp(value: unknown): number { const seconds = Number(value); return Number.isFinite(seconds) ? seconds * 1000 : Date.now(); }
export function textOutbound(recipientKey: string, recipientId: string, message: NormalizedOutboundMessage): Record<string,unknown> {
  const choices = message.choices?.slice(0,3);
  return { [recipientKey]: { id: recipientId }, message: choices?.length ? { text: message.text, quick_replies: choices.map(choice=>({content_type:"text",title:choice.title,payload:choice.id})) } : { text: message.text } };
}
