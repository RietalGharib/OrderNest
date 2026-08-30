# OrderNest release checklist

## Blocking before Play submission

- [ ] Finalize the production app icon and splash artwork.
- [ ] Provide the legal developer name and support email.
- [ ] Implement in-app account and associated-data deletion.
- [ ] Publish an external account-deletion request page.
- [ ] Host the finalized privacy policy at a stable public URL.
- [ ] Generate and securely back up a private upload keystore; never commit it.
- [ ] Configure release signing locally or in a protected CI secret store.
- [ ] Confirm the permanent application ID `com.rietalgharib.ordernest`.
- [ ] Deploy the hardened `firestore.rules` and test them against production Firebase.

## Play Console

- [ ] Create the app and enroll in Play App Signing.
- [ ] Upload a signed Android App Bundle.
- [ ] Complete App access instructions with a working review account if required.
- [ ] Complete Data safety using the accompanying draft.
- [ ] Complete the content rating questionnaire.
- [ ] Declare the target audience as appropriate for a business CRM.
- [ ] Add privacy-policy and account-deletion URLs.
- [ ] Upload phone screenshots, feature graphic, and final icon.
- [ ] Run internal testing before closed or production release.
- [ ] Increase `versionCode` for every subsequent upload.

## Current technical status

- Minimum Android version: Android 8.0 (API 26).
- Target SDK: API 36.
- Backups disabled.
- Cleartext HTTP disabled.
- Release shrinking and obfuscation enabled.
- No sensitive runtime permissions declared.
