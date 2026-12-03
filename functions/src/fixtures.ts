import { CatalogItem } from "./domain";
export const cakeCatalog: CatalogItem[] = [{
  id: "cake", active: true, englishName: "Birthday Cake", arabicName: "كعكة عيد ميلاد", englishDescription: "", arabicDescription: "", aliases: ["cake", "كيكة"],
  basePriceCents: 10000, currencyCode: "EGP", minimumQuantity: 1, maximumQuantity: 5, depositRule: { type: "Percentage", value: 2500 }, alwaysRequiresApproval: false, sortOrder: 0,
  optionGroups: [{ key: "size", englishLabel: "Size", arabicLabel: "الحجم", type: "SingleSelect", required: true, minimumSelections: 1, maximumSelections: 1, requiresMerchantReview: false, sortOrder: 0,
    choices: [{ key: "small", englishLabel: "Small", arabicLabel: "صغير", priceAdjustmentCents: 0, sortOrder: 0 }, { key: "large", englishLabel: "Large", arabicLabel: "كبير", priceAdjustmentCents: 5000, sortOrder: 1 }] }],
}];
