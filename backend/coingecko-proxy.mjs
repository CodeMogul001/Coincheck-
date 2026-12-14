const PRO_BASE = "https://pro-api.coingecko.com/api/v3";
const DEMO_BASE = "https://api.coingecko.com/api/v3";
const SOLANA_ADDRESS_RE = /^[1-9A-HJ-NP-Za-km-z]{32,44}$/;

async function fetchCoinGecko(path, apiKey) {
  let response = await fetch(`${PRO_BASE}${path}`, {
    headers: {
      Accept: "application/json",
      "x-cg-pro-api-key": apiKey,
    },
  });

  if (response.status === 400 || response.status === 401 || response.status === 403) {
    const bodyText = await response.text();
    if (/demo api key|10010|10011/i.test(bodyText)) {
      response = await fetch(`${DEMO_BASE}${path}`, {
        headers: {
          Accept: "application/json",
          "x-cg-demo-api-key": apiKey,
        },
      });
    } else {
      return { ok: false, status: response.status, bodyText };
    }
  }

  if (!response.ok) {
    const bodyText = await response.text();
    return { ok: false, status: response.status, bodyText };
  }

  const data = await response.json();
  return { ok: true, status: response.status, data };
}

export async function resolveSolanaTokenPayload(address, apiKey) {
  if (!SOLANA_ADDRESS_RE.test(address)) {
    return {
      status: 400,
      body: { error: "Invalid Solana token address (expected 32–44 Base58 characters)." },
    };
  }

  if (!apiKey) {
    return {
      status: 500,
      body: { error: "Server missing COINGECKO_API_KEY environment variable." },
    };
  }

  const [infoRes, tokenRes] = await Promise.all([
    fetchCoinGecko(`/onchain/networks/solana/tokens/${address}/info`, apiKey),
    fetchCoinGecko(`/onchain/networks/solana/tokens/${address}?include=top_pools`, apiKey),
  ]);

  const critical = [infoRes, tokenRes].find(
    (r) => !r.ok && (r.status === 401 || r.status === 403 || r.status === 429)
  );
  if (critical) {
    const message =
      critical.status === 429
        ? "CoinGecko API rate limit reached. Please wait a moment and try again."
        : "CoinGecko API authentication failed on backend server.";
    return { status: critical.status, body: { error: message } };
  }

  if (!infoRes.ok && !tokenRes.ok) {
    const status = tokenRes.status === 404 || infoRes.status === 404 ? 404 : 502;
    const message =
      status === 404
        ? "Token not found on Solana via CoinGecko Onchain API."
        : "Unable to fetch token data from CoinGecko.";
    return { status, body: { error: message } };
  }

  return {
    status: 200,
    body: {
      info: infoRes.ok ? infoRes.data : null,
      token: tokenRes.ok ? tokenRes.data : null,
    },
  };
}
