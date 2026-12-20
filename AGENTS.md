# AGENTS.md

## Project
- Offline Android expense tracker (Jetpack Compose, Material 3). Package: `com.expensetracker.app`. Single Gradle module: `:app`.
- Local-only / privacy-first: no `INTERNET` permission, `android:allowBackup="false"`. Do not add network/telemetry/cloud sync.
- SDK/toolchain: `minSdk 29`, `targetSdk/compileSdk 36`, Kotlin `2.3.20`, AGP `9.1.0`, KSP, Java 17 (`gradle/libs.versions.toml`, `app/build.gradle.kts`).

## Commands (run from repo root)
- Build/verify: `./gradlew :app:assembleDebug` (or `:app:compileDebugKotlin` for fast compile).
- Install on connected device/emulator: `./gradlew :app:installDebug`.
- No automated tests, lint, or CI configured in this repo; use assemble/compile as verification.
- Local git repo only (`main`, no remote). Make focused commits when asked.

## Architecture / where to change
- Entry/wiring: `ExpenseTrackerApp.kt` creates `AppContainer` (manual DI). `MainActivity.kt` sets Compose content. `ui/AppRoot.kt` owns Navigation3 back stack + routes and wires ViewModels/screens.
- `domain/model/*`: core types. `Money.kt` = paise (`Long`) storage/parse/format (`₹`, Indian grouping). `TransactionType` = `EXPENSE|INCOME|TRANSFER`. `MonthlySummary`/`AccountBalance`/draft models.
- `domain/usecase/TransactionUseCases.kt`: business rules (source of truth). `Add/UpdateTransactionUseCase` validates amount/account, infers transfer when `toAccountId` is set / cross-account cases (`inferTransferHint`), requires category only for EXPENSE/INCOME, clears `toAccountId/categoryId` appropriately. `SaveTransactionResult` = Success/Error.
- `domain/usecase/*`: observe/get/delete + category/account management + backup use cases. `ObserveAccountBalancesUseCase` computes per-account balance from all transactions (EXPENSE = minus from source, INCOME = plus to source, TRANSFER = minus source plus destination). `GetMonthlySummaryUseCase` totals only EXPENSE/INCOME by month.
- `data/local/*`: Room DB `expense-tracker.db` (`AppDatabase.kt`, DAOs/entities/mappers). `AppDatabase.fallbackToDestructiveMigration(dropAllTables = true)` is enabled (schema changes can wipe local data). `TransactionRepository.ensureDefaults()` seeds default accounts/categories on first run.
- `data/repository/RoomTransactionRepository.kt`: Room-backed `TransactionRepository`.
- `data/backup/ZipBackupRepository.kt`: export/import ZIP (`data.json` + `manifest.json`, SHA-256 checksum). Strict JsonReader parsing + validation (ids/enums/amounts/timestamps/lengths/FKs/duplicates/size limits), paged reads + batched inserts, restore in one Room transaction. Never import raw SQL/DB; keep backup format safe for large data.
- `ui/navigation/Routes.kt`: Nav keys (`DashboardRoute`, `AddEditTransactionRoute(id)`, `MonthDetailsRoute`, `SettingsRoute`, `BackupRoute`).
- `ui/dashboard/*`: home = current-month status card only (masked amounts toggle) + "More details" card (opens `MonthDetailsRoute`) + "Settings" card; no top-bar settings button. `MonthDetailsScreen` shows selected month summary/categories/transactions (month+year dropdowns, swipe left/right to change month) + current overall balances (cash/bank and FD/other accounts).
- `ui/add/*`: add/edit transaction screen + `AddEditTransactionViewModel` (draft state, validation/save, date/time). Amount field stores plain numeric string; UI uses `ui/util/IndianAmountVisualTransformation` for Indian grouping display.
- `ui/settings/*`: manage categories/accounts (defaults not editable/deletable; custom categories add/rename/delete; accounts add/update/archive; archived hidden from normal pickers). Backup entry is at bottom of Settings screen.
- `ui/backup/*`: SAF export/import UI + progress.
- `ui/theme/*`, `ui/util/Formatters.kt`.

## Business rules (preserve)
- “Not double-counted”: real spending/income are EXPENSE/INCOME. Own-account moves (cash withdrawal/deposit, bank<->bank/FD/savings/wallet) are TRANSFER and must not affect monthly spent/income totals.
- Balances are current overall balances from full transaction history (no opening-balance model). Home/details show cash+bank prominently; FD/other accounts are separate (details shows them always).
- Amounts are stored as minor units (paise) `Long`; never use floating point for stored money. Parse/format via `Money.kt`.
- New transaction defaults to EXPENSE (debit). Date/time is user-editable; date picker uses UTC millis for day selection.

## Gotchas
- Navigation3: keep `rememberSaveableStateHolderNavEntryDecorator()` + `rememberViewModelStoreNavEntryDecorator()` in `AppRoot.kt` or entry ViewModels can be reused incorrectly.
- `AddEditTransactionViewModel` resolves/persists default account from loaded accounts; keep visible selection and saved draft consistent.
- Category/account delete behavior is guarded by use cases/DAO constraints; prefer archive for accounts.
- `.opencode/SKILLS/` contains repo-local Android skill notes (adaptive, navigation3, etc.); consult only when relevant to avoid extra token use.
