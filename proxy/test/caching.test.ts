import { afterEach, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.ts";

const realFetch = globalThis.fetch;
let stored: Map<string, Response>;
let storedCacheControl: (string | null)[];
let nsCalls: number;

beforeEach(() => {
  stored = new Map();
  storedCacheControl = [];
  nsCalls = 0;
  (globalThis as any).caches = {
    default: {
      match: async (request: Request) => {
        const hit = stored.get(request.url)?.clone();
        // As Cloudflare does on our domain: a hit comes back with the zone's Browser Cache TTL.
        hit?.headers.set("cache-control", "public, max-age=14400");
        return hit;
      },
      put: async (request: Request, response: Response) => {
        storedCacheControl.push(response.headers.get("cache-control"));
        stored.set(request.url, response);
      },
    },
  };
  globalThis.fetch = async () => {
    nsCalls++;
    return new Response('{"trips":[]}', { headers: { "content-type": "application/json" } });
  };
});

afterEach(() => {
  globalThis.fetch = realFetch;
  delete (globalThis as any).caches;
});

async function get(path: string): Promise<Response> {
  const env = { NS_BASE_URL: "https://ns.test", NS_API_KEY: "test", NS_LIMITER: { limit: async () => ({ success: true }) } };
  const pending: Promise<unknown>[] = [];
  const ctx = { waitUntil: (p: Promise<unknown>) => pending.push(p) };
  const response = await worker.fetch(new Request(`https://proxy.test${path}`), env as any, ctx as any);
  await Promise.all(pending);
  return response;
}

for (const [path, edgeTtl] of [
  ["/v3/trips?fromStation=ZD&toStation=ASD", 30],
  ["/v2/stations", 86400],
] as const) {
  test(`${path}: the edge caches for ${edgeTtl} s, clients never do`, async () => {
    const miss = await get(path);
    const hit = await get(path);

    assert.equal(miss.headers.get("x-reisje-cache"), "MISS");
    assert.equal(hit.headers.get("x-reisje-cache"), "HIT");
    assert.equal(nsCalls, 1);
    assert.deepEqual(storedCacheControl, [`public, max-age=${edgeTtl}`]);

    for (const response of [miss, hit]) {
      assert.equal(response.headers.get("cache-control"), "no-store");
      assert.equal(await response.text(), '{"trips":[]}');
    }
  });
}
