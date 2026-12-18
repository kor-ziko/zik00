import assert from 'node:assert/strict';
import {readFile,readdir} from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';
const data=JSON.parse(await readFile(new URL('../src/i18n/messages.json',import.meta.url),'utf8'));
const source=await readFile(new URL('../src/i18n/text.ts',import.meta.url),'utf8');
const code=ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
const module={exports:{}};vm.runInNewContext(code,{exports:module.exports,module,require:()=>({default:data})});const text=module.exports;
for(const locale of ['ko','ja','en']){text.setUiLocale(locale);assert.equal(text.getUiLocale(),locale);assert.notEqual(text.uiText('배송지'),undefined);const object={id:'JP',currency:'JPY'};assert.equal(text.uiText(object),object);assert.equal(text.uiText('JP'),'JP');assert.equal(text.uiText('JPY'),'JPY');assert.equal(text.uiText('MY_PRODUCT_고객원문'),'MY_PRODUCT_고객원문');}
assert.equal(text.translateText('배송지','en'),'Delivery address');assert.equal(text.translateText('배송지','ja'),'配送先');
text.setUiLocale('en');assert.equal(text.uiFormat('{0} 결제하기','JPY 1,234'),'Pay JPY 1,234');assert.equal(text.translateText('配送照会は準備中','en'),'Tracking is not configured');
for(const key of JSON.parse(await readFile(new URL('../src/i18n/interface-keys.json',import.meta.url),'utf8'))){assert(data[key]?.ja,`Japanese missing: ${key}`);assert(data[key]?.en,`English missing: ${key}`);}
for(const [key,row] of Object.entries(data)){if(!/\{\d+\}/.test(key)||!row.en)continue;const fields=value=>[...value.matchAll(/\{\d+\}/g)].map(match=>match[0]).sort().join(',');assert.equal(fields(row.en),fields(key),`English template parameters changed: ${key}`);assert.equal(fields(row.ja),fields(key),`Japanese template parameters changed: ${key}`);}
const nativeTokens=new Set(['한국어','日本語','회원탈퇴']);let files=0;
async function scan(dir){for(const entry of await readdir(dir,{withFileTypes:true})){const file=new URL(entry.name+(entry.isDirectory()?'/':''),dir);if(entry.isDirectory())await scan(file);else if(entry.name.endsWith('.tsx')){files++;const s=ts.createSourceFile(entry.name,await readFile(file,'utf8'),ts.ScriptTarget.Latest,true,ts.ScriptKind.TSX);function walk(node){if(ts.isJsxText(node)){const value=node.text.replace(/\s+/g,' ').trim();if(/[가-힣ぁ-ヿ一-鿿]/.test(value)&&!nativeTokens.has(value))assert.fail(`Unlocalized JSX text in ${entry.name}: ${value}`);}ts.forEachChild(node,walk);}walk(s);}}}
await scan(new URL('../src/components/',import.meta.url));await scan(new URL('../src/discovery/',import.meta.url));
const mypage=await readFile(new URL('../src/components/mypage/MypagePage.tsx',import.meta.url),'utf8');assert(mypage.includes("confirmation !== '회원탈퇴'"));assert(mypage.includes('<b>회원탈퇴</b>'),'withdrawal confirmation token must stay literal');
const html=await readFile(new URL('../index.html',import.meta.url),'utf8');assert(!html.includes('translate="no"'));assert(!html.includes('content="notranslate"'));
console.log(`Interface localization passed: ${files} screens/modules, language switching, template values, immutable codes and original content.`);
