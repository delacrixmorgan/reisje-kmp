import { test } from "node:test";
import assert from "node:assert/strict";
import { clientKey, mayCallNs } from "../src/rateLimit.ts";

test("IPv4 counts per address", () => {
  assert.equal(clientKey("192.0.2.1"), "192.0.2.1");
  assert.equal(clientKey("::ffff:192.0.2.1"), "192.0.2.1");
});

test("IPv6 counts per /64, however the address is written", () => {
  const key = "2001:db8:0:1::/64";
  assert.equal(clientKey("2001:db8:0:1::5"), key);
  assert.equal(clientKey("2001:0DB8:0000:0001:aaaa:bbbb:cccc:dddd"), key);
  assert.equal(clientKey("2001:db8::1:0:0:0:9"), key);
  assert.notEqual(clientKey("2001:db8:0:2::5"), key);
  assert.equal(clientKey("::1"), "0:0:0:0::/64");
});

test("follows the limiter's answer", async () => {
  const keys: string[] = [];
  const limiter = (success: boolean) => ({
    limit: async ({ key }: { key: string }) => {
      keys.push(key);
      return { success };
    },
  });
  assert.equal(await mayCallNs(limiter(true), "192.0.2.1"), true);
  assert.equal(await mayCallNs(limiter(false), null), false);
  assert.deepEqual(keys, ["192.0.2.1", "unknown"]);
});

test("lets requests through when the limiter fails", async () => {
  const broken = { limit: async () => { throw new Error("down"); } };
  assert.equal(await mayCallNs(broken, "192.0.2.1"), true);
});
