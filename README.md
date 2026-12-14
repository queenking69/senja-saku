# 🌇 Senja Saku — native Android pocket companion for Indonesian Solana users

Built for **Long Tail: Seeker Mobile Apps** (CoinGecko × Superteam × Solana Mobile, deadline 15 Dec 2026 23:59 UTC / 16 Dec 06:59 WIB).

Senja Saku is a **native Android app (Kotlin, no WebView, not a wrapped web app)** that answers one everyday question on your phone, in the currency you actually think in: *"What is my Solana pocket worth in rupiah, and how far is SOL from my target price?"*

![Screen](docs/screenshot-1.png)
![Why](docs/screenshot-2.png)

Demo video (30s): [docs/senja-saku-demo.mp4](docs/senja-saku-demo.mp4)

## What it does

- **Pocket value in IDR:** reads a public Solana wallet balance read-only (`getBalance`) and values it at the live CoinGecko SOL/IDR price.
- **Honest verdict:** `TARGET TERCAPAI` (target reached) / `DEKAT` (within 5%) / `MASIH JAUH` (still far) / `TURUN TAJAM` (24h drop ≥8% — check before you panic) / `DATA KURANG` (data missing — the app abstains instead of inventing numbers).
- **Goal math:** enter a rupiah goal (e.g. Rp5.000.000) and see how much SOL that is at today's price.
- **On-device memory:** wallet, target price, goal and the last pocket value persist in SharedPreferences; each check shows the delta since your last check.
- **Freshness proof:** shows the live Solana slot (`getSlot`) next to every valuation.
- **Safe by design:** public address only. No seed phrase, no private key, no signing, no deposit, no trading. Not financial advice.

This is a different project from our Analytics entry Senja Scout, Consumer entry Senja Tabungan, Trading entry Senja Jaga Posisi, and AI Agents entry Senja Penjaga, per the one-project-per-track rule.

## Build / install

**Installable APK:** https://github.com/queenking69/senja-saku/releases/download/v1.0/senja-saku.apk (v1.0, debug-signed, minSdk 26, SHA256 `5cd28040f1a6d74a38c7c567c9f5fb5e00b90eb671f947470f3a280a53dc00dd`, signature verified with apksigner).

The CI workflow in `docs/ci/build.yml` (copy to `.github/workflows/build.yml` to enable) runs unit tests + `assembleDebug` and uploads the APK as the `senja-saku-apk` artifact. Locally, with Android Studio / JDK 17 + Android SDK 34:

```bash
gradle testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

9 unit tests cover the pocket logic (`Logic.kt`: verdicts, distance, goal math, delta, IDR formatting, abstention).

Live verification (15 Dec 2026): SOL Rp1.049.273 (24h −1.22%, 7d −4.47%), USDC Rp18.388, Solana slot 481536619, verdict MASIH JAUH for a Rp1.300.000 target (+23.90% away).

## How CoinGecko API is used

Core data source: `GET /coins/markets?vs_currency=idr&ids=solana,usd-coin&price_change_percentage=24h,7d`. The IDR price values the pocket; the 24h change drives the TURUN TAJAM guard; the 7d change gives weekly context. CoinGecko is attributed in the app UI. No API key required (public API).

## How Solana is used

Live Solana mainnet JSON-RPC, read-only: `getBalance` for the wallet's SOL and `getSlot` as a freshness proof displayed with every check. Built as a native Android app for the Solana dApp Store / Seeker form factor; it never asks for a seed/private key and never signs a transaction.
