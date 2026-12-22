/**
 * Which NS endpoints the app may reach through the proxy, which query
 * parameters pass through, and how long each response is cached at the edge.
 * Anything not listed here is rejected, so the key can't be used for other NS APIs.
 */
export interface Route {
  nsPath: string;
  params: Record<string, RegExp>;
  required: string[];
  /** Accepted, because the app sends them, but not passed on: they would only split the cache. */
  ignored?: string[];
  edgeTtlSeconds: number;
}

const stationCode = /^[A-Za-z0-9]{1,10}$/;

export const ROUTES: Record<string, Route> = {
  "/v3/trips": {
    nsPath: "/v3/trips",
    params: {
      fromStation: stationCode,
      toStation: stationCode,
      // "Show later trains": ISO date-time of the last departure shown.
      dateTime: /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?([+-]\d{2}:?\d{2}|Z)?$/,
      lang: /^(nl|en)$/,
    },
    required: ["fromStation", "toStation"],
    // Only texts differ by language, and the app shows none of NS's. Drop this if it ever does.
    ignored: ["lang"],
    edgeTtlSeconds: 30,
  },
  "/v2/stations": {
    nsPath: "/v2/stations",
    params: {},
    required: [],
    edgeTtlSeconds: 24 * 60 * 60,
  },
};

export type Checked =
  | { ok: true; route: Route; search: URLSearchParams }
  | { ok: false; status: number; message: string };

/** Validates the request and returns the normalised NS query (sorted, so equal requests share a cache entry). */
export function checkRequest(method: string, url: URL): Checked {
  if (method !== "GET") return { ok: false, status: 405, message: "Only GET" };
  const route = ROUTES[url.pathname];
  if (!route) return { ok: false, status: 404, message: "Unknown path" };

  const search = new URLSearchParams();
  for (const [name, value] of url.searchParams) {
    const rule = route.params[name];
    if (!rule) return { ok: false, status: 400, message: `Parameter not allowed: ${name}` };
    if (!rule.test(value)) return { ok: false, status: 400, message: `Invalid ${name}` };
    if (route.ignored?.includes(name)) continue;
    search.set(name, name.endsWith("Station") ? value.toUpperCase() : value);
  }
  for (const name of route.required) {
    if (!search.has(name)) return { ok: false, status: 400, message: `Missing ${name}` };
  }
  search.sort();
  return { ok: true, route, search };
}
