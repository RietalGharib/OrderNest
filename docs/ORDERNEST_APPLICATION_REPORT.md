# OrderNest Application and Development Report

**Document purpose:** This is the working technical and product reference for extending OrderNest. It describes the application as it exists in the source code, identifies important constraints, and provides a safe roadmap for adding features without breaking current behavior.

**Last reviewed:** August 31, 2026  
**Current app version:** `0.1.0` (`versionCode 1`)  
**Android package:** `com.rietalgharib.ordernest`

---

## 1. Executive summary

OrderNest is a bilingual Android CRM and order-management application for small businesses. It allows each authenticated business owner to maintain a private customer directory, create and track orders, record payment state and due dates, and view dashboard totals and recent activity.

The app is a functional MVP backed by Firebase Authentication and Cloud Firestore. It already contains a polished light/dark design system, English and Arabic interfaces, animated first-use onboarding, a reusable spotlight tutorial, real-time data updates, and the core customer/order lifecycle.

The strongest next development direction is to deepen business operations rather than add unrelated features. Recommended priorities are proper payment records, order line items, reminders, filtering/reporting, customer communication, and production-readiness work such as expanded tests, monitoring, release signing, and account-management controls.

---

## 2. Product definition

### Primary user

A solo operator or small-business owner who needs a simple mobile workspace for:

- remembering customer contact details;
- recording incoming work or sales orders;
- following each order through a clear status pipeline;
- tracking whether an order is paid;
- seeing open work, completed revenue, and recent activity;
- working in English or Arabic.

### Current product promise

“Every order, beautifully organized.”

### Current scope

OrderNest currently behaves as a single-user workspace per Firebase account. Every signed-in user sees only documents stored under their own Firebase user ID.

The app is not yet a multi-member team CRM, accounting system, inventory platform, invoice engine, or ecommerce storefront. Those can be future directions, but they should be introduced deliberately.

---

## 3. Technology stack and configuration

| Area | Current implementation |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose with Material 3 |
| Architecture | Compose UI + ViewModels + repository interfaces |
| Authentication | Firebase Authentication, email/password |
| Database | Cloud Firestore with real-time snapshot listeners |
| Analytics | Firebase Analytics dependency/configuration |
| Async/state | Kotlin coroutines, `Flow`, `StateFlow` |
| Localization | Android string resources and localized application context |
| Themes | Light, dark, and system modes |
| Minimum Android | API 26 / Android 8.0 |
| Target Android | API 36 |
| Compile SDK | API 37 |
| Java compatibility | Java 17 source/target |
| Build system | Gradle, Android Gradle Plugin 9.3.2 |
| Firebase BOM | 34.18.0 |
| Compose BOM | 2026.08.00 |

### Important build commands

From the project root:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The local environment used during development may require:

```powershell
$env:JAVA_HOME='C:\Users\Rietal\.jdks\openjdk-21'
```

The Gradle project itself targets Java 17 bytecode.

---

## 4. Application flow

The root flow is controlled by `OrderNestRoot`:

1. Animated brand splash runs on every cold app launch.
2. If first-use onboarding is incomplete, the three-page onboarding flow appears.
3. If there is no Firebase user, the authentication flow appears.
4. If a Firebase user exists, the main application shell appears.
5. The spotlight tutorial starts once for a newly onboarded user unless previously completed or skipped.

Persisted local preferences:

- selected language;
- onboarding completion;
- guided-tour completion;
- theme mode.

These are stored in the private `ordernest_preferences` SharedPreferences file.

---

## 5. Current screens and functionality

### 5.1 Brand splash

- Displays the transparent ON mark and OrderNest wordmark.
- Types the tagline using a cursor/typewriter animation.
- Measures the complete localized tagline so the final phrase is centered.
- Animates the logo toward the onboarding header on first use.
- Adapts the mark treatment for light and dark destinations.

### 5.2 First-use onboarding

Three horizontally paged screens explain:

1. Dashboard organization.
2. Customer management.
3. Order progression.

Each screen uses a small animated Compose demonstration rather than prerecorded video:

- dashboard bars grow to distinct values;
- customer creation animates only while the customer page is active;
- order status bars progress smoothly only while the order page is active.

Users can switch between English and Arabic, continue, or skip.

### 5.3 Authentication

Available actions:

- create account with email and password;
- sign in;
- send Firebase password-reset email;
- switch between English and Arabic;
- display errors while remaining visible above the software keyboard.

Client-side validation:

- email is required and must match a basic email format;
- password is required and must contain at least eight characters;
- sign-up password confirmation must match.

Important limitation: Firebase’s hosted password-reset page can have a different password policy unless the Firebase Authentication password policy is configured to match the app’s eight-character rule.

### 5.4 Main application shell

The shared shell contains:

- compact ON mark beside the current page title;
- profile/account control;
- animated bottom navigation;
- contextual floating action button;
- global snackbar messages;
- loading indicator;
- Dashboard, Orders, and Customers destinations.

The activity uses `screenOrientation="user"`, which follows the device’s rotation preference and rotation lock.

### 5.5 Dashboard

Current dashboard information:

- greeting with the capitalized email-local-part as display name;
- open-order count;
- pending and in-progress breakdown;
- customer count;
- completed revenue;
- number of completed orders;
- recent order activity;
- navigation shortcuts to Orders and Customers.

Revenue is calculated from orders whose status is `Completed`.

### 5.6 Customers

Current customer features:

- real-time customer list;
- search by name, email, or phone;
- initial/avatar treatment;
- customer count;
- active visual status;
- add customer;
- edit customer;
- delete customer with confirmation;
- customer detail view;
- customer-specific order history;
- create a new order directly for the selected customer;
- polished empty state.

Customer fields:

- name, required;
- email, optional at UI level;
- phone, optional at UI level;
- creation timestamp.

Customer deletion does **not** delete existing orders. This intentionally preserves historical orders, but those orders retain the copied customer name and ID.

### 5.7 Orders

Current order features:

- real-time order list;
- search by order title, customer name, notes, or status label;
- grouping into separate status sections;
- add order;
- edit order;
- delete order with confirmation;
- order detail view;
- explicit status selection;
- customer selection;
- amount entry;
- notes;
- optional due date;
- payment-status selection;
- currency-aware amount formatting;
- status transition animation;
- polished empty state.

Order statuses:

1. `Pending`
2. `Confirmed`
3. `InProgress`
4. `Ready`
5. `Completed`
6. `Cancelled`

Payment statuses:

1. `Unpaid`
2. `PartiallyPaid`
3. `Paid`

Order fields:

- title;
- customer ID;
- copied customer name;
- amount in integer minor units (`amountCents`);
- notes;
- order status;
- payment status;
- due-date timestamp, where `0` means no due date;
- creation timestamp.

### 5.8 Account and business settings

Current settings:

- account email display;
- business name;
- currency code;
- English/Arabic language selection;
- system/light/dark theme selection;
- sign out.

Business settings are synchronized through Firestore at:

```text
/users/{userId}/settings/business
```

### 5.9 Interactive spotlight tutorial

The reusable tutorial system contains:

- dark translucent full-screen overlay;
- transparent animated spotlight around actual measured UI bounds;
- automatically positioned tooltip;
- progress indicator;
- Next, Back, Skip, and Finish actions;
- target registry based on Compose layout coordinates;
- graceful no-render behavior when a target does not exist.

The current customer tour has seven informational targets:

1. Customers navigation tab.
2. Customer list.
3. Add Customer button.
4. Name field.
5. Email field.
6. Phone field.
7. Save Customer button.

The tour is intentionally skippable and does not require users to perform each action.

---

## 6. Data architecture

### 6.1 Firestore layout

```text
users/{userId}/
├── customers/{customerId}
│   ├── id
│   ├── name
│   ├── email
│   ├── phone
│   └── createdAt
├── orders/{orderId}
│   ├── id
│   ├── title
│   ├── customerId
│   ├── customerName
│   ├── amountCents
│   ├── notes
│   ├── status
│   ├── paymentStatus
│   ├── dueAt
│   └── createdAt
└── settings/business
    ├── businessName
    └── currencyCode
```

Firestore automatically supplies the authoritative document ID. The model’s `id` field is present in create payloads but reads use `document.id`.

### 6.2 Real-time behavior

Customers, orders, and business settings use Firestore snapshot listeners exposed as Kotlin `Flow` objects. The `BusinessViewModel` collects all three concurrently and updates Compose through a `StateFlow<BusinessUiState>`.

Consequences:

- changes appear without manual refresh;
- updates from another signed-in device should appear automatically;
- the UI currently loads complete customer and order collections, with no pagination.

### 6.3 Money representation

Money is stored as a `Long` in minor units (`amountCents`) rather than floating-point currency values. This avoids common total-calculation precision problems.

The current input conversion parses a decimal string as `Double`, multiplies it by 100, and rounds. For international production use, replace this with locale-aware `BigDecimal` parsing and currency-specific fraction digits.

### 6.4 Customer-name snapshot behavior

Orders store both `customerId` and `customerName`. This makes order rendering fast and preserves a historical name, but editing a customer does not update the name copied into old orders.

Before adding advanced customer editing, decide on one explicit rule:

- **Historical snapshot:** retain the name that existed when the order was created; or
- **Live customer identity:** batch-update related orders or resolve the name from the customer document.

Do not accidentally mix both behaviors.

---

## 7. Security model

Firestore rules isolate every user’s business data by verifying:

```text
request.auth.uid == userId
```

Rules currently validate:

- allowed document keys;
- name/title/notes length limits;
- non-negative integer amounts;
- allowed order statuses;
- allowed payment statuses;
- three-character currency code;
- protected business-settings document ID;
- immutable fields during normal updates where applicable.

Customer deletion is allowed. Order deletion is allowed. Business-settings deletion is denied.

### Security work still recommended

- Configure the Firebase Authentication password policy to match the app.
- Add email verification if the product requires trusted addresses.
- Add reauthentication before sensitive account operations.
- Add in-app account deletion and corresponding user-data cleanup for Play policy compliance.
- Decide whether to use Firebase App Check before public launch.
- Review Firestore rules whenever a model field is added; otherwise production writes will fail.
- Never treat `google-services.json` as an authorization mechanism. Firestore rules and Firebase product configuration provide the actual protection.

---

## 8. UI and design system

### Visual direction

The current system follows a restrained premium business aesthetic:

- warm ivory page canvas;
- white light-mode surfaces;
- charcoal text;
- deep plum primary brand color;
- muted violet details;
- muted sage success color;
- warm amber warning accents;
- subtle borders and low elevation;
- selective corner radii rather than pill-shaped containers everywhere.

### Core light palette

| Token | Value |
|---|---|
| Background | `#F7F6F2` |
| Surface | `#FFFFFF` |
| Primary plum | `#4B285F` |
| Deep plum | `#321C3D` |
| Secondary violet | `#76519A` |
| Primary text | `#202023` |
| Secondary text | `#77737B` |
| Border | `#E8E4E9` |
| Success | `#3D765F` |

Dark mode uses near-black warm backgrounds, elevated dark surfaces, pale lavender primary content, and adjusted semantic colors.

### Typography and shapes

The app defines an intentional Material typography hierarchy from 32sp display text down to 12sp labels. Shape tokens range from 6dp to 22dp, with most business cards around 16–18dp.

### Reusable components already present

- brand mark and splash;
- premium top bar;
- bottom navigation;
- metric cards;
- revenue card;
- activity rows;
- customer cards;
- order cards;
- search field;
- empty state;
- icon container;
- shared dialog field;
- detail rows;
- delete confirmation;
- spotlight overlay and tour-target modifier.

When adding a feature, reuse these tokens and patterns rather than introducing independent colors, radii, or shadows.

---

## 9. Localization and accessibility

### Languages

- English (`values/strings.xml`)
- Arabic (`values-ar/strings.xml`)

The manifest enables RTL support. Changing language recreates the activity using a localized context and sets the corresponding layout direction.

### Localization requirements for new features

Every user-facing string must be added to both English and Arabic resources. Avoid hardcoded English inside Composables and ViewModels.

Current technical debt: several validation and fallback error messages are hardcoded in English. These should be converted to structured validation errors or string-resource identifiers.

### Accessibility work recommended

- Audit icon content descriptions; some decorative icons correctly use `null`, while interactive icon-only controls should have labels.
- Test TalkBack focus order for dialogs, bottom navigation, and the spotlight tutorial.
- Test large font/display scaling.
- Confirm all touch targets remain at least approximately 48dp.
- Add semantic labels/test tags for stable automated testing.
- Verify color contrast in both themes, especially secondary text and status chips.

---

## 10. Current code organization

```text
app/src/main/java/com/rietalgharib/ordernest/
├── MainActivity.kt
├── LocalePreferences.kt
├── auth/
│   ├── AuthModels.kt
│   ├── AuthRepository.kt
│   ├── FirebaseAuthRepository.kt
│   ├── InMemoryAuthRepository.kt
│   └── AuthValidator.kt
├── data/
│   ├── BusinessModels.kt
│   ├── BusinessRepository.kt
│   └── FirestoreBusinessRepository.kt
└── ui/
    ├── AppViewModel.kt
    ├── AuthFlow.kt
    ├── Branding.kt
    ├── BusinessViewModel.kt
    ├── CoachMarks.kt
    ├── MainShell.kt
    ├── OnboardingScreen.kt
    ├── OrderNestRoot.kt
    └── theme/
        ├── Color.kt
        └── Theme.kt
```

### Architectural strengths

- Firebase implementations are hidden behind repository interfaces.
- UI state is exposed through immutable `StateFlow` values.
- Money uses integer storage.
- Firestore ownership boundaries are simple and auditable.
- Shared theme and components keep design consistent.
- Authentication and business state are separated into different ViewModels.

### Architectural pressure points

- `MainShell.kt` contains most screens, dialogs, and components and is becoming too large.
- ViewModels currently contain user-facing English validation strings.
- There is no dependency-injection framework or centralized factory beyond the repository-specific ViewModel factory.
- There is no domain/use-case layer; this is acceptable for the current MVP but will become harder to manage as workflows grow.
- Firestore mapping is handwritten and has no migration/version layer.
- Navigation uses a selected integer rather than typed navigation destinations.

### Recommended refactor boundary

Do not rewrite the architecture preemptively. Refactor incrementally when adding the next feature:

```text
ui/dashboard/
ui/customers/
ui/orders/
ui/settings/
ui/components/
```

Move each screen and its private components out of `MainShell.kt` while preserving the existing ViewModel and repository contracts. Introduce typed destinations only when a feature requires deeper screen navigation or deep links.

---

## 11. Current validation and business rules

### Authentication

- Valid email required.
- Minimum password length: 8.
- Confirmation must match during sign-up.

### Customer

- Name required by ViewModel and Firestore rules.
- Name maximum in Firestore: 120 characters.
- Email maximum: 254 characters.
- Phone maximum: 40 characters.
- No customer email/phone format validation currently enforced in the business form.
- Duplicate customers are allowed.

### Order

- Title required.
- Customer required.
- Amount must parse and be non-negative.
- Title maximum in Firestore: 160 characters.
- Notes maximum: 2,000 characters.
- New orders always begin as `Pending`.
- Due date is optional and stored as `0` when absent.
- Status can later change to any supported status.
- No enforced status-transition graph exists; users can move directly between any statuses.

### Settings

- Currency code must contain exactly three characters.
- Business name maximum in Firestore: 120 characters.

---

## 12. Testing and verification status

### Existing automated tests

- `AuthValidatorTest`: valid/invalid email, password, and confirmation cases.
- `ProjectSmokeTest`: verifies exact arithmetic with integer minor units.

### Device verification completed

The current build has been installed and exercised on a connected Xiaomi Android phone. A controlled end-to-end test verified:

- customer creation;
- order creation;
- customer order history;
- amount and notes persistence;
- due-date selection;
- paid status persistence;
- all six order-status choices;
- movement from Pending to Completed grouping;
- deletion of the temporary order;
- deletion of the temporary customer;
- dashboard totals returning to their original state;
- capitalized dashboard display name;
- correct centered typewriter phrase;
- light-theme rendering.

Temporary test records were removed after the test.

### Testing gaps

- No repository unit tests with a fake implementation.
- No ViewModel tests for loading, success, and failure states.
- No Compose UI tests for the main screens.
- No Firestore emulator rules tests.
- No automated Arabic/RTL tests.
- No automated light/dark screenshot tests.
- No release-build integration test.
- No continuous-integration workflow.

### Recommended testing foundation before major expansion

1. Add a reusable fake `BusinessRepository`.
2. Add coroutine-based `BusinessViewModel` tests for all CRUD operations.
3. Add stable Compose semantics/test tags.
4. Add UI tests for customer and order flows.
5. Add Firebase Emulator Suite tests for Firestore rules.
6. Add a CI job that runs unit tests and assembles debug/release builds.

---

## 13. Known limitations and technical debt

1. **Minimal automated coverage.** The core live workflow works, but regressions are not well protected.
2. **Large UI file.** Most business screens are still in `MainShell.kt`.
3. **No pagination.** All customers and orders load into memory.
4. **No server-side aggregate totals.** Dashboard totals are calculated from the loaded order list.
5. **No payment transactions.** Payment status is a label; partial amounts and payment history are not stored.
6. **No order line items.** An order has one total amount and free-form notes.
7. **No reminders or notifications.** Due dates do not trigger alerts.
8. **No attachments.** Orders cannot store photos, files, receipts, or invoices.
9. **No customer communication actions.** Phone/email are displayed but not yet integrated with dialer, mail, or messaging intents.
10. **No export/reporting.** There is no CSV/PDF export or date-range reporting.
11. **No account deletion.** Required privacy lifecycle work remains before broad release.
12. **No email verification.** Accounts can use unverified addresses.
13. **No explicit connectivity state.** Firestore errors can surface, but there is no dedicated offline banner/retry UI.
14. **Locale-sensitive money input is incomplete.** Input currently assumes a dot-compatible decimal representation.
15. **Customer display name comes from email.** There is no separate owner/profile name field.
16. **Versioning is still initial.** `versionCode` remains 1 and must increase for every Play upload.
17. **Release signing is not documented/configured in source.** Production keys must never be committed.
18. **Analytics events are not yet defined as a product measurement plan.**
19. **No Crashlytics/performance monitoring.** Production failures would be harder to diagnose.
20. **No data migration strategy.** Model changes currently rely on fallback defaults.

---

## 14. Recommended feature roadmap

### Milestone A — strengthen the existing MVP

Highest value and lowest conceptual risk:

1. **Customer contact actions**
   - Tap phone to open dialer.
   - Tap email to open email client.
   - Optional WhatsApp action when a valid phone exists.

2. **Advanced search and filters**
   - Filter orders by status, payment status, customer, and due date.
   - Sort by newest, oldest, due soon, and amount.
   - Persist the last filter only if user testing shows value.

3. **Due-date indicators**
   - Due today, upcoming, and overdue states.
   - Dashboard count for overdue work.
   - Keep status and due-state visually separate.

4. **Owner profile**
   - Store owner/display name instead of deriving it from email.
   - Optional business phone/address fields.

5. **Validation/localization cleanup**
   - Localize all validation/error messages.
   - Add customer email/phone validation without making optional fields mandatory.

### Milestone B — real payment tracking

Replace a single payment label with a transaction model:

```text
/users/{userId}/orders/{orderId}/payments/{paymentId}
├── amountCents
├── paidAt
├── method
├── note
└── createdAt
```

Then derive:

- paid amount;
- remaining balance;
- Unpaid/Partially Paid/Paid status;
- payment history;
- outstanding total on dashboard.

Do not keep editable payment status and derived transaction totals as two independent sources of truth. Once transactions exist, payment status should be computed.

### Milestone C — richer orders

Add order line items:

```text
OrderItem
├── description
├── quantity
├── unitPriceCents
└── totalCents
```

Potential additions:

- discount;
- delivery/service fee;
- tax configuration;
- internal notes versus customer-facing notes;
- order reference number;
- custom status ordering;
- archive instead of permanent deletion.

Use integer minor units or `BigDecimal` throughout calculations.

### Milestone D — reminders and operations

- Local notifications for due/overdue orders.
- Optional “Ready” pickup reminder.
- Reminder preferences per user.
- Notification permission education on newer Android versions.
- Background scheduling with WorkManager.

Avoid cloud push infrastructure until the use case needs cross-device/server-triggered notifications.

### Milestone E — documents and sharing

- Generate branded order summary/invoice PDF.
- Share PDF through Android share sheet.
- Add order attachments using Firebase Storage.
- Add privacy-aware storage rules under each user/order path.
- Compress images before upload and enforce size/type limits.

### Milestone F — reporting

- Revenue by date range.
- Completed versus cancelled orders.
- Outstanding balance.
- Orders by customer.
- Export CSV.
- Optional PDF business summary.

For larger datasets, move aggregates away from downloading every order. Consider maintained aggregate documents or server-side aggregation queries.

### Milestone G — team support, only if validated

Team support changes the security and data model substantially. Introduce a business/workspace entity:

```text
/workspaces/{workspaceId}
├── members/{userId}
├── customers/{customerId}
├── orders/{orderId}
└── settings/business
```

Roles might include owner, manager, and staff. This requires redesigned Firestore rules, invitations, role checks, audit history, and migration from the current `/users/{userId}` layout. Do not add team sharing as a small patch to the existing ownership model.

---

## 15. Suggested immediate next sprint

A focused next sprint should deliver visible business value while improving the codebase:

### Feature scope

- Add overdue/upcoming due-date indicators.
- Add order filters for status, payment state, and due state.
- Add phone/email contact actions from customer details.
- Add a real owner display-name setting.

### Engineering scope

- Extract Dashboard, Customers, Orders, and Settings into separate UI files.
- Add a fake repository and ViewModel tests.
- Localize remaining hardcoded validation errors.
- Add stable UI test tags.
- Increase version code/version name for the next distributed build.

### Acceptance criteria

- Existing customer/order CRUD continues to work.
- Firestore rules are updated and tested for every new field.
- English and Arabic are complete.
- Light and dark themes are visually verified.
- Rotation lock is respected.
- Filters survive normal recomposition and never modify source data.
- Due states use calendar-aware comparisons in the user’s timezone.
- Unit and UI tests cover the new workflows.

---

## 16. Safe feature-development procedure

Use this sequence for every feature:

1. **Define behavior and acceptance criteria.** Clarify what is stored, what is derived, and how deletion/history should work.
2. **Update models deliberately.** Add defaults for backward compatibility where appropriate.
3. **Update the repository interface.** Keep the UI independent of Firebase calls.
4. **Update the Firestore implementation.** Map every field explicitly.
5. **Update Firestore rules.** New fields not permitted by `hasOnly` will be rejected.
6. **Add ViewModel state/actions.** Keep async work and error handling outside Composables.
7. **Add localized strings in English and Arabic.** Do not postpone RTL work.
8. **Build reusable UI components.** Follow existing theme tokens.
9. **Add tests before or alongside implementation.** Include failure cases.
10. **Run unit tests and build.** Use `testDebugUnitTest assembleDebug`.
11. **Test on phone/emulator.** Verify create, edit, error, empty, loading, dark, Arabic, and rotation states.
12. **Clean test records.** Never leave temporary data in the user’s workspace.
13. **Increment versioning for distribution.** Play Console will reject a reused version code.
14. **Update this report and release checklist.** Documentation should describe the shipped behavior, not planned behavior.

---

## 17. Production-readiness checklist

Before the first public Play Store release:

- [ ] Finalize launcher icon/logo assets.
- [ ] Configure release signing securely.
- [ ] Increase version code and choose release version name.
- [ ] Build and test a release Android App Bundle (`.aab`).
- [ ] Confirm Firebase project/environment is production-ready.
- [ ] Match Firebase password policy to the app.
- [ ] Add account deletion and data cleanup.
- [ ] Decide on email verification.
- [ ] Review and deploy final Firestore rules.
- [ ] Test Firestore rules in the emulator suite.
- [ ] Add Crashlytics or another crash-reporting strategy.
- [ ] Define meaningful Analytics events and consent implications.
- [ ] Complete privacy policy and data-safety answers.
- [ ] Verify backup/data-extraction policy.
- [ ] Test English and Arabic on small and large phones.
- [ ] Test light, dark, and system themes.
- [ ] Test offline, slow-network, and Firebase-error states.
- [ ] Test password reset end to end.
- [ ] Test Android notification permission if reminders are added.
- [ ] Run accessibility checks and TalkBack testing.
- [ ] Prepare screenshots, descriptions, contact details, and support URL.
- [ ] Complete internal testing before production rollout.

Existing Play Store preparation documents are available under `docs/play-store/`.

---

## 18. Key source files

| File | Responsibility |
|---|---|
| `MainActivity.kt` | Theme/language setup and Compose entry point |
| `LocalePreferences.kt` | Language, theme, onboarding, and tour preferences |
| `OrderNestRoot.kt` | Splash/onboarding/auth/main-app routing |
| `Branding.kt` | Brand mark and splash animation |
| `OnboardingScreen.kt` | First-use pager and animated demonstrations |
| `AuthFlow.kt` | Sign-in, sign-up, and reset-password UI |
| `AppViewModel.kt` | Authentication state/actions |
| `BusinessModels.kt` | Customer, order, status, payment, and settings models |
| `BusinessRepository.kt` | Business-data contract |
| `FirestoreBusinessRepository.kt` | Firebase persistence and real-time listeners |
| `BusinessViewModel.kt` | Business UI state, validation, and actions |
| `MainShell.kt` | Main navigation, screens, cards, and dialogs |
| `CoachMarks.kt` | Reusable spotlight tutorial engine |
| `Theme.kt` / `Color.kt` | Design tokens, typography, shapes, light/dark schemes |
| `firestore.rules` | Per-user access control and document validation |
| `strings.xml` / `values-ar/strings.xml` | English and Arabic UI copy |
| `app/build.gradle.kts` | Android configuration and dependencies |

---

## 19. Final development guidance

OrderNest has a coherent foundation and should now evolve through focused business workflows. Preserve these principles:

- Keep user data real and private; never replace production flows with mock data.
- Store financial values deterministically.
- Keep Firestore rules synchronized with models.
- Preserve order history intentionally.
- Treat English, Arabic, light mode, and dark mode as equal product surfaces.
- Prefer reusable components and incremental refactoring.
- Avoid adding large dependencies for functionality Compose/Firebase already support cleanly.
- Test every feature on a real device before distribution.
- Increase the version code for every Play Store upload.

The recommended next decision is whether to prioritize **operational speed** (filters, overdue states, contact actions) or **financial depth** (payment transactions and balances). Operational speed is the lower-risk next sprint; payment transactions are the more transformative milestone.
