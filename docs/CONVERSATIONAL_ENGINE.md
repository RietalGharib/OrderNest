# OrderNest conversational ordering engine

## Scope

This phase implements and tests the channel-independent engine. It does not expose a public webhook, connect a Meta account, send a real message, create a real payment link, or deploy Firebase resources.

## State machine

The pure engine in `functions/src/engine.ts` advances one immutable session for one normalized message:

`Started → SelectingCatalogItem → CollectingQuantity → CollectingRequiredOptions / CollectingOptionalOptions → CollectingCustomerDetails → CollectingFulfillmentDetails → SelectingPaymentMethod → AwaitingConfirmation → CreatingOrder → Completed / AwaitingPayment`

Terminal/safety branches are `NeedsMerchant`, `MerchantHandling`, `Cancelled`, `Expired`, and `Failed`. Invalid input leaves the current business state intact. Only a structured `confirm` reply or a narrowly recognized confirmation in `AwaitingConfirmation` emits `CreateConfirmedOrder`.

English and Arabic bot text is deterministic. Script detection selects an initial language, an explicit language command overrides it, and catalog text uses the requested language with the other catalog language as fallback. Missing translations remain a catalog validation concern visible to the merchant; customer content is never sent to an AI translator.

## Pricing and snapshots

The backend selects an active catalog item and validates quantity and option keys against that item. Price is calculated using safe integer minor units:

`(base unit price + selected per-unit option adjustments) × quantity`

Fixed or basis-point percentage deposits are then derived from the total. Customer/channel prices are ignored. The order stores the item, quantity, exact option answers, base price, adjustment, total, deposit, remaining amount, and currency as a historical `catalogSnapshot`.

## Identity and customer matching

`channel + externalCustomerId` is the stable primary identity and is stored in a server-owned identity index. The simulator additionally tests normalized phone and email matching. Display names are never used for automatic merging. Production phone matching should be used only when a future adapter provides a verified phone identity; ambiguous identity must produce a new customer or merchant handoff rather than overwrite an existing customer.

## Atomicity and idempotency

Every inbound message has a durable receipt at `users/{uid}/inboundEvents/{idempotencyKey}`. A Firestore transaction reads the receipt, current session, conversation, and channel identity before writing. It then writes the inbound transcript entry, stable-ID outbound replies, session transition, conversation projection, and—only after explicit confirmation—the customer/identity, one order, one payment intent, tracking projection, and merchant notification.

Order, intent, notification, and outbound IDs are deterministically derived from the confirmed inbound idempotency key. Successful duplicate delivery returns the stored result. A failed event is retained with an attempt count and error summary and may be retried; the conversation/session is marked failed and the merchant receives a failure notification.

## Payment safeguards

Payment choice creates a payment intent, never a ledger payment. “I paid,” parsed receipt text, and uploaded media are not verification. `confirmTrustedPayment` requires an explicit trusted verification ID and audit actor, uses a transaction, creates at most one payment for that verification, updates the order’s canonical paid/status cache, and confirms the linked intent. Real provider signature verification remains adapter work.

## Handoff

Human requests, repeated catalog mismatch, unsupported content/customization, uncertain availability/pricing, merchant-review items, payment disputes, and internal failures stop automation. One acknowledgement is produced, context is retained, and a Firestore notification is created. Explicit protected transitions support merchant handling, resolution, and resumption. Android exposes a Conversation inbox under Account and linked bot conversations on Order Details.

## Local simulator

From `functions/`:

```powershell
npm install
npm run simulator
```

The bundled fixture is a bilingual birthday cake with a required size option, quantity limits, an option surcharge, and a 25% deposit. Commands:

- `/state` — inspect the current session
- `/duplicate` — redeliver the last event with the same idempotency key
- `/handle`, `/resolve`, `/resume` — exercise protected handoff transitions
- `/paid <orderId> <minorUnits> <verificationId>` — simulate trusted verification
- `/quit`

The simulator is a development CLI only and is absent from the Android production UI.

## Tests

```powershell
npm test
$env:JAVA_HOME='C:\Users\Rietal\.jdks\openjdk-21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
npm run test:emulator
```

Android regression verification remains:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

## Remaining live-adapter work

- Meta app/channel registration and credentials in Secret Manager
- Provider-specific signature verification and normalized-message adapters
- Outbound delivery workers, provider retry/status handling, and platform service-window policies
- Real payment-provider adapter and signature verification
- Production deployment, monitoring, rate limiting, alerts, retention job, and staging certification
