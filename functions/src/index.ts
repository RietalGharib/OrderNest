import { initializeApp } from "firebase-admin/app";

initializeApp();

// Intentionally no deployed HTTP/webhook export in this foundation sprint.
// Future channel adapters will verify signatures before calling recordInboundEnvelope.
export { calculateDeposit, routeDocumentId } from "./domain";
export { processRoutedInbound } from "./automation";
export { FirestoreEngineProcessor } from "./firestoreEngine";
export { whatsappWebhook, instagramWebhook, messengerWebhook, processProviderEvent } from "./meta/webhooks";
