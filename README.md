# Vaultline

A security-first personal banking app — native Android client (Kotlin + Jetpack Compose) backed by a Java Spring Boot REST API.

> **B.Tech capstone project, Jan – May 2024**
> K. J. Somaiya College of Engineering, Mumbai
> Author: Yash Shah

---

## What it does

Vaultline is a working slice of a consumer banking app. You can register, sign in with biometrics, view a checking account with its balance and transaction history, and move money between accounts. The transfer pipeline is built carefully enough that retries are safe and concurrent transfers cannot corrupt a balance.

## Why it's interesting (engineering highlights)

* **Money as `long`, never `double`.** Balances are persisted in minor units (cents) so cents are never lost to floating-point drift.
* **Pessimistic row locking** acquired in a deterministic order across both account rows participating in a transfer — preventing two concurrent transfers from racing on the source balance and avoiding the classic A→B / B→A deadlock.
* **Idempotency keys.** Every transfer carries a client-generated `Idempotency-Key` header. A retry of the same key from the same user replays the original response instead of executing a second debit. Stored separately in a `transfer_idempotency` table with a composite primary key.
* **Double-entry ledger.** Each successful transfer writes one `DEBIT` row on the source and one `CREDIT` row on the destination, linked by a shared `reference` UUID. The ledger is the source of truth, not the balance column.
* **Stateless JWT + refresh tokens.** Short-lived access tokens (15 min), longer refresh tokens (7 d); no server-side session state.
* **BCrypt password hashing.** No plaintext or reversible storage of credentials.
* **Encrypted token storage on device.** Tokens are persisted in `EncryptedSharedPreferences` (AES-256-GCM) — never plaintext on disk.
* **Offline-first transaction reads.** The Android app reads transactions from a Room cache while a coroutine refreshes from the API in the background.
* **Clean Architecture on Android.** UI → ViewModel → Repository → API/DB. ViewModels hold no Android types; repositories convert HTTP errors into a domain `Outcome` sealed type so screens never have to think about Retrofit.

## Stack

| Layer        | Tech                                                                       |
| ------------ | -------------------------------------------------------------------------- |
| Backend      | Java 17, Spring Boot 3.2, Spring Security, JPA/Hibernate, Flyway, JJWT     |
| Database     | PostgreSQL 16 (production), H2 in PostgreSQL-compat mode (tests)           |
| Android      | Kotlin 1.9, Jetpack Compose, Hilt, Retrofit + Moshi, Room, Coroutines     |
| Security     | BCrypt, AES-256-GCM EncryptedSharedPreferences, BiometricPrompt, JWT       |
| Build / CI   | Maven, Gradle (KTS), Docker (multi-stage), GitHub Actions                  |
| Tests        | JUnit 5, MockMvc, Spring Security Test, AssertJ                            |

## Repository layout

```
vaultline/
├── backend/          # Spring Boot REST API (Java)
│   ├── src/main/java/com/yashtony/vaultline/
│   │   ├── controller/    # AuthController, AccountController, TransferController, MeController
│   │   ├── service/       # AuthService, AccountService, TransferService (the centerpiece)
│   │   ├── repository/    # JPA repositories, including pessimistic-lock query
│   │   ├── domain/        # User, Account, Transaction, TransferIdempotency entities
│   │   ├── security/      # JwtService, JwtAuthenticationFilter, CustomUserDetailsService
│   │   ├── config/        # SecurityConfig (stateless + method-level @PreAuthorize)
│   │   ├── dto/           # Request/response records with bean validation
│   │   └── exception/     # GlobalExceptionHandler, BusinessException
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/V1__init.sql    # Flyway
│   ├── src/test/java/...                # AuthControllerTest, TransferServiceTest, AccountControllerTest
│   ├── Dockerfile                       # multi-stage build
│   └── pom.xml
│
├── android/          # Kotlin client app
│   ├── app/src/main/java/com/yashtony/vaultline/
│   │   ├── data/          # api/, local/, repository/, dto/
│   │   ├── domain/model/  # Account, Transaction, Outcome
│   │   ├── ui/            # navigation/, screen/, viewmodel/, theme/
│   │   ├── di/            # Hilt modules (Network, Database)
│   │   ├── util/          # BiometricHelper
│   │   ├── VaultlineApp.kt
│   │   └── MainActivity.kt
│   └── app/build.gradle.kts
│
├── docker-compose.yml      # API + Postgres in one command
├── .github/workflows/ci.yml
└── README.md
```

## Run it

### Backend (Docker — recommended)

```bash
docker compose up --build
# API on http://localhost:8080 ; Postgres on 5432
```

### Backend (local, with your own Postgres)

```bash
cd backend
mvn spring-boot:run
```

### Run the test suite

```bash
cd backend
mvn verify
```

### Android

Open `android/` in Android Studio (Hedgehog or newer), let Gradle sync, then Run on an emulator. The app is preconfigured to hit `http://10.0.2.2:8080/` so it can reach the backend running on the host machine.

## Try the API by hand

```bash
# 1. Register (auto-creates a checking account seeded with $1000)
curl -s -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"yash@example.com","password":"secretPass123","fullName":"Yash Shah"}'

# 2. List your accounts (use the accessToken from the response above)
curl -s http://localhost:8080/api/accounts -H "Authorization: Bearer $TOKEN"

# 3. Transfer money (Idempotency-Key prevents double-debits on retry)
curl -s -X POST http://localhost:8080/api/transfers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: $(uuidgen)" \
  -H "Content-Type: application/json" \
  -d '{"fromAccountNumber":"VL...","toAccountNumber":"VL...","amount":"49.95","description":"Coffee"}'
```

## API surface

| Method | Path                                          | Auth | Notes                                      |
| ------ | --------------------------------------------- | ---- | ------------------------------------------ |
| POST   | `/api/auth/register`                          | —    | Creates user + seed checking account       |
| POST   | `/api/auth/login`                             | —    | Returns access + refresh tokens            |
| POST   | `/api/auth/refresh`                           | —    | Mints a new access token from a refresh    |
| GET    | `/api/me`                                     | JWT  | Current user info                          |
| GET    | `/api/accounts`                               | JWT  | List accounts owned by the caller          |
| GET    | `/api/accounts/{accountNumber}`               | JWT  | Single account                             |
| GET    | `/api/accounts/{accountNumber}/transactions`  | JWT  | Paginated ledger                           |
| POST   | `/api/transfers`                              | JWT  | `Idempotency-Key` header recommended       |

## License

MIT — see [LICENSE](LICENSE).
