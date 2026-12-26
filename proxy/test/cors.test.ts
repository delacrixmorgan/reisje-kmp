import { afterEach, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import { isAllowedOrigin } from "../src/cors.ts";
import worker from "../src/index.ts";

const TRIPS = "/v3/trips?fromStation=ZD&toStation=ASD";
const SITE = "https://reisje.dontsaybojio.com";
const LOCAL = "http://localhost:8080";

const realFetch = globalThis.fetch;
let stored: Map<string, Response>;
let nsStatus: number;
let nsCalls: number;

beforeEach(() => {
  stored = new Map();
  nsStatus = 200;
  nsCalls = 0;
  (globalThis as any).caches = {
    default: {
      match: async (request: Request) => stored.get(request.url)?.clone(),
      put: async (request: Request, response: Response) => void stored.set(request.url, response),
    },
  };
  globalThis.fetch = async () => {
    nsCalls++;
    if (nsStatus === 0) throw new TypeError("unreachable");
    return new Response('{"trips":[]}', { status: nsStatus, headers: { "content-type": "application/json" } });
  };
});

afterEach(() => {
  globalThis.fetch = realFetch;
  delete (globalThis as any).caches;
});

async function get(path: string, origin?: string, allowed = true, key = "test"): Promise<Response> {
  const env = { NS_BASE_URL: "https://ns.test", NS_API_KEY: key, NS_LIMITER: { limit: async () => ({ success: allowed }) } };
  const pending: Promise<unknown>[] = [];
  const ctx = { waitUntil: (p: Promise<unknown>) => pending.push(p) };
  const headers: Record<string, string> = origin ? { origin } : {};
  const response = await worker.fetch(new Request(`https://proxy.test${path}`, { headers }), env as any, ctx as any);
  await Promise.all(pending);
  return response;
}

function assertReadableBy(response: Response, origin: string) {
  assert.equal(response.headers.get("access-control-allow-origin"), origin);
  assert.equal(response.headers.get("vary"), "Origin");
}

test("our own domain and localhost are allowed, look-alikes aren't", () => {
  for (const origin of [SITE, "https://dontsaybojio.com", LOCAL, "http://localhost", "http://127.0.0.1:8080"]) {
    assert.equal(isAllowedOrigin(origin), true, origin);
  }
  for (const origin of [
    null,
    "null",
    "https://example.com",
    "http://reisje.dontsaybojio.com",
    "https://notdontsaybojio.com",
    "https://dontsaybojio.com.example.com",
    "https://dontsaybojio.com:8443",
    "http://localhost.example.com",
    "http://localhost:8080.example.com",
  ]) {
    assert.equal(isAllowedOrigin(origin), false, String(origin));
  }
});

test("origins share one cache entry, and each gets its own header", async () => {
  const miss = await get(TRIPS, SITE);
  const hit = await get(TRIPS, LOCAL);

  assert.equal(miss.headers.get("x-reisje-cache"), "MISS");
  assert.equal(hit.headers.get("x-reisje-cache"), "HIT");
  assert.equal(nsCalls, 1);
  assertReadableBy(miss, SITE);
  assertReadableBy(hit, LOCAL);
  for (const entry of stored.values()) assert.equal(entry.headers.get("access-control-allow-origin"), null);
});

test("other websites, and the apps, get no header", async () => {
  for (const origin of ["https://example.com", undefined]) {
    const response = await get(TRIPS, origin);
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("access-control-allow-origin"), null);
    assert.equal(response.headers.get("vary"), "Origin");
  }
});

test("the site can read every error, so it doesn't look like no connection", async () => {
  const limited = await get(TRIPS, SITE, false);
  assert.equal(limited.status, 429);
  assert.equal(limited.headers.get("retry-after"), "60");
  assertReadableBy(limited, SITE);

  for (const [status, answer] of [[500, 502], [429, 503], [0, 502]] as const) {
    nsStatus = status;
    const response = await get(TRIPS, SITE);
    assert.equal(response.status, answer);
    assertReadableBy(response, SITE);
  }

  for (const [path, key, status] of [["/nope", "test", 404], ["/v3/trips", "test", 400], [TRIPS, "", 500], ["/health", "test", 200]] as const) {
    const response = await get(path, SITE, true, key);
    assert.equal(response.status, status);
    assertReadableBy(response, SITE);
  }
});
