import { CatalogItem, Language, PaymentChoice, PriceSnapshot } from "./domain";
import { localizedItemName } from "./catalog";

const c = {
  en: { welcome: "What would you like to order?", quantity: "How many would you like?", name: "What name should we use?", fulfillment: "Enter pickup or delivery details.", payment: "Choose payment: cash later, cash on fulfillment, payment link, bank transfer, or digital wallet.", invalid: "I couldn't validate that. Please try again.", confirm: "Reply CONFIRM to create the order, EDIT to make changes, or CANCEL.", cancelled: "This order request was cancelled.", handoff: "I've passed this conversation to the merchant. A person will continue with you.", completed: "Your order was created.", switched: "Language switched to English.", unsupported: "I can only process text and supported choices here." },
  ar: { welcome: "ماذا تريد أن تطلب؟", quantity: "ما الكمية المطلوبة؟", name: "ما الاسم الذي نستخدمه؟", fulfillment: "أدخل تفاصيل الاستلام أو التوصيل.", payment: "اختر الدفع: لاحقاً نقداً، عند الاستلام، رابط دفع، تحويل بنكي، أو محفظة رقمية.", invalid: "لم أتمكن من التحقق من الإجابة. حاول مرة أخرى.", confirm: "أرسل تأكيد لإنشاء الطلب، تعديل للتغيير، أو إلغاء.", cancelled: "تم إلغاء طلب الشراء.", handoff: "حوّلت المحادثة إلى التاجر. سيتابع معك شخص.", completed: "تم إنشاء طلبك.", switched: "تم تغيير اللغة إلى العربية.", unsupported: "يمكنني معالجة النص والاختيارات المدعومة فقط هنا." },
};
export const copy = (language: Language) => c[language];
export function menu(items: CatalogItem[], language: Language): string { return items.filter(i => i.active).sort((a,b)=>a.sortOrder-b.sortOrder).map((item,index)=>`${index + 1}. ${localizedItemName(item, language)}`).join("\n"); }
export function optionPrompt(item: CatalogItem, key: string, language: Language): string {
  const group = item.optionGroups.find(g => g.key === key)!; const label = language === "ar" ? group.arabicLabel || group.englishLabel : group.englishLabel || group.arabicLabel;
  const choices = group.choices.map(choice => language === "ar" ? choice.arabicLabel || choice.englishLabel : choice.englishLabel || choice.arabicLabel).join(", ");
  return choices ? `${label}: ${choices}` : label;
}
export function summary(snapshot: PriceSnapshot, customer: string, fulfillment: string, payment: PaymentChoice, language: Language): string {
  const lines = language === "ar" ? [`مراجعة الطلب`, `الصنف: ${snapshot.itemName}`, `الكمية: ${snapshot.quantity}`, `الإجمالي: ${snapshot.totalCents} ${snapshot.currencyCode}`, `العربون: ${snapshot.depositCents} ${snapshot.currencyCode}`, `الاسم: ${customer}`, `التنفيذ: ${fulfillment}`, `الدفع: ${payment}`] : [`Order review`, `Item: ${snapshot.itemName}`, `Quantity: ${snapshot.quantity}`, `Total: ${snapshot.totalCents} ${snapshot.currencyCode}`, `Deposit: ${snapshot.depositCents} ${snapshot.currencyCode}`, `Name: ${customer}`, `Fulfillment: ${fulfillment}`, `Payment: ${payment}`];
  return lines.join("\n");
}
