import test, { after, before } from "node:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { RulesTestEnvironment, assertFails, assertSucceeds, initializeTestEnvironment } from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc } from "firebase/firestore";

let env: RulesTestEnvironment;
before(async () => { env = await initializeTestEnvironment({ projectId: "demo-ordernest", firestore: { rules: readFileSync(resolve(process.cwd(), "../firestore.rules"), "utf8") } }); });
after(async () => env.cleanup());

test("merchant catalog is owner isolated", async () => {
  const owner = env.authenticatedContext("owner").firestore(), other = env.authenticatedContext("other").firestore();
  const ref = doc(owner,"users/owner/catalogItems/cake");
  await assertSucceeds(setDoc(ref,{active:true,englishName:"Cake",arabicName:"",englishDescription:"",arabicDescription:"",basePriceCents:1000,currencyCode:"EGP",minimumQuantity:1,depositRule:{type:"None",value:0},alwaysRequiresApproval:false,optionGroups:[],sortOrder:0,createdAt:1,updatedAt:1}));
  await assertFails(getDoc(doc(other,"users/owner/catalogItems/cake")));
});
test("transcripts and automation collections are backend authored", async () => {
  await env.withSecurityRulesDisabled(async context => setDoc(doc(context.firestore(),"users/owner/conversations/c1"),{status:"NeedsMerchant"}));
  const owner = env.authenticatedContext("owner").firestore(), other = env.authenticatedContext("other").firestore();
  await assertSucceeds(getDoc(doc(owner,"users/owner/conversations/c1"))); await assertFails(getDoc(doc(other,"users/owner/conversations/c1")));
  await assertFails(setDoc(doc(owner,"users/owner/conversations/c2"),{status:"Automated"}));
  await assertFails(setDoc(doc(owner,"users/owner/botSessions/s1"),{state:"Started"}));
  await assertFails(setDoc(doc(owner,"channelRouting/x"),{ownerId:"owner"}));
});
test("notification acknowledgement can only change read", async () => {
  await env.withSecurityRulesDisabled(async context => setDoc(doc(context.firestore(),"users/owner/notifications/n1"),{type:"Handoff",read:false,createdAt:1}));
  const owner = env.authenticatedContext("owner").firestore(); await assertSucceeds(updateDoc(doc(owner,"users/owner/notifications/n1"),{read:true}));
  await assertFails(updateDoc(doc(owner,"users/owner/notifications/n1"),{type:"Changed"}));
});
