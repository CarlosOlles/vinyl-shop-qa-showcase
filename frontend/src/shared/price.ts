/**
 * A price as the shop shows it: `"19.90"` → `€19.90`. The API sends an exact
 * two-decimal string (docs/api-conventions.md, section 4); it is shown as is,
 * never parsed into a float. The shop has one currency, the euro.
 */
export function formatPrice(price: string): string {
  return `€${price}`;
}
