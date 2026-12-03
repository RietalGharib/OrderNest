import test from "node:test";
import assert from "node:assert/strict";
import { calculateDeposit, routeDocumentId } from "./domain";

test("deposit calculations use integer minor units", () => {
  assert.equal(calculateDeposit(300000, "None", 0), 0);
  assert.equal(calculateDeposit(300000, "Fixed", 100000), 100000);
  assert.equal(calculateDeposit(300000, "Percentage", 2500), 75000);
});
test("route ids are deterministic and sanitized", () => assert.equal(routeDocumentId("WhatsApp", "+20 10/1"), "whatsapp__20_10_1"));
