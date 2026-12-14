package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SolanaSecuritySupplement(
    val mintAuthorityActive: Boolean? = null,
    val freezeAuthorityActive: Boolean? = null,
    val isHoneypot: Boolean? = null,
    val verifiedTransferableOnChain: Boolean? = null,
    val top10HoldersPct: Double? = null
)

class SolanaSecurityClient(
    private val client: OkHttpClient = defaultFastClient()
) {

    suspend fun fetchSecuritySupplement(address: String): SolanaSecuritySupplement =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val rpcDeferred = async { fetchSolanaRpcMintInfo(address) }
                val goPlusDeferred = async { fetchGoPlusSecurity(address) }

                val rpcResult = rpcDeferred.await()
                val goPlusResult = goPlusDeferred.await()

                val isHoneypot = when {
                    rpcResult?.isHoneypot == true || goPlusResult?.isHoneypot == true -> true
                    goPlusResult?.isHoneypot == false -> false
                    rpcResult?.isHoneypot == false -> false
                    else -> null
                }

                SolanaSecuritySupplement(
                    mintAuthorityActive = rpcResult?.mintAuthorityActive ?: goPlusResult?.mintAuthorityActive,
                    freezeAuthorityActive = rpcResult?.freezeAuthorityActive ?: goPlusResult?.freezeAuthorityActive,
                    isHoneypot = isHoneypot,
                    verifiedTransferableOnChain = rpcResult?.verifiedTransferableOnChain,
                    top10HoldersPct = goPlusResult?.top10HoldersPct
                )
            }
        }

    private fun fetchSolanaRpcMintInfo(address: String): SolanaSecuritySupplement? {
        for (rpcUrl in SOLANA_RPC_URLS) {
            val result = querySingleSolanaRpc(rpcUrl, address)
            if (result != null) return result
        }
        return null
    }

    private fun querySingleSolanaRpc(rpcUrl: String, address: String): SolanaSecuritySupplement? {
        return try {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 1)
                put("method", "getAccountInfo")
                put(
                    "params",
                    JSONArray().apply {
                        put(address)
                        put(JSONObject().apply { put("encoding", "jsonParsed") })
                    }
                )
            }

            val request = Request.Builder()
                .url(rpcUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null

                val root = JSONObject(body)
                val valueObj = root.optJSONObject("result")?.optJSONObject("value") ?: return null
                val dataObj = valueObj.optJSONObject("data") ?: return null
                val program = dataObj.optString("program", "")
                val parsedObj = dataObj.optJSONObject("parsed") ?: return null
                if (parsedObj.optString("type") != "mint") return null

                val info = parsedObj.optJSONObject("info") ?: return null

                val mintAuthorityActive = if (info.has("mintAuthority")) {
                    val rawMintAuth = info.optString("mintAuthority", "").trim()
                    !info.isNull("mintAuthority") &&
                        rawMintAuth.isNotEmpty() &&
                        rawMintAuth != "null" &&
                        rawMintAuth != SYSTEM_PROGRAM_ID
                } else {
                    null
                }

                val freezeAuthorityActive = if (info.has("freezeAuthority")) {
                    val rawFreezeAuth = info.optString("freezeAuthority", "").trim()
                    !info.isNull("freezeAuthority") &&
                        rawFreezeAuth.isNotEmpty() &&
                        rawFreezeAuth != "null" &&
                        rawFreezeAuth != SYSTEM_PROGRAM_ID
                } else {
                    null
                }

                var detectedHoneypot: Boolean? = null
                var hasTransferRestrictionExt = false
                val extensions = info.optJSONArray("extensions")
                if (extensions != null) {
                    for (i in 0 until extensions.length()) {
                        val ext = extensions.optJSONObject(i) ?: continue
                        val extName = ext.optString("extension")
                        if (extName == "nonTransferable") {
                            detectedHoneypot = true
                            hasTransferRestrictionExt = true
                            break
                        }
                        if (extName == "transferFeeConfig") {
                            val state = ext.optJSONObject("state")
                            val newerBps = state?.optJSONObject("newerTransferFee")?.optInt("transferFeeBasisPoints", 0) ?: 0
                            val olderBps = state?.optJSONObject("olderTransferFee")?.optInt("transferFeeBasisPoints", 0) ?: 0
                            if (newerBps >= 5000 || olderBps >= 5000) {
                                detectedHoneypot = true
                                hasTransferRestrictionExt = true
                                break
                            }
                        }
                    }
                }

                val isKnownTokenProgram = program == "spl-token" || program == "spl-token-2022"
                val verifiedTransferableOnChain = isKnownTokenProgram && !hasTransferRestrictionExt

                // Standard SPL Token without active freeze authority or Token-2022 restrictions cannot block transfers
                if (detectedHoneypot == null && verifiedTransferableOnChain && freezeAuthorityActive == false) {
                    detectedHoneypot = false
                }

                SolanaSecuritySupplement(
                    mintAuthorityActive = mintAuthorityActive,
                    freezeAuthorityActive = freezeAuthorityActive,
                    isHoneypot = detectedHoneypot,
                    verifiedTransferableOnChain = verifiedTransferableOnChain
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchGoPlusSecurity(address: String): SolanaSecuritySupplement? {
        return try {
            val request = Request.Builder()
                .url("$GOPLUS_SOLANA_URL?contract_addresses=$address")
                .get()
                .header("Accept", "*/*")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null

                val root = JSONObject(body)
                if (root.optInt("code", 0) != 1) return null
                val resultObj = root.optJSONObject("result") ?: return null

                val tokenObj = resultObj.optJSONObject(address)
                    ?: resultObj.keys().asSequence().firstOrNull()?.let { resultObj.optJSONObject(it) }
                    ?: return null

                val noMint = parseGoPlusFlag(tokenObj, "no_mint", "no_mint_authority")
                val mintStatus = parseGoPlusFlag(tokenObj, "mint_status", "mintable")
                val mintAuthorityActive = when {
                    noMint != null -> !noMint
                    mintStatus != null -> mintStatus
                    else -> null
                }

                val noFreeze = parseGoPlusFlag(tokenObj, "no_freeze", "no_freeze_authority")
                val freezeStatus = parseGoPlusFlag(tokenObj, "freeze_status", "freezable")
                val freezeAuthorityActive = when {
                    noFreeze != null -> !noFreeze
                    freezeStatus != null -> freezeStatus
                    else -> null
                }

                val nonTransferable = parseGoPlusFlag(tokenObj, "non_transferable", "is_non_transferable")
                val balanceMutable = parseGoPlusFlag(tokenObj, "balance_mutable", "balance_mutable_authority")
                val transferFeePct = parseGoPlusPercentage(tokenObj, "transfer_fee", "transfer_fee_rate")
                val highTransferFee = transferFeePct != null && transferFeePct >= 50.0

                val isHoneypot = when {
                    nonTransferable == true || balanceMutable == true || highTransferFee -> true
                    nonTransferable == false || balanceMutable == false -> false
                    // If GoPlus returned a valid Solana security record without non-transferable / mutable-balance traps
                    tokenObj.length() > 0 && (noMint != null || noFreeze != null || transferFeePct != null) -> false
                    else -> null
                }

                val top10Pct = tokenObj.optString("top_10_holders_rate", "")
                    .trim()
                    .toDoubleOrNull()
                    ?.let { rate -> if (rate <= 1.0) rate * 100.0 else rate }
                    ?.coerceIn(0.0, 100.0)

                SolanaSecuritySupplement(
                    mintAuthorityActive = mintAuthorityActive,
                    freezeAuthorityActive = freezeAuthorityActive,
                    isHoneypot = isHoneypot,
                    top10HoldersPct = top10Pct
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGoPlusFlag(obj: JSONObject, vararg keys: String): Boolean? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key) ?: continue
            val parsed = when (raw) {
                is Boolean -> raw
                is Number -> when (raw.toInt()) {
                    1 -> true
                    0 -> false
                    else -> null
                }
                is String -> parseGoPlusStringFlag(raw)
                is JSONObject -> {
                    val statusRaw = raw.opt("status") ?: raw.opt("is_true") ?: raw.opt("enabled")
                    when (statusRaw) {
                        is Boolean -> statusRaw
                        is Number -> when (statusRaw.toInt()) {
                            1 -> true
                            0 -> false
                            else -> null
                        }
                        is String -> parseGoPlusStringFlag(statusRaw)
                        else -> null
                    }
                }
                else -> null
            }
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseGoPlusPercentage(obj: JSONObject, vararg keys: String): Double? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key) ?: continue
            val value = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.trim().removeSuffix("%").toDoubleOrNull()
                is JSONObject -> {
                    val nested = raw.opt("fee_rate") ?: raw.opt("rate") ?: raw.opt("percentage")
                    when (nested) {
                        is Number -> nested.toDouble()
                        is String -> nested.trim().removeSuffix("%").toDoubleOrNull()
                        else -> null
                    }
                }
                else -> null
            }
            if (value != null && !value.isNaN() && !value.isInfinite()) {
                return if (value in 0.0..1.0 && !raw.toString().contains("%")) value * 100.0 else value
            }
        }
        return null
    }

    companion object {
        private val SOLANA_RPC_URLS = listOf(
            "https://api.mainnet-beta.solana.com",
            "https://solana-rpc.publicnode.com"
        )
        private const val GOPLUS_SOLANA_URL = "https://api.gopluslabs.io/api/v1/solana/token_security"
        private const val SYSTEM_PROGRAM_ID = "11111111111111111111111111111111"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        internal fun parseGoPlusStringFlag(raw: String): Boolean? {
            return when (raw.trim().lowercase(Locale.US)) {
                "1", "true", "yes" -> true
                "0", "false", "no" -> false
                else -> null
            }
        }

        fun defaultFastClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build()
        }
    }
}
