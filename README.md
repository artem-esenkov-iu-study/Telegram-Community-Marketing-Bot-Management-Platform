# Telegram Community Marketing Bot Management Platform

This local, single-operator application manages Telegram bots and communities. An operator can verify a bot, assign it to a community, send a message from the community details page and check the dashboard. The dashboard assistant answers questions about the same stored data.

The project started in **Project Java and Web Development (DLBCSPJWD01)** at IU and was extended for **Project Software Engineering (DLBCSPSE01)**.

## Local deployment

Use a private workstation. The API has no user login, per-user permissions or request quotas. Keep it on loopback. The Windows startup form supplies settings to the backend process. It does not authenticate users.

### 1. Prepare the environment

Install JDK 21, Apache Maven 3.9, PostgreSQL and Node.js 24 with npm. Check `java -version`, `mvn -version`, `node -v` and `npm -v`. The first build needs access to dependency repositories. Use an installed Maven because this checkout lacks the wrapper configuration.

Clone the repository or extract the project archive. Start in the directory containing `pom.xml` and `Start-IU.ps1`.

```sh
git clone https://github.com/artem-esenkov-iu-study/Telegram-Community-Marketing-Bot-Management-Platform.git
cd Telegram-Community-Marketing-Bot-Management-Platform
```

Start PostgreSQL on port 5432. For a fresh installation, run this statement once in a PostgreSQL query tool connected to an existing database.

```sql
CREATE DATABASE "Telegram-Community-Marketing-Bot-Management-Platform";
```

Hibernate uses `ddl-auto=update` and the database role needs permission to create and update tables. Back up existing data before upgrading. An older installation may still contain legacy plaintext columns. Schema updates alone do not guarantee migration or removal of old tokens. Use a fresh demo database if the old schema has not been reviewed.

### 2. Prepare the encryption key

For an existing database, reuse the original `BOT_ENCRYPTION_KEY`. Replacing it prevents decryption of previously saved tokens. Keep a backup in a password manager separate from the database.

For a **new database only**, generate a random 32-byte key once in a private PowerShell window. Save the Base64 output securely. Keep it out of screenshots and Git.

```powershell
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($key) } finally { $rng.Dispose() }
[Convert]::ToBase64String($key)
```

### 3. Start the backend

**Windows launcher.** From PowerShell in the project root, run the following command.

```powershell
.\Start-IU.ps1
```

The launcher uses the database above at `localhost:5432` with role `postgres`. Enter its password and the saved Base64 key. Leave the optional Gemini field empty for a local-only assistant, even if the parent shell has a Gemini key. Click **Start backend** and keep the terminal open.

**Manual startup.** For another PostgreSQL role, another OS or an IDE, supply the following variables to the backend process and run `mvn spring-boot:run` in the project root. Keep the placeholders in `src/main/resources/application.properties` unchanged.

| Variable | Value |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/Telegram-Community-Marketing-Bot-Management-Platform` |
| `DB_USERNAME` | PostgreSQL role for this database |
| `DB_PASSWORD` | Password for the role |
| `BOT_ENCRYPTION_KEY` | Saved Base64 encryption key |
| `GEMINI_API_KEY` | Optional server-side key for classifying unfamiliar questions |
| `SERVER_ADDRESS` | Defaults to `127.0.0.1`. Keep this default for local use. |

[Backend health](http://127.0.0.1:8080/health) should return `OK`. Check [dashboard statistics](http://127.0.0.1:8080/dashboard/stats) separately to exercise database access.

### 4. Start the frontend

In a second terminal at the project root, run these commands. Repeat `npm ci` only for a fresh installation or after dependencies change.

```sh
cd frontend
npm ci
npm run dev -- --port 5173 --strictPort
```

Open [the application](http://localhost:5173). The frontend calls `http://localhost:8080`. Use the exact frontend origin above because the assistant controller restricts browser requests to it. A different port or hostname can cause a connection error. To check the phone layout, use browser device emulation. A phone's localhost refers to the phone itself.

Stop each process with Ctrl+C in its terminal. On subsequent runs start PostgreSQL, the backend with the same encryption key, and the frontend.

## Using the application

### Bots and communities

Create a dedicated test bot with `/newbot` in Telegram's BotFather. Enter its username and token in the local bot form. The backend checks the identity through Telegram's `getMe` when creating a bot or changing its username or token. It encrypts saved tokens using AES-256-GCM. API responses expose a token configuration flag and omit token values.

Create a community with its Telegram chat ID. New communities start with a member count of zero. Assign the bot in the panel. Separately add the bot to the Telegram chat and grant posting permission. The panel assignment alone cannot do this. To send a real message, open the community details page, select an active bot, review the destination and send only to an authorized test chat.

### Dashboard assistant

Open the floating assistant button. The chat uses a compact desktop window and a full-screen layout on small screens. Choose **Total subscribers**, **Active bots**, **Active communities** or **Quick summary**. After a response, use **Quick questions** to choose another topic or **Back to chat** to return. History and drafts stay in memory while navigating within the layout and disappear on reload.

Subscription totals sum stored community member counts, including inactive communities. Someone in multiple communities can count more than once. Opening community details triggers a refresh through an active linked bot with a configured token. If Telegram is unavailable, the last saved count remains. Asking the assistant reads the database without triggering a Telegram refresh. Campaign statistics, historical trends, unique users and individual community figures are outside the assistant's scope. The assistant cannot send messages or edit records.

### How questions are processed

React sends one question to the Spring Boot controller. The backend normalizes case, punctuation and spaces, then checks English rules. A matching rule needs no Gemini call. On a rule miss the service checks an in-memory Caffeine cache. Concurrent identical normalized questions can share a classification in progress.

With a configured key, an uncached question may be sent to Gemini with classification instructions and a fixed list of allowed topics. **Never type credentials or personal data into chat.** The application does not append dashboard records, bot tokens or conversation history to the question. The backend validates the returned topic and builds the answer from current PostgreSQL data through `DashboardService`.

Caffeine retains normalized questions and supported topics for up to 48 hours after insertion, with a limit of 10,000 entries. It stores no dashboard totals. Different wording can still cause separate calls. Unsupported classifications and failed requests are not cached. Restarting the backend clears the cache and counters.

- `LOCAL` indicates a rule match.
- `CACHE` indicates reuse of a saved topic.
- `SHARED` indicates reuse of another request's classification.
- `GEMINI` indicates a valid model classification, which can include `UNSUPPORTED`.
- `FALLBACK` indicates that no classification was available, for example when the key is absent or the provider fails.

## Verification

Run the following checks from the project root. Backend tests use mock HTTP responses and do not require live Telegram or Gemini credentials.

```sh
mvn test
cd frontend
npm run lint
npm run build
```

On Windows, run `.\Start-IU.ps1 -SelfTest` from the root to check encryption key format handling without opening the form. The frontend build writes to `frontend/dist`. Serving these static files alone does not start the API.

For a local smoke test, open [assistant metrics](http://127.0.0.1:8080/assistant/metrics), note `geminiAttempts`, and try all four quick questions. Compare the answers with the dashboard. Each should report `LOCAL` and the attempt counter should stay unchanged if no other requests are running. Repeating a rule match still returns `LOCAL`. A cache hit requires a previously classified question outside the rules.

```powershell
$body = @{ question = "How many active bots do I have?" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8080/assistant/ask" -ContentType "application/json" -Body $body
```

Blank questions and questions longer than 500 characters should return HTTP 400. Validation can reject a request before the service records it. The metrics endpoint reports aggregate counts and mean service time. A fallback can be a successful HTTP response, so check the source as well as the failure count.

## Troubleshooting

- **Backend fails to start.** Check Maven's JDK, database name, role privileges, password, key format and port 8080. A valid key length does not prove that the key matches existing records.
- **No data in the browser.** Verify both backend URLs, check that port 5173 is free and open the exact localhost address above.
- **Only quick questions work.** This is expected without Gemini. For external classification, check the backend key, configured model, network and quota. Never put keys in frontend code or logs.
- **Telegram delivery fails.** Check the bot status, chat ID, assignment and Telegram permissions. Keep the development-only test endpoint disabled for normal use.

## Scope and limitations

This prototype targets a small local dataset. Each supported question fetches current dashboard statistics, including a scan of community records. A larger deployment would need database aggregation, access controls, request limits and a review of data retention before shared use.

## Author

Artem Esenkov, IU14096930

Project Software Engineering (DLBCSPSE01), IU International University of Applied Sciences

