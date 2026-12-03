# Preliminary Google Play Data Safety answers

These answers are a working draft and must be reviewed against the exact production Firebase configuration immediately before submission.

## Collection

OrderNest collects or processes:

- Email address — account management and authentication; required.
- User IDs — account management, app functionality, and security; required.
- Customer names, customer email addresses, and customer phone numbers entered by the account holder — app functionality; optional per field except customer name.
- Order titles, customer association, monetary amounts, notes, status, and timestamps — app functionality; required or optional according to the relevant form field.
- App interactions and technical/device information through Google Analytics for Firebase — analytics and app functionality.

## Sharing

No data is sold. Firebase processing should be disclosed consistently with Google Play's definitions and the current Firebase SDK disclosure documentation. Verify whether any configured integrations cause data to be treated as shared.

## Security practices

- Data is encrypted in transit.
- Users authenticate with email and password through Firebase Authentication.
- Firestore rules restrict business records to the authenticated account owner.
- Account deletion is not yet implemented and is a release blocker.

## Permissions

The application currently declares no sensitive runtime permissions.
# Meta business messaging additions

Before enabling social connectors in production, disclose collection and processing of customer message content, platform-scoped identifiers, delivery diagnostics, and limited media metadata. Document that data supports order automation, fraud/security, troubleshooting, and merchant human review; that Meta is a third-party processor; and that credentials are held only in server-side secret storage. Re-evaluate the Play Data safety form after the actual production providers, retention period, deletion flow, and account-linking implementation are finalized.
