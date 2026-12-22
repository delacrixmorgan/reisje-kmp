import { withCors } from "./cors.ts";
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
 * Only the edge caches: clients get `no-store`, because the app and widgets keep their own caches
 * and record when each answer was fetched.
 */
export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    // After the cache, so every origin shares one entry.
    return withCors(request, await answer(request, env, ctx));
  },
} satisfies ExportedHandler<Env>;

async function answer(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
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
  if (hit) return forClient(hit, "HIT");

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

  // The edge's copy: its max-age is how long the Cache API keeps it.
  const response = new Response(upstream.body, {
    status: 200,
    headers: {
      "content-type": upstream.headers.get("content-type") ?? "application/json",
      "cache-control": `public, max-age=${route.edgeTtlSeconds}`,
    },
  });
  ctx.waitUntil(cache.put(cacheKey, response.clone()));
  return forClient(response, "MISS");
}

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json", "cache-control": "no-store" },
  });
}

/**
 * What the app gets. The edge's `max-age` must not reach it: Cloudflare raises it to the zone's
 * Browser Cache TTL (4 hours) on a hit, and URLSession would then reuse old train times that long.
 */
function forClient(response: Response, cache: "HIT" | "MISS"): Response {
  return withHeader(withHeader(response, "cache-control", "no-store"), "x-reisje-cache", cache);
}

function withHeader(response: Response, name: string, value: string): Response {
  const copy = new Response(response.body, response);
  copy.headers.set(name, value);
  return copy;
}
