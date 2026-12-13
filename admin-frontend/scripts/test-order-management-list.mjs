import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';

// Exercise the shared loader with a mock transport; no browser, database, or new test dependency required.
const source = await readFile(new URL('../src/utils/orderManagementList.ts', import.meta.url), 'utf8');
const compiled = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 } }).outputText;

function harness(products, orders, numberRows = []) {
  const calls = { registrations: [], batches: [], productQueries: [], orderQueries: [] };
  const api = {
    agencyManagementApi: { orderProducts: async (...args) => { calls.productQueries.push(args); return products; } },
    warehouseApi: {
      orders: async (...args) => { calls.orderQueries.push(args); return orders; },
      numbers: async ids => { calls.batches.push(ids); return numberRows.filter(row => ids.includes(row.purchaseId)); },
      registerPurchase: async id => { calls.registrations.push(id); return order(1000 + id, id); },
    },
  };
  const module = { exports: {} };
  vm.runInNewContext(compiled, { exports: module.exports, module, require: () => api });
  return { ...module.exports, calls };
}
function product(id, memberId = 7) {
  return { purchaseId: id, memberId, memberName: `회원 ${memberId}`, productName: `상품 ${id}`, orderNumber: `PAY-${id}`,
    quantity: 2, paymentAmount: 12000, paymentCurrency: 'KRW', orderStatus: '결제완료', orderedDate: '2026-12-13' };
}
function order(id, purchaseId = null, memberId = 7, serviceType = 'PURCHASE') {
  return { id, purchaseId, memberId, serviceType, memberName: `회원 ${memberId}`, productName: `상품 ${purchaseId ?? id}`,
    version: 0, localTrackingNumber: 'TRACK-1', externalOrderNumber: 'VENDOR-1', carrier: 'CJ', requestedAt: '2026-12-13T00:00:00Z' };
}

{
  const existing = order(9, 1);
  const test = harness([product(1), product(2)], [existing, order(10)], [{ purchaseId: 1, order: existing, trackingEditable: true }]);
  const result = await test.loadOrderManagementList(' test ', 'PURCHASE');
  assert.equal(result.entries.length, 3, 'paid products and standalone requests should share one list without duplicates');
  assert.equal(result.entries[1].order, null, 'unregistered paid products must be visible');
  assert.equal(test.calls.registrations.length, 0, 'reading the list must never create warehouse orders');
  assert.deepEqual(test.calls.productQueries[0], ['test', 'PURCHASE']);
  assert.equal(result.entries[0].order.carrier, 'CJ');
  const selected = await test.resolveManagedOrder(result.entries[1]);
  assert.equal(test.calls.registrations[0], 2, 'only selecting an unregistered product should register it');
  assert.equal(selected.orderNumber, 'PAY-2');
  assert.equal(selected.memberName, '회원 7');
  const reselected = await test.resolveManagedOrder(result.entries[0]);
  assert.equal(reselected.id, 9, 'existing warehouse IDs must remain stable');
  assert.equal(test.calls.registrations.length, 1);
}
{
  const test = harness([product(1, 7), product(2, 8)], [order(9, null, 7), order(10, null, 8)]);
  const result = await test.loadOrderManagementList('', 'PURCHASE', { memberId: 7 });
  assert.equal(result.entries.length, 2);
  assert.ok(result.entries.every(entry => entry.memberId === 7), 'member selectors must never show another member');
  const scoped = await test.loadOrderManagementList('', 'PURCHASE', { memberId: 7, purchaseId: 1 });
  assert.equal(scoped.entries.length, 1);
  assert.equal(scoped.entries[0].purchaseId, 1);
}
{
  const test = harness([product(1)], [order(9, null, 7, 'DELIVERY'), order(10)]);
  const result = await test.loadOrderManagementList('', 'DELIVERY');
  assert.equal(result.entries.length, 1);
  assert.equal(result.entries[0].serviceType, 'DELIVERY');
  assert.equal(test.calls.batches.length, 0, 'delivery-only lists must not request empty product number batches');
}
{
  const test = harness(Array.from({ length: 1001 }, (_, index) => product(index + 1)), []);
  const result = await test.loadOrderManagementList();
  assert.equal(result.entries.length, 1001, 'paid products must not disappear behind the warehouse 100-row limit');
  assert.equal(test.calls.batches.length, 3);
  assert.ok(test.calls.batches.every(ids => ids.length <= 500));
}
console.log('Shared order list: unregistered products, duplicates, selection, member/product scopes, service types, and 500-item batching passed.');
