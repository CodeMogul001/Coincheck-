package com.example.data

import com.example.BuildConfig
import com.example.model.TokenMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class MissingApiKeyException(message: String) : Exception(message)

class CoinGeckoApiException(
    val statusCode: Int?,
    message: String,
    val isDemoKeyMismatch: Boolean = false
) : Exception(message)

class CoinGeckoRepository(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val securityClient: SolanaSecurityClient = SolanaSecurityClient(),
    private val backendBaseUrlProvider: () -> String = { BuildConfig.COINCHECK_API_BASE_URL },
    private val apiKeyProvider: () -> String = { BuildConfig.COINGECKO_API_KEY }
) {

    suspend fun fetchTokenMetrics(rawAddress: String): Result<TokenMetrics> = withContext(Dispatchers.IO) {
        val address = rawAddress.trim()
        if (!SOLANA_ADDRESS_REGEX.matches(address)) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid Solana token address (32–44 Base58 characters).")
            )
        }

        val backendBaseUrl = backendBaseUrlProvider().trim().trimEnd('/')
        if (backendBaseUrl.isNotEmpty() &&
            !backendBaseUrl.equals("null", ignoreCase = true) &&
            !backendBaseUrl.equals("UNSET", ignoreCase = true) &&
            backendBaseUrl != "YOUR_COINCHECK_API_BASE_URL"
        ) {
            if (isDisallowedLocalUrl(backendBaseUrl)) {
                return@withContext Result.failure(
                    CoinGeckoApiException(
                        null,
                        "Production backend URL must be a public HTTPS endpoint, not localhost."
                    )
                )
            }
            return@withContext fetchFromProductionBackend(backendBaseUrl, address)
        }

        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() ||
            apiKey.equals("UNSET", ignoreCase = true) ||
            apiKey == "YOUR_COINGECKO_API_KEY"
        ) {
            return@withContext Result.failure(
                MissingApiKeyException(
                    "Coincheck API service is not configured. Set COINCHECK_API_BASE_URL for production backend connectivity, or COINGECKO_API_KEY in AI Studio Secrets for local preview."
                )
            )
        }

        try {
            val (infoResult, tokenResult, securitySupplement) = coroutineScope {
                val infoDeferred = async {
                    fetchCoinGeckoEndpoint(
                        path = "/onchain/networks/solana/tokens/$address/info",
                        apiKey = apiKey
                    )
                }
                val tokenDeferred = async {
                    fetchCoinGeckoEndpoint(
                        path = "/onchain/networks/solana/tokens/$address?include=top_pools",
                        apiKey = apiKey
                    )
                }
                val securityDeferred = async {
                    securityClient.fetchSecuritySupplement(address)
                }
                Triple(infoDeferred.await(), tokenDeferred.await(), securityDeferred.await())
            }

            // Surface auth or rate-limit errors immediately if either call hit them
            val criticalFailure = listOf(infoResult, tokenResult)
                .mapNotNull { it.exceptionOrNull() as? CoinGeckoApiException }
                .firstOrNull { it.statusCode in listOf(401, 403, 429) }
            if (criticalFailure != null) {
                return@withContext Result.failure(criticalFailure)
            }

            val infoJson = infoResult.getOrNull()
            val tokenJson = tokenResult.getOrNull()

            if (infoJson == null && tokenJson == null) {
                val err = tokenResult.exceptionOrNull() ?: infoResult.exceptionOrNull()
                    ?: CoinGeckoApiException(null, "Unable to fetch token data from CoinGecko.")
                return@withContext Result.failure(err)
            }

            val metrics = parseMetrics(
                requestedAddress = address,
                infoJson = infoJson,
                tokenJson = tokenJson,
                securitySupplement = securitySupplement
            )
            Result.success(metrics)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchFromProductionBackend(
        backendBaseUrl: String,
        address: String
    ): Result<TokenMetrics> {
        return try {
            val (proxyResult, securitySupplement) = coroutineScope {
                val proxyDeferred = async {
                    executeBackendGet("$backendBaseUrl/api/token/$address")
                }
                val securityDeferred = async {
                    securityClient.fetchSecuritySupplement(address)
                }
                proxyDeferred.await() to securityDeferred.await()
            }

            val payload = proxyResult.getOrElse { return Result.failure(it) }
            val infoJson = payload.optJSONObject("info")
            val tokenJson = payload.optJSONObject("token")

            if (infoJson == null && tokenJson == null) {
                return Result.failure(
                    CoinGeckoApiException(null, "Backend returned an incomplete token response.")
                )
            }

            val metrics = parseMetrics(
                requestedAddress = address,
                infoJson = infoJson,
                tokenJson = tokenJson,
                securitySupplement = securitySupplement
            )
            Result.success(metrics)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun executeBackendGet(url: String): Result<JSONObject> {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverError = runCatching {
                        JSONObject(bodyString).optString("error", "")
                    }.getOrDefault("")
                    val message = when {
                        serverError.isNotBlank() -> serverError
                        response.code == 404 -> "Token not found on Solana via CoinGecko Onchain API."
                        response.code == 429 -> "Rate limit reached. Please wait a moment and try again."
                        response.code in 500..599 -> "Coincheck backend service is temporarily unavailable."
                        else -> "Backend request failed (HTTP ${response.code})."
                    }
                    return Result.failure(CoinGeckoApiException(response.code, message))
                }
                if (bodyString.isBlank()) {
                    return Result.failure(CoinGeckoApiException(response.code, "Empty response from backend service."))
                }
                Result.success(JSONObject(bodyString))
            }
        } catch (_: IOException) {
            Result.failure(
                CoinGeckoApiException(
                    null,
                    "Unable to reach Coincheck backend service. Check your internet connection."
                )
            )
        } catch (e: Exception) {
            Result.failure(
                CoinGeckoApiException(null, "Failed to read backend response: ${e.message ?: "unknown error"}")
            )
        }
    }

    private fun isDisallowedLocalUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        return lower.contains("://localhost") ||
            lower.contains("://127.0.0.1") ||
            lower.contains("://10.0.2.2")
    }

    private fun fetchCoinGeckoEndpoint(path: String, apiKey: String): Result<JSONObject> {
        val proResult = executeGet(
            url = "$PRO_BASE_URL$path",
            headerName = "x-cg-pro-api-key",
            apiKey = apiKey
        )
        val proError = proResult.exceptionOrNull() as? CoinGeckoApiException
        if (proError?.isDemoKeyMismatch == true) {
            return executeGet(
                url = "$DEMO_BASE_URL$path",
                headerName = "x-cg-demo-api-key",
                apiKey = apiKey
            )
        }
        return proResult
    }

    private fun executeGet(url: String, headerName: String, apiKey: String): Result<JSONObject> {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header(headerName, apiKey)
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val isDemoMismatch = (response.code in listOf(400, 401, 403)) &&
                        (bodyString.contains("Demo API key", ignoreCase = true) ||
                            bodyString.contains("10010") ||
                            bodyString.contains("10011"))
                    val friendlyMessage = when (response.code) {
                        401, 403 -> "Invalid or unauthorized CoinGecko API key. Check COINGECKO_API_KEY in Secrets."
                        404 -> "Token not found on Solana via CoinGecko Onchain API. Verify the address and try again."
                        429 -> "CoinGecko API rate limit reached. Please wait a moment and try again."
                        else -> "CoinGecko API returned HTTP ${response.code}. Please try again."
                    }
                    return Result.failure(
                        CoinGeckoApiException(
                            statusCode = response.code,
                            message = friendlyMessage,
                            isDemoKeyMismatch = isDemoMismatch
                        )
                    )
                }
                if (bodyString.isBlank()) {
                    return Result.failure(CoinGeckoApiException(response.code, "Empty response from CoinGecko API."))
                }
                Result.success(JSONObject(bodyString))
            }
        } catch (e: IOException) {
            Result.failure(CoinGeckoApiException(null, "Network error reaching CoinGecko API. Check your connection."))
        } catch (e: Exception) {
            Result.failure(CoinGeckoApiException(null, "Failed to parse CoinGecko response: ${e.message ?: "unknown error"}"))
        }
    }

    internal fun parseMetrics(
        requestedAddress: String,
        infoJson: JSONObject?,
        tokenJson: JSONObject?,
        securitySupplement: SolanaSecuritySupplement = SolanaSecuritySupplement()
    ): TokenMetrics {
        val infoAttrs = infoJson?.optJSONObject("data")?.optJSONObject("attributes")
        val tokenAttrs = tokenJson?.optJSONObject("data")?.optJSONObject("attributes")
        val included = tokenJson?.optJSONArray("included") ?: JSONArray()

        val name = firstNonBlank(
            infoAttrs?.optStringNullable("name"),
            tokenAttrs?.optStringNullable("name"),
            "Unknown Token"
        ) ?: "Unknown Token"

        val symbol = firstNonBlank(
            infoAttrs?.optStringNullable("symbol"),
            tokenAttrs?.optStringNullable("symbol"),
            "TOKEN"
        ) ?: "TOKEN"

        val imageUrl = firstNonBlank(
            infoAttrs?.optJSONObject("image")?.optStringNullable("large"),
            infoAttrs?.optStringNullable("image_url"),
            infoAttrs?.optJSONObject("image")?.optStringNullable("small"),
            tokenAttrs?.optStringNullable("image_url")
        )

        val priceUsd = tokenAttrs?.optDoubleFlexible("price_usd")
        val gtScore = infoAttrs?.optDoubleFlexible("gt_score")

        val holdersObj = infoAttrs?.optJSONObject("holders")
        val holderCount = holdersObj?.optIntNullable("count")
        val distObj = holdersObj?.optJSONObject("distribution_percentage")
        val cgTop10HoldersPct = distObj?.optDoubleFlexible("top_10")

        val devHoldingPct = firstNonNull(
            infoAttrs?.optDoubleFlexible("developer_holding_percentage"),
            infoAttrs?.optDoubleFlexible("dev_holding_percentage"),
            infoAttrs?.optDoubleFlexible("creator_holding_percentage"),
            distObj?.optDoubleFlexible("developer"),
            distObj?.optDoubleFlexible("dev"),
            distObj?.optDoubleFlexible("creator")
        )

        val cgMintAuthority = firstNonNull(
            parseAuthorityFlag(infoAttrs, "mint_authority"),
            parseAuthorityFlag(infoAttrs, "mintAuthority"),
            parseAuthorityFlag(infoAttrs?.optJSONObject("security"), "mint_authority"),
            parseAuthorityFlag(tokenAttrs, "mint_authority")
        )
        val cgFreezeAuthority = firstNonNull(
            parseAuthorityFlag(infoAttrs, "freeze_authority"),
            parseAuthorityFlag(infoAttrs, "freezeAuthority"),
            parseAuthorityFlag(infoAttrs?.optJSONObject("security"), "freeze_authority"),
            parseAuthorityFlag(tokenAttrs, "freeze_authority")
        )
        val cgHoneypot = firstNonNull(
            parseHoneypotFlag(infoAttrs, "is_honeypot"),
            parseHoneypotFlag(infoAttrs, "honeypot"),
            parseHoneypotFlag(infoAttrs, "honeypot_status"),
            parseHoneypotFlag(infoAttrs?.optJSONObject("security"), "is_honeypot"),
            parseHoneypotFlag(tokenAttrs, "is_honeypot")
        )

        // Prefer live Solana Mainnet RPC for mint/freeze authority, falling back to CoinGecko/GoPlus
        val mintAuthorityActive = securitySupplement.mintAuthorityActive ?: cgMintAuthority
        val freezeAuthorityActive = securitySupplement.freezeAuthorityActive ?: cgFreezeAuthority

        // Parse top pools from included array
        val pools = mutableListOf<JSONObject>()
        for (i in 0 until included.length()) {
            val item = included.optJSONObject(i) ?: continue
            if (item.optString("type") == "pool") {
                item.optJSONObject("attributes")?.let { pools.add(it) }
            }
        }

        // Liquidity: prefer token-level total_reserve_in_usd, else sum pool reserves
        val totalReserve = tokenAttrs?.optDoubleFlexible("total_reserve_in_usd")
        val poolReservesSum = pools.mapNotNull { it.optDoubleFlexible("reserve_in_usd") }
            .takeIf { it.isNotEmpty() }
            ?.sum()
        val liquidityUsd = totalReserve ?: poolReservesSum

        // Primary pool by highest reserve_in_usd for pool age
        val primaryPool = pools.maxByOrNull { it.optDoubleFlexible("reserve_in_usd") ?: -1.0 }
        val poolAgeDays = primaryPool?.optStringNullable("pool_created_at")?.let { parseAgeDays(it) }

        // 24h buys and sells aggregated across top pools (or primary pool)
        var totalBuys = 0
        var totalSells = 0
        var hasTxData = false
        for (pool in pools) {
            val h24 = pool.optJSONObject("transactions")?.optJSONObject("h24") ?: continue
            val buys = h24.optIntNullable("buys")
            val sells = h24.optIntNullable("sells")
            if (buys != null || sells != null) {
                hasTxData = true
                totalBuys += buys ?: 0
                totalSells += sells ?: 0
            }
        }

        val buys24h = if (hasTxData) totalBuys else null
        val sells24h = if (hasTxData) totalSells else null

        // Combine CoinGecko honeypot flag with Token-2022, GoPlus, and live Solana SPL transferability
        val isHoneypot = when {
            cgHoneypot == true || securitySupplement.isHoneypot == true -> true
            cgHoneypot != null -> cgHoneypot
            securitySupplement.isHoneypot != null -> securitySupplement.isHoneypot
            securitySupplement.verifiedTransferableOnChain == true &&
                (freezeAuthorityActive == false || (sells24h != null && sells24h > 0)) -> false
            else -> null
        }

        val top10HoldersPct = cgTop10HoldersPct ?: securitySupplement.top10HoldersPct

        return TokenMetrics(
            address = requestedAddress,
            name = name,
            symbol = symbol,
            imageUrl = imageUrl,
            priceUsd = priceUsd,
            mintAuthorityActive = mintAuthorityActive,
            freezeAuthorityActive = freezeAuthorityActive,
            gtScore = gtScore,
            top10HoldersPct = top10HoldersPct,
            holderCount = holderCount,
            liquidityUsd = liquidityUsd,
            isHoneypot = isHoneypot,
            devHoldingPct = devHoldingPct,
            poolAgeDays = poolAgeDays,
            buys24h = if (hasTxData) totalBuys else null,
            sells24h = if (hasTxData) totalSells else null
        )
    }

    private fun parseAuthorityFlag(obj: JSONObject?, key: String): Boolean? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        if (raw is JSONObject) {
            for (nestedKey in listOf("active", "enabled", "is_active", "status", "address", "authority")) {
                if (raw.has(nestedKey) && !raw.isNull(nestedKey)) {
                    parseAuthorityValue(raw.opt(nestedKey))?.let { return it }
                }
            }
            return null
        }
        return parseAuthorityValue(raw)
    }

    private fun parseHoneypotFlag(obj: JSONObject?, key: String): Boolean? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        if (raw is JSONObject) {
            for (nestedKey in listOf("is_honeypot", "honeypot", "detected", "status")) {
                if (raw.has(nestedKey) && !raw.isNull(nestedKey)) {
                    parseHoneypotValue(raw.opt(nestedKey))?.let { return it }
                }
            }
            return null
        }
        return parseHoneypotValue(raw)
    }

    private fun parseAgeDays(isoTimestamp: String): Double? {
        val cleaned = isoTimestamp
            .trim()
            .replace(Regex("\\.\\d+"), "")
            .replace(Regex("([+-]\\d{2}:\\d{2})$"), "Z")
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val createdMs = sdf.parse(cleaned)?.time ?: return null
            val diffMs = (System.currentTimeMillis() - createdMs).coerceAtLeast(0L)
            diffMs / 86_400_000.0
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optStringNullable(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "").trim()
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private fun JSONObject.optDoubleFlexible(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toDouble().takeIf { !it.isNaN() && !it.isInfinite() }
            is String -> raw.trim().toDoubleOrNull()?.takeIf { !it.isNaN() && !it.isInfinite() }
            else -> null
        }
    }

    private fun JSONObject.optIntNullable(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }

    private fun <T> firstNonNull(vararg values: T?): T? =
        values.firstOrNull { it != null }

    companion object {
        private const val PRO_BASE_URL = "https://pro-api.coingecko.com/api/v3"
        private const val DEMO_BASE_URL = "https://api.coingecko.com/api/v3"
        internal val SOLANA_ADDRESS_REGEX = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

        internal fun parseAuthorityValue(raw: Any?): Boolean? {
            return when (raw) {
                null -> null
                is Boolean -> raw
                is Number -> when (raw.toInt()) {
                    1 -> true
                    0 -> false
                    else -> null
                }
                is String -> {
                    val trimmed = raw.trim()
                    val normalized = trimmed.lowercase(Locale.US)
                    when {
                        normalized.isEmpty() || normalized == "unknown" || normalized == "unavailable" ||
                            normalized == "n/a" || normalized == "pending" -> null
                        normalized == "no" || normalized == "false" || normalized == "0" ||
                            normalized == "none" || normalized == "null" || normalized == "renounced" ||
                            normalized == "revoked" || normalized == "disabled" || normalized == "inactive" ||
                            normalized == "burned" -> false
                        normalized == "yes" || normalized == "true" || normalized == "1" ||
                            normalized == "active" || normalized == "enabled" -> true
                        SOLANA_ADDRESS_REGEX.matches(trimmed) -> true
                        else -> null
                    }
                }
                else -> null
            }
        }

        internal fun parseHoneypotValue(raw: Any?): Boolean? {
            return when (raw) {
                null -> null
                is Boolean -> raw
                is Number -> when (raw.toInt()) {
                    1 -> true
                    0 -> false
                    else -> null
                }
                is String -> {
                    val normalized = raw.trim().lowercase(Locale.US)
                    when {
                        normalized.isEmpty() || normalized == "unknown" || normalized == "unavailable" ||
                            normalized == "n/a" || normalized == "pending" || normalized == "null" -> null
                        normalized == "true" || normalized == "yes" || normalized == "1" ||
                            normalized == "honeypot" || normalized == "detected" || normalized == "flagged" -> true
                        normalized == "false" || normalized == "no" || normalized == "0" ||
                            normalized == "safe" || normalized == "clean" || normalized == "none" -> false
                        else -> null
                    }
                }
                else -> null
            }
        }

        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
        }
    }
}
