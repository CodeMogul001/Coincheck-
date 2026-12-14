import http from "node:http";
import { resolveSolanaTokenPayload } from "./coingecko-proxy.mjs";

const port = Number(process.env.PORT || 8080);
const apiKey = (process.env.COINGECKO_API_KEY || "").trim();

const server = http.createServer(async (req, res) => {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type, Accept");

  if (req.method === "OPTIONS") {
    res.writeHead(204);
    res.end();
    return;
  }

  const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);

  if (req.method === "GET" && url.pathname === "/health") {
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(JSON.stringify({ ok: true, service: "coincheck-backend" }));
    return;
  }

  const match = url.pathname.match(/^\/api\/token\/([^/]+)$/);
  if (req.method === "GET" && match) {
    const address = decodeURIComponent(match[1]).trim();
    try {
      const result = await resolveSolanaTokenPayload(address, apiKey);
      res.writeHead(result.status, {
        "Content-Type": "application/json",
        "Cache-Control": result.status === 200 ? "public, s-maxage=30, max-age=15" : "no-store",
      });
      res.end(JSON.stringify(result.body));
    } catch {
      res.writeHead(502, { "Content-Type": "application/json" });
      res.end(JSON.stringify({ error: "Coincheck backend proxy error." }));
    }
    return;
  }

  res.writeHead(404, { "Content-Type": "application/json" });
  res.end(JSON.stringify({ error: "Not found" }));
});

server.listen(port, () => {
  console.log(`Coincheck backend listening on port ${port}`);
});
