import { resolveSolanaTokenPayload } from "../../coingecko-proxy.mjs";

export default async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");

  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }

  const address = String(req.query.address || "").trim();
  const apiKey = (process.env.COINGECKO_API_KEY || "").trim();

  try {
    const result = await resolveSolanaTokenPayload(address, apiKey);
    if (result.status === 200) {
      res.setHeader("Cache-Control", "public, s-maxage=30, max-age=15");
    }
    res.status(result.status).json(result.body);
  } catch {
    res.status(502).json({ error: "Coincheck backend proxy error." });
  }
}
