import data from '../data/orders.json';

export interface OrderCase {
  id: string;
  label: string;
  code: string;
  size?: number;
  rows?: (number | string)[][];
  error?: string;
}

const orders = data as Record<string, { cases: OrderCase[] }>;

export function casesOf(order: string): OrderCase[] {
  const entry = orders[order];
  if (!entry) throw new Error(`No order named ${order} in orders.json`);
  return entry.cases;
}

export function caseOf(order: string, id: string): OrderCase {
  const found = casesOf(order).find((c) => c.id === id);
  if (!found) throw new Error(`No case ${id} for ${order} in orders.json`);
  return found;
}
