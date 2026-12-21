/** The part of Cloudflare's rate limiting binding we use (tests pass a fake). */
export interface Limiter {
  limit(options: { key: string }): Promise<{ success: boolean }>;
}

/** How long a limited client is told to wait: the limiter's period in wrangler.jsonc. */
export const RETRY_AFTER_SECONDS = 60;

/**
 * Whether this client may cause another request to NS.
 * If the limiter itself fails, the request goes through: a broken limiter shouldn't take the app down.
 */
export async function mayCallNs(limiter: Limiter, ip: string | null): Promise<boolean> {
  try {
    return (await limiter.limit({ key: clientKey(ip) })).success;
  } catch {
    return true;
  }
}

/**
 * Who a request counts against. The app has no accounts, and an ID it sent could be faked, so this is
 * the IP address Cloudflare saw. An IPv6 client usually holds a whole /64 and can switch address
 * freely within it, so IPv6 counts per /64.
 */
export function clientKey(ip: string | null): string {
  if (!ip) return "unknown";
  if (!ip.includes(":")) return ip;
  if (ip.includes(".")) return ip.slice(ip.lastIndexOf(":") + 1); // IPv4 written as ::ffff:192.0.2.1

  const [head = "", tail] = ip.toLowerCase().split("::");
  const left = head ? head.split(":") : [];
  const right = tail ? tail.split(":") : [];
  const zeros = tail === undefined ? 0 : Math.max(0, 8 - left.length - right.length);
  const groups = [...left, ...Array<string>(zeros).fill("0"), ...right];
  return `${groups.slice(0, 4).map((g) => g.replace(/^0+(?=.)/, "")).join(":")}::/64`;
}
