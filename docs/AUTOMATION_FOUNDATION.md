# OrderNest conversational ordering foundation

This sprint adds architecture only. It does **not** connect to Meta, expose a webhook, send messages, create bot orders, or process real payments.

## Ownership and routing

Merchant data remains beneath `users/{uid}`. Public channel identifiers are resolved by a server-only `channelRouting/{channel}_{externalAccountId}` record containing an owner ID and enabled flag. Firestore rules deny all client access to this collection. Future webhook handlers must verify provider signatures before routing, and must never accept a user ID from an inbound payload.

Provider access tokens, webhook secrets, app secrets, and payment credentials must be stored in Google Cloud Secret Manager and bound only to the relevant function. They must never be placed in Android resources, Firestore, source control, or channel-routing documents.

## Merchant-owned data

- `users/{uid}/catalogItems/{itemId}`: bilingual product/service definition, integer minor-unit base price, preparation time, quantity limits, deposit rule, approval flag, and option groups. The Android client may manage these records.
- `users/{uid}/conversations/{conversationId}` and `messages/{messageId}`: normalized channel metadata and a minimal transcript. Merchant clients may read but cannot write.
- `users/{uid}/botSessions/{sessionId}`: future server-owned conversational state. Merchant clients may read but cannot write.
- `users/{uid}/paymentIntents/{intentId}`: server-owned payment coordination state. This is deliberately separate from confirmed ledger payments at `orders/{orderId}/payments`. A payment intent never counts as collected money.

Bot-created orders use the existing private order model with `creationSource=Bot`, channel/conversation/session references, automation status, and handoff reason. Existing records safely default to `Manual`; message imports use `MessageImport`. Client rules allow only Manual and MessageImport creation, so Bot attribution is server-authoritative.

## Adapter boundary

`ChannelAdapter` defines webhook verification, normalization, and outbound text. `IncomingEnvelope` is provider-neutral. The foundation’s `recordInboundEnvelope` performs idempotent message storage after server-only routing, but is intentionally not exported as an HTTP function. Future WhatsApp, Instagram, and Messenger adapters should each verify authenticity, normalize into this envelope, enforce platform service windows, and then invoke common orchestration.

## Handoff and payment safety

Conversation states explicitly distinguish automation, customer waiting, confirmation, merchant handoff, completion, abandonment, and failure. Uncertain catalog matches, pricing, availability, unsupported customization, payment problems, or repeated misunderstanding should move to `NeedsMerchant`; automation must not guess.

Payment intent states coordinate method selection, link requests, receipt review, and confirmation. Only a verified provider result or explicit merchant confirmation may create an actual payment ledger transaction.

## Retention and privacy plan

Store the smallest useful message payload and redact credentials or highly sensitive content before persistence. A future scheduled retention job should delete message bodies after a merchant-configurable period (recommended default: 90 days), while retaining minimal operational metadata and order links only where legally necessary. Provide merchant controls to delete/export conversation data and document channel-provider retention separately. No cleanup job is enabled in this sprint.

## Future multi-user workspaces

Keep the current `/users/{uid}` paths until workspace collaboration is implemented. A future migration can introduce `workspaces/{workspaceId}` and membership/role documents, then copy owner data with an idempotent migration and temporarily support both paths. Channel routing should then resolve to `workspaceId`, not to a client-supplied identity. Do not partially mix the two ownership models.

## Deployment prerequisites (future sprint)

1. Configure Firebase Functions and Secret Manager in the intended project.
2. Register and verify each Meta app/channel and webhook.
3. Store per-channel credentials as secrets and create server-only routing records.
4. Add signed webhook endpoints, replay protection, rate limits, App Check where applicable, monitoring, and dead-letter handling.
5. Run Firestore rules/emulator tests and a staging end-to-end test before any production deployment.

Nothing in this document or sprint deploys production infrastructure.
