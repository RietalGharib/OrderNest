# Meta business-messaging connector setup

## Current verification status

All three adapters compile and pass local fixture tests. Firestore rules pass the local emulator suite. No Meta developer app, business verification, App Review approval, production token, approved WhatsApp template, public webhook URL, OAuth redirect, or live channel account was available in this workspace. No live connection or delivery has been claimed.

Live connectors are disabled by default. Do not create an enabled `channelRouting` record until the corresponding account, secret, webhook subscription, and permissions are verified in staging.

## Shared Meta application configuration

1. Create a Meta developer app appropriate for business messaging and complete all required business verification.
2. Configure three HTTPS webhook endpoints after deployment: `whatsappWebhook`, `instagramWebhook`, and `messengerWebhook`.
3. Configure the exact HTTPS OAuth redirect URI in the Meta dashboard. Validate OAuth `state`, bind it to the authenticated merchant, expire it quickly, and permit only an exact allow-listed redirect.
4. Store `META_APP_SECRET` and `META_WEBHOOK_VERIFY_TOKEN` with Firebase/Google Secret Manager. Store every merchant access token under a separate opaque Secret Manager name. Firestore may store only the secret resource name, never the token.
5. Subscribe only to the required message/status webhook fields. Rotate tokens and secrets, process revocation callbacks, and disable routing immediately on revocation.

## WhatsApp Business Platform

Required capabilities normally include `whatsapp_business_messaging`; management/onboarding operations can additionally require `whatsapp_business_management` and appropriate advanced access/App Review. Configure a WhatsApp Business Account and phone-number ID, subscribe the account to webhooks, and map that phone-number ID to the merchant in the private `channelRouting` collection.

Outbound messages inside or outside the allowed customer-service window must follow the current Meta policy. The implementation receives `customerServiceWindowMs` and an optional approved-template name as configuration; it does not hard-code a policy duration. When policy requires a template and no approved template is configured, delivery returns `TemplateRequired` and must be shown to the merchant instead of pretending delivery.

## Instagram Messaging

Use an Instagram professional account, not a personal account. The currently documented messaging permission is `instagram_business_manage_messages`. The customer must initiate the conversation. Request-folder and inactivity limitations must be included in operational testing. Route using the Instagram professional-account identity and keep Instagram-scoped customer IDs distinct from Messenger IDs.

## Facebook Messenger

Connect a Facebook Page and obtain the Page permissions and messaging access required by the current Messenger Platform/App Review process. Route by Page ID and Page-scoped customer ID. Subscribe to messages, messaging postbacks, quick replies, and the delivery/error fields actually used. Do not reuse Instagram identifiers unless Meta explicitly supplies a verified relationship.

## Webhook security and processing

- GET subscription challenges require the configured verify token.
- POST bodies are capped before parsing and verified with `X-Hub-Signature-256` over the raw bytes.
- Invalid signatures, malformed JSON, and oversized bodies are rejected.
- Accepted events are persisted in `providerEvents`; HTTP 200 acknowledges receipt only.
- A Firestore trigger performs routing and engine processing. Stable event IDs prevent duplicate reset/reprocessing.
- Failures are retried and become `providerDeadLetters` after five attempts.
- Logs/metrics may contain channel, safe category, and hashed correlation ID only—never message text, names, phone/email, notes, payment details, tokens, or signatures.

## Local testing

Use fixture tests without credentials:

```powershell
cd functions
npm test
$env:JAVA_HOME='C:\Users\Rietal\.jdks\openjdk-21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
npm run test:emulator
```

For later staging webhook tests, deploy to a non-production Firebase project, configure Secret Manager values, use Meta test accounts/assets, register the generated HTTPS endpoints, and verify signed samples plus one real customer-initiated conversation per channel.

## Staged release

1. Internal simulator and fixtures
2. WhatsApp test account
3. One verified pilot merchant
4. Limited WhatsApp rollout
5. Instagram professional-account pilot
6. Facebook Page/Messenger pilot

Do not advance a stage until delivery status, revocation, retry/dead-letter, handoff, privacy deletion, and token rotation are verified.

## Disconnect and deletion

Disconnect must disable private routing first, unsubscribe/revoke provider access where supported, delete the Secret Manager token, and update only the merchant-readable connection status. Preserve business orders and their minimal source metadata. Delete transcript bodies according to the documented retention period and provide a server-side deletion job keyed by platform-scoped external identity. Historical orders must not be orphaned.

The repository currently provides the data/security boundary and adapter interfaces, but a live OAuth callback and credential-vault implementation require the real Meta app ID, exact redirect domain, verified accounts, and enabled Secret Manager project. Manual token entry in Android is intentionally absent.
