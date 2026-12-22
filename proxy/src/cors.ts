/**
 * Which websites may read the proxy's answers in a browser: our own domain and its subdomains, and
 * this computer during development. The apps and widgets send no Origin and don't need this.
 *
 * It only limits browsers. Anyone can still send requests from elsewhere, so the rate limit is what
 * protects the NS quota.
 */
const ALLOWED_ORIGINS = [
  /^https:\/\/([a-z0-9-]+\.)*dontsaybojio\.com$/,
  /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/,
];

export function isAllowedOrigin(origin: string | null): origin is string {
  return origin !== null && ALLOWED_ORIGINS.some((rule) => rule.test(origin));
}

/**
 * The answer as this request's browser needs it. Every answer goes through here, errors too: without
 * the header the site can't tell "too many requests" from no connection.
 */
export function withCors(request: Request, response: Response): Response {
  const copy = new Response(response.body, response);
  // Always, so nothing in between hands one website's answer to another.
  copy.headers.append("vary", "Origin");
  const origin = request.headers.get("origin");
  if (isAllowedOrigin(origin)) copy.headers.set("access-control-allow-origin", origin);
  return copy;
}
