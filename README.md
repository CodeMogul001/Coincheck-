# Coincheck

**Coincheck** is a consumer-focused Solana token safety checker built for the **Long Tail Solana Hackathon (Consumer Apps track)**. Paste any Solana SPL token mint address and get an instant, plain-English safety verdict (**Safe**, **Caution**, or **Avoid**) with a 0–100 score, transparent risk breakdown, one-tap text summary copy, and a downloadable PNG report card.

---

## Download Coincheck for Android

Get Coincheck directly on your Android device.

Download the latest APK:

- **[Download Coincheck APK](https://github.com/OWNER/REPO/releases/latest)** *(replace `OWNER/REPO` with your GitHub repository path after pushing)*
- **[View All Releases & Previous Versions](https://github.com/OWNER/REPO/releases)**

### Installation instructions:

1. Open the latest GitHub Release.
2. Download `Coincheck.apk`.
3. Open the downloaded APK on your Android phone.
4. Allow installation from this source if Android requests permission.
5. Complete installation.
6. Open Coincheck and start checking Solana tokens.

**Supported Android version:** Android 7.0 (API 24) and higher.

---

## How CoinGecko & Solana Are Used

For every Solana token address submitted, Coincheck queries two **CoinGecko Pro Onchain API** endpoints (via the Coincheck backend proxy) alongside live Solana RPC & security checks:

1. **`GET /api/v3/onchain/networks/solana/tokens/{address}/info`**
   - Retrieves token name, symbol, logo URL, GeckoTerminal `gt_score`, `mint_authority`, `freeze_authority`, `is_honeypot`, holder count, top 10 holder distribution (`top_10`), and developer holding percentage.
2. **`GET /api/v3/onchain/networks/solana/tokens/{address}?include=top_pools`**
   - Retrieves total USD liquidity (`total_reserve_in_usd`) and top Solana DEX pool attributes (`pool_created_at`, `reserve_in_usd`, and 24-hour `buys` / `sells` transaction counts).
3. **Live Solana Mainnet RPC & Token Security Checks**
   - Verifies live SPL / Token-2022 `mintAuthority`, `freezeAuthority`, and transferability flags so security indicators remain accurate even when third-party metadata fields are `"unknown"`.

### Safety Scoring Logic

Coincheck starts at **100 points** and applies transparent deductions:

- **Honeypot true:** `-50`
- **Mint authority active:** `-40`
- **Freeze authority active:** `-30`
- **GT Score < 40:** `-30` (or `< 70`: `-15`)
- **Top 10 holders > 50%:** `-25` (or `> 30%`: `-10`)
- **Liquidity < $10k:** `-20` (or `< $50k`: `-8`)
- **Developer holding > 15%:** `-15`
- **Pool younger than 2 days:** `-15` (or `< 7 days`: `-5`)
- **24h sells significantly higher than buys:** `-10`

**Verdict mapping:** `< 40` = **Avoid**, `< 70` = **Caution**, `70–100` = **Safe**. If honeypot, mint authority, freeze authority or liquidity data is missing, the best possible verdict is **Caution**.

> *Disclaimer: The safety score and verdict labels are Coincheck's own rule-based logic and are not CoinGecko API fields. Always DYOR.*

---

## Production Backend Setup (Keeps CoinGecko Key Off the APK)

The `backend/` directory contains a zero-dependency Node.js 20 server (`server.mjs`) and Vercel serverless route (`api/token/[address].js`) that proxies CoinGecko Pro so `COINGECKO_API_KEY` stays strictly on your server:

1. Deploy `backend/` to Vercel, Railway, Render, Fly.io, or Cloud Run.
2. Set the server environment variable:
   ```env
   COINGECKO_API_KEY=your_coingecko_pro_api_key
   ```
3. Note your deployed HTTPS URL (for example `https://coincheck-api.example.com`) and configure it as `COINCHECK_API_BASE_URL` in GitHub Actions (see below).

---

## GitHub Actions Automated Releases & Signing Secrets

The release workflow template is stored at `ci/android-release.yml` (kept outside `.github/workflows/` so AI Studio can push commits without requiring GitHub `workflows` OAuth permission).

To activate automated releases on GitHub, copy or move `ci/android-release.yml` to `.github/workflows/android-release.yml` directly in your GitHub repository (via **Add file** on GitHub or after cloning locally). Once enabled, pushing any version tag (`v*`) automatically tests, builds, signs, and publishes `Coincheck.apk` and `Coincheck.aab` to GitHub Releases.

### 1. Generate a Release Keystore (Once, Locally)

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

Encode the keystore to Base64 (never commit `.jks` files to Git):

```bash
base64 -w 0 my-upload-key.jks
```

### 2. Configure GitHub Repository Secrets

In your GitHub repository go to **Settings → Secrets and variables → Actions** and add:

| Secret Name | Description |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of `my-upload-key.jks` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |
| `COINCHECK_API_BASE_URL` | Deployed HTTPS backend proxy URL (e.g. `https://coincheck-api.example.com`) |

### 3. Publish a Release

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions will build `Coincheck.apk` and `Coincheck.aab`, verify the APK release signature, and attach both files to the `v1.0.0` GitHub Release.
