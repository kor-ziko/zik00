import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';

const catalog={countries:[{code:'JP',name:'일본'},{code:'KR',name:'대한민국'}],paymentMethods:[
 {code:'P000',label:'카드',description:'공통',countries:[],category:'공통 카드·해외 결제'},
 {code:'P354',label:'PayPay',description:'일본',countries:['JP'],category:'국가별 결제수단'},
 {code:'P302',label:'Kakao Pay',description:'한국',countries:['KR'],category:'국가별 결제수단'},
]};
let states=[],cursor=0,effects=[],saved=[];
const hooks={useState(initial){const i=cursor++;if(!(i in states))states[i]=initial;return[states[i],value=>states[i]=typeof value==='function'?value(states[i]):value];},useCallback(fn){return fn;},useEffect(fn){if(!effects.length)effects.push(fn);}};
const element=(type,props)=>({type,props:props??{}});
const api={findAll:async()=>[],create:async payload=>{saved.push(payload);return{...payload,id:1};},update:async(id,payload)=>{saved.push(payload);return{...payload,id};}};
const module={exports:{}};
const code=ts.transpileModule(await readFile(new URL('../src/components/settings_management/country_payment_method/CountryPaymentMethodPage.tsx',import.meta.url),'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022,jsx:ts.JsxEmit.ReactJSX}}).outputText;
vm.runInNewContext(code,{exports:module.exports,module,require:name=>name==='react'?hooks:name==='react/jsx-runtime'?{jsx:element,jsxs:element}:name.includes('api/settingsManagement')?{settingsEntryApi:()=>api,getCountryPaymentCatalog:async()=>catalog}:name.includes('useAdminPageRefresh')?{useAdminPageRefresh(){}}:{}});
const render=()=>{cursor=0;return module.exports.CountryPaymentMethodPage();};
function nodes(value){if(!value||typeof value!=='object')return[];if(Array.isArray(value))return value.flatMap(nodes);return[value,...nodes(value.props?.children)];}
function text(value){if(value==null)return'';if(Array.isArray(value))return value.map(text).join('');if(typeof value==='object')return text(value.props?.children);return String(value);}
const flush=()=>new Promise(resolve=>setImmediate(resolve));
render();effects[0]();await flush();let tree=render();
const labels=()=>nodes(tree).filter(n=>n.type==='label'&&nodes(n).some(n=>n.type==='code'));
assert.equal(nodes(tree).find(n=>n.props['aria-label']==='고객 국가').props.value,'JP');
assert.equal(labels().length,2);assert(!labels().some(n=>text(n).includes('Kakao')));
let paypay=labels().find(n=>text(n).includes('PayPay'));nodes(paypay).find(n=>n.type==='input').props.onChange();tree=render();
assert(nodes(tree).find(n=>n.type==='button'&&text(n)==='선택 국가에 저장').props.disabled,'approval must be explicit');
nodes(tree).find(n=>n.props['aria-label']==='고객 국가').props.onChange({target:{value:'KR'}});tree=render();
assert(labels().some(n=>text(n).includes('Kakao')));assert(!labels().some(n=>text(n).includes('PayPay')));
nodes(tree).find(n=>n.props['aria-label']==='고객 국가').props.onChange({target:{value:'JP'}});tree=render();
assert(nodes(labels().find(n=>text(n).includes('PayPay'))).find(n=>n.type==='input').props.checked,'draft survives country change');
nodes(tree).find(n=>n.type==='label'&&n.props.className==='country-payment-confirm').props.children[0].props.onChange({target:{checked:true}});tree=render();
const save=nodes(tree).find(n=>n.type==='button'&&text(n)==='선택 국가에 저장');assert(!save.props.disabled);save.props.onClick();await flush();tree=render();
assert.equal(saved[0].code,'JP');assert.equal(saved[0].fields.paymentMethods,'P354');assert.equal(saved[0].fields.contractConfirmed,'true');
nodes(tree).find(n=>n.type==='button'&&text(n)==='전체 선택 해제').props.onClick();tree=render();nodes(tree).find(n=>n.type==='button'&&text(n)==='선택 국가에 저장').props.onClick();await flush();tree=render();
assert.equal(saved[1].fields.paymentMethods,'','empty selection explicitly disables country');
nodes(tree).find(n=>n.props['aria-label']==='고객 국가').props.onChange({target:{value:'*'}});tree=render();
assert.equal(labels().length,3);assert(!nodes(tree).some(n=>n.type==='button'&&text(n)==='선택 국가에 저장'));
assert(labels().every(n=>nodes(n).find(n=>n.type==='input').props.disabled));
console.log('Country payments: country filtering, draft isolation, approval, save, disable, read-only full catalogue passed.');
