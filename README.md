# RRG India — Android Sector Rotation App

TradingView-inspired native Android app (**Kotlin + Jetpack Compose + Material 3 + Home Screen Widgets**) for tracking Indian stock market sector rotation using a standardized **Relative Rotation Graph (RRG)**.

## Features
- **25 Clean Sector Names** (UI never displays `"Nifty"` for sectors): Auto, Bank, Private Bank, PSU Bank, IT, Pharma, FMCG, Metal, Energy, Oil & Gas, Realty, Media, Financial Services, Healthcare, Consumer Durables, Chemicals, Infrastructure, Cement, Power, Capital Goods, Telecom, Defence, PSE, MNC, Services.
- **7 Benchmarks**: `Nifty 50` *(default)*, `Nifty Smallcap 100`, `Nifty Midcap 100`, `Nifty MidSmallcap 400`, `Nifty 500`, `Nifty Microcap 250`, `Nifty SME` (`NIFTY SME EMERGE`).
- **4-Quadrant Interactive RRG Chart**: Leading (top-right, `#26A69A`), Weakening (bottom-right, `#F59E0B`), Lagging (bottom-left, `#EF5350`), Improving (top-left, `#2962FF`) with pinch-zoom, pan, tapered tails (5–8 periods), direction arrows, and tap-to-inspect sparkline.
- **Weekly default / Daily optional** timeframes + **animated rotation playback slider** (15-period history).
- **Adaptive Layout**:
  - **Samsung Galaxy S21 FE** (`< 840dp`): Compact tabbed mobile view (`RRG Chart`, `Signals`, `Table`, `Widgets`)
  - **Samsung Galaxy Tab S9** (`>= 840dp`): TradingView-style split-pane workspace (62% chart + 38% live Inspector/Signals/Table/Widgets)
- **Live Auto-Refresh + IST Market Clock**: Configurable `Off`, `1m`, `5m`, `15m` polling during NSE hours (`09:15–15:30 IST`, Mon–Fri) using `nseindia.com/api/allIndices` live intraday quote overlay or custom JSON feed URL.
- **Swing to Positional Signals**: `TradeSignalsEngine` classifies every sector (`Positional Buy Focus`, `Swing Early Entry`, `Hold / Trail SL`, `Trim / Book Profit`, `Avoid`), detects fresh crossovers (`NEW → LEAD`, `NEW → IMP`), and lists top liquid NSE constituent stocks for research.
- **Sortable Sector Table** + **Dark Mode (default)** and Light Mode toggle.
- **3 Android Home Screen Widgets**:
  1. `Leading Sectors` (`4×2`)
  2. `Improving Sectors` (`4×2`)
  3. `Mini RRG Chart` (`3×3` high-DPI Canvas Bitmap renderer)

## Internal NSE / TradingView / Yahoo Mapping
| Display Name | Official NSE Index | TradingView Symbol | Yahoo Finance History |
|---|---|---|---|
| Auto | NIFTY AUTO | `NSE:CNXAUTO` | `^CNXAUTO` |
| Bank | NIFTY BANK | `NSE:BANKNIFTY` | `^NSEBANK` |
| Private Bank | NIFTY PRIVATE BANK | `NSE:NIFTY_PVT_BANK` | — (use NSE/feed) |
| PSU Bank | NIFTY PSU BANK | `NSE:CNXPSUBANK` | `^CNXPSUBANK` |
| IT | NIFTY IT | `NSE:CNXIT` | `^CNXIT` |
| Pharma | NIFTY PHARMA | `NSE:CNXPHARMA` | `^CNXPHARMA` |
| FMCG | NIFTY FMCG | `NSE:CNXFMCG` | `^CNXFMCG` |
| Metal | NIFTY METAL | `NSE:CNXMETAL` | `^CNXMETAL` |
| Energy | NIFTY ENERGY | `NSE:CNXENERGY` | `^CNXENERGY` |
| Oil & Gas | NIFTY OIL & GAS | `NSE:NIFTY_OIL_AND_GAS` | — |
| Realty | NIFTY REALTY | `NSE:CNXREALTY` | `^CNXREALTY` |
| Media | NIFTY MEDIA | `NSE:CNXMEDIA` | — |
| Financial Services | NIFTY FINANCIAL SERVICES | `NSE:CNXFINANCE` | `NIFTY_FIN_SERVICE.NS` |
| Healthcare | NIFTY HEALTHCARE | `NSE:NIFTY_HEALTHCARE` | — |
| Consumer Durables | NIFTY CONSUMER DURABLES | `NSE:NIFTY_CONSR_DURBL` | — |
| Chemicals | NIFTY CHEMICALS | — | — |
| Infrastructure | NIFTY INFRASTRUCTURE | `NSE:CNXINFRA` | `^CNXINFRA` |
| Cement | NIFTY CEMENT | — | — |
| Power | NIFTY POWER | — | — |
| Capital Goods | NIFTY CAPITAL GOODS | — | — |
| Telecom | NIFTY TELECOMMUNICATIONS | — | — |
| Defence | NIFTY INDIA DEFENCE | `NSE:NIFTY_IND_DEFENCE` | — |
| PSE | NIFTY PSE | `NSE:CNXPSE` | `^CNXPSE` |
| MNC | NIFTY MNC | `NSE:CNXMNC` | `^CNXMNC` |
| Services | NIFTY SERVICES SECTOR | `NSE:CNXSERVICE` | — |

## Data Sources
1. **Built-in Demo EOD seed** (`DEMO EOD`): Works immediately offline on first launch so all 25 sectors, 7 benchmarks, playback, and widgets render cleanly.
2. **Direct `niftyindices.com` historical API**: Tap the Refresh button in the top bar (best-effort; direct mobile requests may occasionally be rate-limited by Akamai).
3. **Custom EOD JSON Feed (Recommended for Production)**: Open Settings and enter a cached JSON URL serving `{ "dates": [...], "benchmarks": {...}, "sectors": {...} }` (e.g., updated daily after 4:00 PM IST via a scheduled GitHub Action or backend).
4. **Offline CSV parser** (`NiftyIndicesClient.parseCsv`) included for `niftyindices.com` Historical Data CSVs.

## Build APK Locally
Open `/home/antigravity/RRGIndia` in Android Studio (Ladybug+ / JDK 17+) and run:
```bash
gradle assembleDebug
```
The debug APK outputs to `app/build/outputs/apk/debug/app-debug.apk`.
To run unit tests:
```bash
gradle testDebugUnitTest
```
