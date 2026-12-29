package com.rrgindia.app.data

/**
 * Authoritative mapping of all 25 requested clean sector display names
 * (strictly without "Nifty") to official NSE/Nifty Indices names,
 * Yahoo Finance tickers (when historical OHLC exists), TradingView symbols,
 * and liquid heavyweight constituent stocks for swing/positional research.
 */
object IndexCatalog {

    val sectors: List<SectorInfo> = listOf(
        SectorInfo(
            "auto", "Auto", "NIFTY AUTO", "^CNXAUTO", "NSE:CNXAUTO",
            listOf("M&M", "MARUTI", "BAJAJ-AUTO", "EICHERMOT", "TVSMOTOR"),
            0.40, 0.145, 0.095, 0.0022
        ),
        SectorInfo(
            "bank", "Bank", "NIFTY BANK", "^NSEBANK", "NSE:BANKNIFTY",
            listOf("HDFCBANK", "ICICIBANK", "SBIN", "AXISBANK", "KOTAKBANK"),
            1.30, 0.125, 0.065, 0.0014
        ),
        SectorInfo(
            "pvtbank", "Private Bank", "NIFTY PRIVATE BANK", null, "NSE:NIFTY_PVT_BANK",
            listOf("HDFCBANK", "ICICIBANK", "AXISBANK", "KOTAKBANK", "INDUSINDBK"),
            1.65, 0.120, 0.068, 0.0012
        ),
        SectorInfo(
            "psubank", "PSU Bank", "NIFTY PSU BANK", "^CNXPSUBANK", "NSE:CNXPSUBANK",
            listOf("SBIN", "BANKBARODA", "PNB", "CANBK", "UNIONBANK"),
            0.15, 0.165, 0.130, 0.0028
        ),
        SectorInfo(
            "it", "IT", "NIFTY IT", "^CNXIT", "NSE:CNXIT",
            listOf("TCS", "INFY", "HCLTECH", "TECHM", "PERSISTENT"),
            3.10, 0.140, 0.105, -0.0005
        ),
        SectorInfo(
            "pharma", "Pharma", "NIFTY PHARMA", "^CNXPHARMA", "NSE:CNXPHARMA",
            listOf("SUNPHARMA", "CIPLA", "DRREDDY", "DIVISLAB", "LUPIN"),
            5.50, 0.135, 0.088, 0.0019
        ),
        SectorInfo(
            "fmcg", "FMCG", "NIFTY FMCG", "^CNXFMCG", "NSE:CNXFMCG",
            listOf("ITC", "HINDUNILVR", "NESTLEIND", "BRITANNIA", "TATACONSUM"),
            3.75, 0.115, 0.062, -0.0004
        ),
        SectorInfo(
            "metal", "Metal", "NIFTY METAL", "^CNXMETAL", "NSE:CNXMETAL",
            listOf("TATASTEEL", "JSWSTEEL", "HINDALCO", "VEDL", "JINDALSTEL"),
            0.85, 0.175, 0.125, 0.0024
        ),
        SectorInfo(
            "energy", "Energy", "NIFTY ENERGY", "^CNXENERGY", "NSE:CNXENERGY",
            listOf("RELIANCE", "NTPC", "POWERGRID", "ONGC", "TATAPOWER"),
            2.05, 0.130, 0.082, 0.0008
        ),
        SectorInfo(
            "oilgas", "Oil & Gas", "NIFTY OIL & GAS", null, "NSE:NIFTY_OIL_AND_GAS",
            listOf("RELIANCE", "ONGC", "BPCL", "IOC", "GAIL"),
            2.45, 0.138, 0.085, 0.0005
        ),
        SectorInfo(
            "realty", "Realty", "NIFTY REALTY", "^CNXREALTY", "NSE:CNXREALTY",
            listOf("DLF", "GODREJPROP", "OBEROIRLTY", "LODHA", "PRESTIGE"),
            4.55, 0.180, 0.145, 0.0026
        ),
        SectorInfo(
            "media", "Media", "NIFTY MEDIA", null, "NSE:CNXMEDIA",
            listOf("SUNTV", "ZEEL", "PVRINOX", "NETWORK18", "SAREGAMA"),
            2.95, 0.155, 0.110, -0.0018
        ),
        SectorInfo(
            "finserv", "Financial Services", "NIFTY FINANCIAL SERVICES", "NIFTY_FIN_SERVICE.NS", "NSE:CNXFINANCE",
            listOf("HDFCBANK", "ICICIBANK", "BAJFINANCE", "BAJAJFINSV", "SHRIRAMFIN"),
            1.05, 0.128, 0.072, 0.0017
        ),
        SectorInfo(
            "healthcare", "Healthcare", "NIFTY HEALTHCARE", null, "NSE:NIFTY_HEALTHCARE",
            listOf("SUNPHARMA", "APOLLOHOSP", "MAXHEALTH", "CIPLA", "DIVISLAB"),
            5.20, 0.132, 0.084, 0.0018
        ),
        SectorInfo(
            "consdur", "Consumer Durables", "NIFTY CONSUMER DURABLES", null, "NSE:NIFTY_CONSR_DURBL",
            listOf("TITAN", "HAVELLS", "DIXON", "VOLTAS", "BLUESTARCO"),
            4.90, 0.148, 0.092, 0.0015
        ),
        SectorInfo(
            "chemicals", "Chemicals", "NIFTY CHEMICALS", null, null,
            listOf("PIDILITIND", "SRF", "PIIND", "UPL", "DEEPAKNTR"),
            3.50, 0.150, 0.098, -0.0008
        ),
        SectorInfo(
            "infra", "Infrastructure", "NIFTY INFRASTRUCTURE", "^CNXINFRA", "NSE:CNXINFRA",
            listOf("LT", "RELIANCE", "BHARTIARTL", "NTPC", "ADANIPORTS"),
            0.60, 0.142, 0.095, 0.0021
        ),
        SectorInfo(
            "cement", "Cement", "NIFTY CEMENT", null, null,
            listOf("ULTRACEMCO", "AMBUJACEM", "SHREECEM", "DALBHARAT", "JKCEMENT"),
            4.20, 0.136, 0.080, 0.0006
        ),
        SectorInfo(
            "power", "Power", "NIFTY POWER", null, null,
            listOf("NTPC", "POWERGRID", "TATAPOWER", "JSWENERGY", "ADANIPOWER"),
            0.05, 0.158, 0.118, 0.0025
        ),
        SectorInfo(
            "capgoods", "Capital Goods", "NIFTY CAPITAL GOODS", null, null,
            listOf("LT", "SIEMENS", "ABB", "CGPOWER", "CUMMINSIND"),
            0.35, 0.160, 0.115, 0.0029
        ),
        SectorInfo(
            "telecom", "Telecom", "NIFTY TELECOMMUNICATIONS", null, null,
            listOf("BHARTIARTL", "BHARTIHEXA", "TATACOMM", "INDUSTOWER", "IDEA"),
            5.80, 0.144, 0.096, 0.0020
        ),
        SectorInfo(
            "defence", "Defence", "NIFTY INDIA DEFENCE", null, "NSE:NIFTY_IND_DEFENCE",
            listOf("HAL", "BEL", "SOLARINDS", "MAZDOCK", "BDL"),
            5.05, 0.172, 0.140, 0.0033
        ),
        SectorInfo(
            "pse", "PSE", "NIFTY PSE", "^CNXPSE", "NSE:CNXPSE",
            listOf("NTPC", "POWERGRID", "ONGC", "COALINDIA", "BEL"),
            1.90, 0.146, 0.102, 0.0016
        ),
        SectorInfo(
            "mnc", "MNC", "NIFTY MNC", "^CNXMNC", "NSE:CNXMNC",
            listOf("MARUTI", "HINDUNILVR", "NESTLEIND", "SIEMENS", "ABB"),
            3.95, 0.118, 0.068, 0.0001
        ),
        SectorInfo(
            "services", "Services", "NIFTY SERVICES SECTOR", null, "NSE:CNXSERVICE",
            listOf("HDFCBANK", "ICICIBANK", "TCS", "BHARTIARTL", "ADANIPORTS"),
            4.75, 0.126, 0.070, 0.0013
        )
    )

    val benchmarks: List<BenchmarkInfo> = listOf(
        BenchmarkInfo("nifty50", "Nifty 50", "NIFTY 50", "^NSEI", "NSE:NIFTY", 0.000, 0.0, 0.00120),
        BenchmarkInfo("smallcap100", "Nifty Smallcap 100", "NIFTY SMALLCAP 100", null, "NSE:CNXSMALLCAP", 0.055, 1.1, 0.00180),
        BenchmarkInfo("midcap100", "Nifty Midcap 100", "NIFTY MIDCAP 100", null, "NSE:CNXMIDCAP", 0.040, 0.7, 0.00190),
        BenchmarkInfo("midsmall400", "Nifty MidSmallcap 400", "NIFTY MIDSMALLCAP 400", null, null, 0.046, 0.9, 0.00185),
        BenchmarkInfo("nifty500", "Nifty 500", "NIFTY 500", "^CRSLDX", "NSE:CNX500", 0.015, 0.4, 0.00140),
        BenchmarkInfo("microcap250", "Nifty Microcap 250", "NIFTY MICROCAP 250", null, null, 0.072, 1.8, 0.00210),
        BenchmarkInfo("niftysme", "Nifty SME", "NIFTY SME EMERGE", null, null, 0.088, 2.3, 0.00240)
    )

    val defaultBenchmark: BenchmarkInfo = benchmarks.first()

    fun findBenchmark(id: String): BenchmarkInfo =
        benchmarks.firstOrNull { it.id == id } ?: defaultBenchmark
}
