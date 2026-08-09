import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

async function render() {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}`);
  const { default: worker } = await import(workerUrl.href);
  return worker.fetch(
    new Request("http://localhost/", { headers: { accept: "text/html" } }),
    { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } },
    { waitUntil() {}, passThroughOnException() {} },
  );
}

test("server-renders the portfolio dashboard shell", async () => {
  const response = await render();
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /<title>Portfolio Intelligence<\/title>/i);
  assert.match(html, /Balanced Growth/);
  assert.match(html, /NET ASSET VALUE/);
  assert.match(html, /Top holdings/);
  assert.match(html, /Connecting/);
  assert.doesNotMatch(html, /codex-preview|Your site is taking shape/);
});

test("keeps typed live-service integration and resilient demo data", async () => {
  const [api, dashboard, page] = await Promise.all([
    readFile(new URL("../app/lib/api.ts", import.meta.url), "utf8"),
    readFile(new URL("../app/components/Dashboard.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/page.tsx", import.meta.url), "utf8"),
  ]);
  assert.match(api, /Promise\.all/);
  assert.match(api, /NEXT_PUBLIC_PORTFOLIO_ID/);
  assert.match(api, /demoData/);
  assert.match(dashboard, /loadDashboard/);
  assert.match(dashboard, /Portfolio value history/);
  assert.match(page, /Portfolio Intelligence/);
  assert.doesNotMatch(page, /SkeletonPreview|codex-preview/);
});
