import { CatalogItem, Language, PriceSnapshot, calculateDeposit, checkedAdd, checkedMultiply } from "./domain";

export function normalize(value: string): string {
  return value.normalize("NFKD").toLocaleLowerCase().replace(/[\u064B-\u065F\u0670]/g, "").replace(/[أإآ]/g, "ا").replace(/ة/g, "ه").replace(/ى/g, "ي").replace(/[^\p{L}\p{N}]+/gu, " ").trim();
}
export function localizedItemName(item: CatalogItem, language: Language): string {
  return (language === "ar" ? item.arabicName || item.englishName : item.englishName || item.arabicName).trim();
}
export function missingLocalization(item: CatalogItem): string[] {
  return [!item.englishName.trim() ? "englishName" : "", !item.arabicName.trim() ? "arabicName" : ""].filter(Boolean);
}
export function matchCatalog(input: string, items: CatalogItem[]): CatalogItem[] {
  const needle = normalize(input);
  const active = items.filter(item => item.active).sort((a, b) => a.sortOrder - b.sortOrder);
  const numeric = Number.parseInt(needle, 10);
  if (/^\d+$/.test(needle) && numeric >= 1 && numeric <= active.length) return [active[numeric - 1]];
  const exact = active.filter(item => [item.englishName, item.arabicName, ...(item.aliases ?? [])].some(name => normalize(name) === needle));
  if (exact.length) return exact;
  if (needle.length < 2) return [];
  return active.filter(item => [item.englishName, item.arabicName, ...(item.aliases ?? [])].some(name => normalize(name).includes(needle) || needle.includes(normalize(name))));
}
export function calculatePrice(item: CatalogItem, quantity: number, answers: Readonly<Record<string, string[]>>, language: Language): PriceSnapshot {
  if (!Number.isInteger(quantity) || quantity < item.minimumQuantity || item.maximumQuantity != null && quantity > item.maximumQuantity) throw new Error("quantity_invalid");
  let adjustment = 0;
  for (const group of item.optionGroups) {
    const values = answers[group.key] ?? [];
    if (group.required && values.length < Math.max(1, group.minimumSelections)) throw new Error(`option_required:${group.key}`);
    if (group.maximumSelections != null && values.length > group.maximumSelections) throw new Error(`option_too_many:${group.key}`);
    if (group.type === "SingleSelect" || group.type === "MultiSelect") {
      for (const key of values) {
        const choice = group.choices.find(candidate => candidate.key === key);
        if (!choice) throw new Error(`option_invalid:${group.key}`);
        adjustment = checkedAdd(adjustment, choice.priceAdjustmentCents);
      }
    } else if (group.type === "FreeText" && group.maximumTextLength != null && (values[0]?.length ?? 0) > group.maximumTextLength) throw new Error(`text_too_long:${group.key}`);
    else if (group.type === "Number" && values.length && !Number.isFinite(Number(values[0]))) throw new Error(`number_invalid:${group.key}`);
    else if (group.type === "Date" && values.length && !/^\d{4}-\d{2}-\d{2}$/.test(values[0])) throw new Error(`date_invalid:${group.key}`);
  }
  const unit = checkedAdd(item.basePriceCents, adjustment);
  if (unit < 0) throw new Error("negative_price");
  const total = checkedMultiply(unit, quantity);
  const deposit = calculateDeposit(total, item.depositRule.type, item.depositRule.value);
  return { catalogItemId: item.id, itemName: localizedItemName(item, language), quantity, baseUnitPriceCents: item.basePriceCents, selectedOptions: structuredClone(answers), optionAdjustmentPerUnitCents: adjustment, totalCents: total, depositCents: deposit, remainingCents: total - deposit, currencyCode: item.currencyCode };
}
export function validateOptionAnswer(item: CatalogItem, groupKey: string, raw: string): string[] | null {
  const group = item.optionGroups.find(candidate => candidate.key === groupKey); if (!group) return null;
  if (group.type === "SingleSelect" || group.type === "MultiSelect") {
    const parts = raw.split(",").map(normalize).filter(Boolean);
    const selected = parts.map(part => group.choices.find(choice => normalize(choice.key) === part || normalize(choice.englishLabel) === part || normalize(choice.arabicLabel) === part)?.key);
    if (selected.some(value => !value)) return null;
    const values = selected as string[];
    if (group.type === "SingleSelect" && values.length !== 1 || group.maximumSelections != null && values.length > group.maximumSelections) return null;
    return values;
  }
  const value = raw.trim();
  if (!value && group.required) return null;
  if (group.type === "FreeText" && group.maximumTextLength != null && value.length > group.maximumTextLength) return null;
  if (group.type === "Number" && !Number.isFinite(Number(value))) return null;
  if (group.type === "Date" && !/^\d{4}-\d{2}-\d{2}$/.test(value)) return null;
  return value ? [value] : [];
}
