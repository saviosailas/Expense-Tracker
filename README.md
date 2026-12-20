<p align="center">
  <img src="app-icon-geld.png" alt="Geld app icon" width="160" />
</p>

# Geld

Geld is a privacy-focused, offline Android expense tracker built with Jetpack Compose and Material 3.

## Features

- Track **expenses, income, and transfers** (own-account moves like cash withdrawal/deposit are not counted as spending or income).
- **Dashboard** with current month status (spent, income, net) and quick access to key screens.
- **Transactions** view with monthly summary, categories, balances, and transaction history.
- **Spending habits / Insights** with interactive charts, trends, and category breakdowns.
- **Activity map** to search and browse transaction activity by day, note, account, category, or amount.
- **Categories & accounts** management (including custom categories/accounts).
- **Local backup & restore** (ZIP backup with integrity checks), fully on-device.
- Amounts stored safely in minor units (paise) and formatted as INR.

## Privacy

- Offline-first: no internet permission, no analytics/telemetry, no cloud sync.
- Data stays on your device.
- Android backup is disabled.

## Tech

- Kotlin, Jetpack Compose, Material 3
- Navigation 3
- Room (local database)
- Manual DI (`AppContainer`)

## Build

```bash
./gradlew :app:assembleDebug
```

Install on a connected device/emulator:

```bash
./gradlew :app:installDebug
```

## Project

- Package: `com.expensetracker.app`
- Min SDK: 29 (Android 10+)
- Target/Compile SDK: 36
