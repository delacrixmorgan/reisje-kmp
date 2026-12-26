import { test } from "node:test";
import assert from "node:assert/strict";
import { checkRequest } from "../src/routes.ts";

const check = (path: string, method = "GET") => checkRequest(method, new URL(`https://proxy.test${path}`));

test("allows a trips request and normalises it", () => {
  const r = check("/v3/trips?toStation=asd&fromStation=zd&lang=en");
  assert.ok(r.ok);
  assert.equal(r.search.toString(), "fromStation=ZD&toStation=ASD");
});

test("every language shares one cache entry", () => {
  const queries = ["", "&lang=en", "&lang=nl"].map((lang) => {
    const r = check(`/v3/trips?fromStation=ZD&toStation=ASD${lang}`);
    assert.ok(r.ok);
    return r.search.toString();
  });
  assert.equal(new Set(queries).size, 1);
  assert.equal(check("/v3/trips?fromStation=ZD&toStation=ASD&lang=de").ok, false);
});

test("allows later trains with dateTime", () => {
  assert.ok(check("/v3/trips?fromStation=ZD&toStation=ASD&dateTime=2026-12-20T14:35:00%2B01:00").ok);
});

test("rejects other NS paths, methods and parameters", () => {
  assert.deepEqual(check("/v2/arrivals?station=ASD"), { ok: false, status: 404, message: "Unknown path" });
  assert.equal(check("/v3/trips?fromStation=ZD&toStation=ASD", "POST").ok, false);
  assert.equal(check("/v3/trips?fromStation=ZD&toStation=ASD&viaStation=HLM").ok, false);
  assert.equal(check("/v3/trips?fromStation=ZD").ok, false);
  assert.equal(check("/v3/trips?fromStation=Z%26D&toStation=ASD").ok, false);
});

test("stations takes no parameters", () => {
  assert.ok(check("/v2/stations").ok);
  assert.equal(check("/v2/stations?q=amster").ok, false);
});
