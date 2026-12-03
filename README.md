# Smart Expense Tracker

Smart Expense Tracker is a native Android application for recording income and expenses, setting monthly budgets, reviewing category spending, and synchronizing personal financial data with Firebase.

## Features

- Firebase email/password authentication
- User registration and password reset
- Add, edit, filter, and delete income or expense transactions
- Monthly total and category-based budget limits
- Dashboard with balance, income, expenses, recent transactions, and expense chart
- Monthly reports with income, expenses, balance, and category breakdown
- Room database for local-first storage
- WorkManager-based Firebase synchronization
- Budget warning notifications at 90% utilization and when the budget is exceeded
- Automatic migration of legacy SharedPreferences transaction data

## Technology Stack

- Java 11
- Android SDK 36
- Minimum Android SDK 24
- AndroidX AppCompat and Material Components
- Firebase Authentication
- Cloud Firestore
- Android Room
- Android WorkManager
- MPAndroidChart
- Gradle Kotlin DSL

## Project Structure

```text
app/src/main/java/com/example/smartexpensetracker/
  AppData.java                 # Current Firebase user lookup
  AuthenticatedActivity.java   # Shared authentication guard
  DashboardActivity.java       # Financial overview
  TransactionsActivity.java    # Transaction list and filters
  AddTransactionActivity.java  # Create income or expenses
  EditTransactionActivity.java # Edit existing transactions
  BudgetActivity.java          # Monthly and category budgets
  MonthlyReportActivity.java   # Monthly report and pie chart
  ExpenseDatabase.java         # Room database
  ExpenseRepository.java       # Local repository and legacy migration
  SyncWorker.java              # Firestore synchronization
  BudgetCheckWorker.java       # Budget notification checks
```

## Requirements

- Android Studio with Android SDK 36
- JDK 11 or a compatible JDK
- An Android device or emulator running Android 7.0 (API 24) or newer
- A Firebase project with Authentication and Cloud Firestore enabled

## Firebase Setup

The Android app includes `app/google-services.json`.

1. Open the Firebase Console and create or select the project.
2. Enable the **Email/Password** sign-in method in Firebase Authentication.
3. Create a Cloud Firestore database.
4. Deploy `firestore.rules` or paste its contents into the Firestore Rules editor.
5. If using a different Firebase project, replace `app/google-services.json` with the file downloaded from that project's Android app settings.
6. Grant notification permission on Android 13 or newer when prompted.

## Running the App

Open the project in Android Studio and use **Run > Run 'app'**.

Alternatively, build and install the debug APK from the repository root:

```bat
gradlew.bat assembleDebug
```

The generated APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Testing

Run unit tests:

```bat
gradlew.bat testDebugUnitTest
```

Run the Android instrumentation tests when a connected emulator or device is available:

```bat
gradlew.bat connectedAndroidTest
```

Run Android lint:

```bat
gradlew.bat lintDebug
```

## Data and Synchronization

Transactions and budgets are stored locally in Room first. Changes are marked as unsynchronized and processed by WorkManager when synchronization is scheduled.

Firestore data is organized by user:

```text
users/{uid}/transactions/{transactionId}
users/{uid}/budgets/{monthKey}
```

The synchronization workers use timestamps to resolve local and remote updates. The Firestore rules allow access only to the signed-in owner of each user's data.

## Security

- Keep `app/google-services.json` for the expected Firebase project and review it before publishing.
- Deploy the included `firestore.rules`; do not rely on test-mode database rules.
- Android backup and data extraction settings are provided in `app/src/main/res/xml`.
- Financial data remains in the local Room database and is synchronized only when the matching Firebase user is signed in.
