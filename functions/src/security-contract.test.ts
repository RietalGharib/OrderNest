import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";

const rules = readFileSync(resolve(process.cwd(), "../firestore.rules"), "utf8");

test("owner data uses authenticated uid isolation", () => {
  assert.match(rules, /request\.auth\.uid == userId/);
  assert.match(rules, /match \/users\/\{userId\}\/catalogItems/);
  assert.match(rules, /allow read: if owns\(userId\)/);
});

test("automation and channel routing collections are backend authored", () => {
  assert.match(rules, /match \/users\/\{userId\}\/conversations[\s\S]*?allow write: if false/);
  assert.match(rules, /match \/users\/\{userId\}\/botSessions[\s\S]*?allow write: if false/);
  assert.match(rules, /match \/users\/\{userId\}\/paymentIntents[\s\S]*?allow write: if false/);
  assert.match(rules, /match \/channelRouting\/\{routeId\} \{ allow read, write: if false; \}/);
});
