import { mayCallNs, RETRY_AFTER_SECONDS } from "./rateLimit.ts";
import { checkRequest } from "./routes.ts";

export interface Env {
  NS_BASE_URL: string;
  NS_API_KEY: string;
  NS_LIMITER: RateLimit;
}

/**
 * Reisje proxy: the only place the NS subscription key exists.
 * The app calls e.g. GET /v3/trips?fromStation=ZD&toStation=ASD and never sees the key.
 *
 * Caching uses the Workers Cache API, which works on a custom domain (zone route);
 * on *.workers.dev it is a no-op, so production should run on our own domain.
 */
export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);
    if (url.pathname === "/health") return json(200, { ok: true });

    const checked = checkRequest(request.method, url);
    if (!checked.ok) return json(checked.status, { error: checked.message });
    if (!env.NS_API_KEY) return json(500, { error: "Proxy is missing NS_API_KEY" });

    const { route, search } = checked;
    const query = search.toString();
    const nsUrl = `${env.NS_BASE_URL}${route.nsPath}${query ? `?${query}` : ""}`;

    // Cache key: our own URL with the normalised query; the key is never part of it.
    const cacheKey = new Request(`${url.origin}${url.pathname}?${query}`, { method: "GET" });
    const cache = caches.default;
    const hit = await cache.match(cacheKey);
    if (hit) return withHeader(hit, "x-reisje-cache", "HIT");

    // Only requests that would reach NS count: cached answers don't use the quota.
    if (!(await mayCallNs(env.NS_LIMITER, request.headers.get("cf-connecting-ip")))) {
      return withHeader(json(429, { error: "Too many requests" }), "retry-after", String(RETRY_AFTER_SECONDS));
    }

    let upstream: Response;
    try {
      upstream = await fetch(nsUrl, {
        headers: { "Ocp-Apim-Subscription-Key": env.NS_API_KEY, Accept: "application/json" },
      });
    } catch {
      return json(502, { error: "NS unreachable" });
    }

    if (!upstream.ok) {
      // Pass the status through without NS's body, which can echo request details.
      return json(upstream.status === 429 ? 503 : 502, { error: "NS error", status: upstream.status });
    }

    const response = new Response(upstream.body, {
      status: 200,
      headers: {
        "content-type": upstream.headers.get("content-type") ?? "application/json",
        "cache-control": `public, max-age=${route.edgeTtlSeconds}`,
        "x-reisje-cache": "MISS",
      },
    });
    ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  },
} satisfies ExportedHandler<Env>;

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json", "cache-control": "no-store" },
  });
}

function withHeader(response: Response, name: string, value: string): Response {
  const copy = new Response(response.body, response);
  copy.headers.set(name, value);
  return copy;
}
