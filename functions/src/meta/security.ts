import { createHmac, timingSafeEqual } from "node:crypto";
export const DEFAULT_MAX_WEBHOOK_BYTES = 1_000_000;
export function verifyMetaSignature(rawBody: Buffer, signatureHeader: string | undefined, appSecret: string): boolean {
  if (!signatureHeader?.startsWith("sha256=") || !appSecret) return false;
  const supplied = Buffer.from(signatureHeader.slice(7), "hex"), expected = createHmac("sha256",appSecret).update(rawBody).digest();
  return supplied.length === expected.length && timingSafeEqual(supplied,expected);
}
export function verifyChallenge(query: Record<string,string|undefined>, verifyToken: string): string | null {
  return query["hub.mode"] === "subscribe" && query["hub.verify_token"] === verifyToken && query["hub.challenge"] ? query["hub.challenge"]! : null;
}
export function parseSafeJson(rawBody: Buffer, maximumBytes = DEFAULT_MAX_WEBHOOK_BYTES): unknown {
  if (rawBody.length === 0 || rawBody.length > maximumBytes) throw new Error(rawBody.length > maximumBytes ? "payload_too_large" : "empty_payload");
  try { return JSON.parse(rawBody.toString("utf8")); } catch { throw new Error("malformed_json"); }
}
export function safeCorrelationId(value: string): string { return createHmac("sha256","ordernest-correlation").update(value).digest("hex").slice(0,20); }
