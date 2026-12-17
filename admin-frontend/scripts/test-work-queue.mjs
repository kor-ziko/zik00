import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';

const source=await readFile(new URL('../src/utils/workQueue.ts',import.meta.url),'utf8');
const compiled=ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
const module={exports:{}};
vm.runInNewContext(compiled,{exports:module.exports,module});
const {parseWorkFilter,readSavedWorkFilters,nextWork,copyOrderNumbers}=module.exports;

assert.equal(parseWorkFilter(new URLSearchParams('state=FAKE&delayed=1')).state,'ALL');
assert.equal(parseWorkFilter(new URLSearchParams('state=PARTIAL&delayed=true')).delayed,true);
assert.equal(parseWorkFilter(new URLSearchParams({q:'a'.repeat(200)})).q.length,100);
assert.equal(readSavedWorkFilters('invalid-json').length,0);
assert.equal(readSavedWorkFilters('{"name":"invalid-root"}').length,0);
assert.equal(readSavedWorkFilters(JSON.stringify([{name:'x',q:'',state:'FAKE',delayed:false},{name:' ',q:'',state:'ALL',delayed:false},null])).length,0);
assert.equal(readSavedWorkFilters(JSON.stringify(Array.from({length:20},(_,i)=>({name:String(i),q:'',state:'ALL',delayed:false})))).length,10);
assert.equal(nextWork({stage:'CASE_WAIT',receiptState:'PARTIAL'}).path,'cases','active cases take priority over quantity correction');
assert.equal(nextWork({stage:'DONE',receiptState:'UNKNOWN'}).path,'shipping','completed orders must not suggest new receiving');
assert.equal(nextWork({stage:'AWAITING_ARRIVAL',receiptState:'WAITING'}).path,'warehouse');
assert.equal(nextWork({stage:'AWAITING_ARRIVAL',receiptState:'UNKNOWN'}).path,'inbound-progress');
assert.equal(nextWork({stage:'AWAITING_INSPECTION',receiptState:'EXCESS'}).path,'inbound-progress');
assert.equal(nextWork({stage:'AWAITING_INSPECTION',receiptState:'COMPLETE'}).path,'inspection');
assert.equal(nextWork({stage:'AWAITING_PACKING',receiptState:'COMPLETE'}).path,'packing');
assert.equal(nextWork({stage:'AWAITING_DISPATCH',receiptState:'COMPLETE'}).path,'dispatch-scan');
assert.equal(copyOrderNumbers([{id:1,orderNumber:'000001'},{id:2,orderNumber:null}]),'000001\n주문서 #2');
assert.equal(copyOrderNumbers([{id:1,orderNumber:'SAME'},{id:2,orderNumber:'SAME'}]),'SAME','multiple products sharing one payment must not duplicate copied order numbers');
console.log('Work queue: 17 checks passed');
