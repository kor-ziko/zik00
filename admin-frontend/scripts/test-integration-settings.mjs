import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';
const groups=['Google 로그인','카카오 로그인','네이버 로그인','LINE 로그인','쇼핑몰 · 11번가 상품검색','쇼핑몰 · 네이버 쇼핑검색','쇼핑몰 · SSG 제휴 상품검색','Brave','OpenAI','Browserless','Eximbay 결제','카카오 상담','LINE','Delivery Tracker','환율·세관 자료','사용량'];
const fields=groups.map((group,index)=>({key:'key'+index,label:'사용',group,kind:'BOOLEAN',value:'false',secret:false,configured:true,overridden:false,version:0}));
let states=[],cursor=0,effects=[];
const hooks={useState(initial){const i=cursor++;if(!(i in states))states[i]=typeof initial==='function'?initial():initial;return[states[i],value=>{states[i]=typeof value==='function'?value(states[i]):value;}];},useMemo(fn){return fn();},useEffect(fn){const i=cursor++;if(!(i in effects))effects[i]=fn;}};
const element=(type,props)=>({type,props:props??{}});
function nodes(value){if(!value||typeof value!=='object')return[];if(Array.isArray(value))return value.flatMap(nodes);return[value,...nodes(value.props?.children)];}
function text(value){if(value==null)return'';if(Array.isArray(value))return value.map(text).join('');if(typeof value==='object')return text(value.props?.children);return String(value);}
const source=await readFile(new URL('../src/components/settings_management/operations/IntegrationSettingsPage.tsx',import.meta.url),'utf8');
const code=ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022,jsx:ts.JsxEmit.ReactJSX}}).outputText;
const module={exports:{}};
vm.runInNewContext(code,{exports:module.exports,module,require:name=>name==='react'?hooks:name==='react/jsx-runtime'?{jsx:element,jsxs:element}:name.includes('api/agencyManagement')?{request:async path=>path.endsWith('/countries')?[{code:'JP',name:'일본'},{code:'KR',name:'대한민국'}]:fields}:name.includes('api/settingsManagement')?{mailAddressApi:{find:async()=>({active:false})}}:{}});
const render=()=>{cursor=0;return module.exports.IntegrationSettingsPage();};
render();effects.filter(Boolean).forEach(effect=>effect());await new Promise(resolve=>setImmediate(resolve));let tree=render();
assert.equal(nodes(tree).filter(n=>n.type==='details'&&n.props.className==='integration-category').length,7);
assert.equal(nodes(tree).filter(n=>n.type==='button'&&n.props['aria-controls']==='integration-detail').length,17);
const search=nodes(tree).find(n=>n.type==='input'&&n.props['aria-label']==='서비스 검색');search.props.onChange({target:{value:'상품 검색'}});tree=render();
assert.equal(nodes(tree).filter(n=>n.type==='button'&&n.props['aria-controls']==='integration-detail').length,4,'category search must include dynamic SSG and Brave');
const eleven=nodes(tree).find(n=>n.type==='button'&&text(n).includes('11번가'));eleven.props.onClick();tree=render();
assert.equal(nodes(tree).find(n=>n.type==='section'&&n.props.id==='integration-detail').props['aria-label'],'쇼핑몰 · 11번가 상품검색 연결 설정');
assert.equal(nodes(tree).find(n=>n.type==='button'&&n.props['aria-current']==='page').props.className,'active');
assert.equal(nodes(tree).filter(n=>n.type==='details'&&n.props.open).length,1);
const lineShortcut=nodes(tree).find(n=>n.type==='button'&&text(n)==='LINE 로그인 설정');lineShortcut.props.onClick();tree=render();assert.equal(nodes(tree).find(n=>n.type==='section'&&n.props.id==='integration-detail').props['aria-label'],'LINE 로그인 연결 설정');assert.equal(nodes(tree).filter(n=>n.type==='details'&&n.props.open).length,2);
console.log('Integration settings: category grouping, category search, selection and detail linkage passed.');
