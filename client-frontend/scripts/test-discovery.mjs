import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import vm from 'node:vm';
import ts from 'typescript';

async function compile(path,require,globals={}){
 const source=await readFile(new URL(path,import.meta.url),'utf8');
 const code=ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022,jsx:ts.JsxEmit.ReactJSX}}).outputText;
 const module={exports:{}};vm.runInNewContext(code,{exports:module.exports,module,require,Response,Error,...globals});return module.exports;
}
const loginFailure=await compile('../src/auth/loginFailure.ts',()=>({}));
assert.ok(loginFailure.loginFailureMessage('oauth-session').includes('쿠키'));
assert.ok(loginFailure.loginFailureMessage('oauth-configuration').includes('Callback'));
assert.ok(!loginFailure.loginFailureMessage('secret-token').includes('secret-token'));
const feedback=await compile('../src/discovery/searchFeedback.ts',()=>({}));
assert.equal(feedback.searchFeedback(null,{ai:false,liveSearch:false},true,true).length,2);
assert.ok(feedback.searchFeedback({searchStatus:'UNAUTHORIZED'},null,false,true)[0].includes('인증'));
assert.ok(feedback.searchFeedback({searchStatus:'DAILY_LIMIT'},null,false,true)[0].includes('한도'));
assert.equal(feedback.searchFeedback({searchStatus:'LIVE',analysisMode:'OPENAI'},null,false,true).length,0);
assert.ok(feedback.searchFeedback({searchStatus:'LIVE',japaneseSearchStatus:'UNAVAILABLE'},null,false,true)[0].includes('일본'));
assert.ok(feedback.searchFeedback({analysisMode:'LOCAL_FALLBACK'},null,false,false)[0].includes('AI'));
assert.equal(await feedback.discoveryResponse(new Response('{"ok":true}',{status:200})).then(v=>v.ok),true);
assert.equal(await feedback.discoveryResponse(new Response(null,{status:204})),undefined);
await assert.rejects(feedback.discoveryResponse(new Response('{"messages":["다른 작업자가 변경했습니다. 새로 조회하세요."]}',{status:409})),/다른 작업자가/);
await assert.rejects(feedback.discoveryResponse(new Response('{"messages":[null,42,"입고 수량을 확인하세요."]}',{status:400})),/입고 수량/);
await assert.rejects(feedback.discoveryResponse(new Response('{"messages":[],"detail":"정산을 확인하세요."}',{status:400})),/정산/);
await assert.rejects(feedback.discoveryResponse(new Response('Invalid CORS request',{status:403})),/접속 주소/);
await assert.rejects(feedback.discoveryResponse(new Response('<html>gateway body</html>',{status:502})),/서버에 연결/);
await assert.rejects(feedback.discoveryResponse(new Response('<html>not an API</html>',{status:200})),/응답 형식/);
await assert.rejects(feedback.discoveryResponse(new Response('',{status:401})),/로그인/);
await assert.rejects(feedback.discoveryResponse(new Response('',{status:429})),/요청이 많습니다/);

// Render the actual carousel with controlled React hooks and time, without touching production content.
let banners=[],states=[],effects=[],pending=[],cursor=0,nextTimer=0;
const timers=new Map();const document={hidden:false};let reduced=false;
const hooks={useState(initial){const index=cursor++;if(!(index in states))states[index]=initial;return[states[index],value=>{states[index]=typeof value==='function'?value(states[index]):value}];},
 useEffect(run,deps){const index=cursor++,old=effects[index];if(!old||deps.some((v,i)=>!Object.is(v,old.deps[i])))pending.push(()=>{old?.cleanup?.();effects[index]={deps,cleanup:run()}});}};
const element=(type,props)=>({type,props:props||{}});
const window={matchMedia:()=>({get matches(){return reduced}}),setInterval(fn){const id=++nextTimer;timers.set(id,fn);return id;},clearInterval:id=>timers.delete(id)};
const component=await compile('../src/discovery/HomeBanner.tsx',name=>name==='react'?hooks:name==='react/jsx-runtime'?{jsx:element,jsxs:element}:name.includes('HomepageContentContext')?{useHomepageContent:()=>banners}:name.includes('managedLink')?{managedHref:value=>value||''}:{},{window,document});
function render(){cursor=0;pending=[];const tree=component.default({korean:true,fallback:'FALLBACK'});pending.forEach(run=>run());return tree;}
function nodes(tree){if(!tree||typeof tree!=='object')return[];return[tree,...[tree.props.children].flat(Infinity).flatMap(nodes)];}
function text(tree){if(Array.isArray(tree))return tree.map(text).join('');if(tree&&typeof tree==='object')return text(tree.props.children);return tree??'';}
function tick(){[...timers.values()].forEach(fn=>fn());return render();}
function click(tree,label){const node=nodes(tree).find(n=>n.props['aria-label']===label);assert.ok(node,label);node.props.onClick();return render();}
const banner=(id,title,linkUrl='')=>({id,title,linkUrl,imageUrl:'/test.png',subtitle:'',content:''});
assert.equal(render(),'FALLBACK');assert.equal(timers.size,0);
banners=[banner(1,'ONE')];let tree=render();assert.equal(timers.size,0);assert.ok(text(tree).includes('ONE'));
banners.push(banner(2,'TWO'));tree=render();assert.equal(timers.size,1);tree=tick();assert.ok(text(tree).includes('TWO'));
document.hidden=true;tree=tick();assert.ok(text(tree).includes('TWO'));document.hidden=false;
reduced=true;tree=tick();assert.ok(text(tree).includes('TWO'));reduced=false;
tree=click(tree,'자동 회전 정지');assert.equal(timers.size,0);
tree=click(tree,'이전 배너');assert.ok(text(tree).includes('ONE'));
tree=click(tree,'다음 배너');assert.ok(text(tree).includes('TWO'));
tree=click(tree,'자동 회전 재개');assert.equal(timers.size,1);
banners=[banner(3,'UNSAFE','javascript:alert(1)')];tree=render();assert.equal(timers.size,0);assert.equal(nodes(tree).filter(n=>n.type==='a').length,0);
console.log('Discovery checks passed: search readiness, auth/limit/outage messages, invalid API responses, banner rotation/pause/manual navigation/visibility/reduced motion/link safety.');
const security=await compile('../../scripts/frontendSecurity.ts',()=>({}));
for(const path of ['/.env','/.env.local','/.git/config','/.aws/credentials','/nested/.ENV','/%2eenv','/%252eenv','/bad%zz'])assert.equal(security.sensitivePath(path),true,path);
for(const path of ['/api/auth/csrf','/search/url','/assets/index.js','/src/main.tsx','/favicon.ico'])assert.equal(security.sensitivePath(path),false,path);
console.log('Frontend secret-path blocking passed.');
const crop=await compile('../src/discovery/imageCrop.ts',()=>({}));
const selected=crop.imageCrop(1200,600,{x:25,y:10,size:50});
assert.equal(selected.sx,300);assert.equal(selected.sy,60);assert.equal(selected.sw,600);assert.equal(selected.sh,300);assert.equal(selected.width/selected.height,2);
const scaled=crop.imageCrop(2000,1000,{x:0,y:0,size:100});assert.equal(scaled.width,768);assert.equal(scaled.height,384);
assert.throws(()=>crop.imageCrop(100,100,{x:90,y:0,size:50}));assert.throws(()=>crop.imageCrop(10000,10000,{x:0,y:0,size:100}));
console.log('Image selection coordinates, bounds, output size and aspect ratio passed.');
const tracking=await compile('../src/discovery/trackingCopy.ts',()=>({}));
assert.equal(tracking.trackingStatus('DELIVERED',true),'배송 완료');
assert.equal(tracking.trackingStatus('INTERNAL_ERROR_WITH_SECRET',true),'배송 상태 확인 중');
assert.equal(tracking.trackingTime('invalid',true),'시간 미확인');
assert.ok(!tracking.trackingTime('2026-12-16T00:00:00Z',false).includes('Invalid'));
console.log('Readable tracking states and invalid event time fallback passed.');

// Exercise the login component: unavailable providers must not navigate.
{
 let loginStates=[],loginEffects=[],loginCursor=0;
 const loginHooks={useState(initial){const i=loginCursor++;if(!(i in loginStates))loginStates[i]=initial;return[loginStates[i],value=>{loginStates[i]=value}];},useEffect(fn){loginCursor++;if(!loginEffects.length)loginEffects.push(fn);}};
 const loginWindow={location:{search:'',reload(){}},};
 const Login=await compile('../src/components/auth/LoginPage.tsx',name=>name==='react'?loginHooks:name==='react/jsx-runtime'?{jsx:element,jsxs:element}:name.includes('authNavigation')?{safeReturnTo:()=>'/orders',rememberLoginDestination:()=>{}}:name.includes('loginFailure')?loginFailure:{default:'stub'},{window:loginWindow,URLSearchParams,AbortSignal,fetch:async()=>({ok:true,json:async()=>[{id:'google',available:true},{id:'kakao',available:false},{id:'naver',available:true},{id:'line',available:false}]})});
 const renderLogin=()=>{loginCursor=0;return Login.default();};
 let loginTree=renderLogin();
 assert.equal(nodes(loginTree).filter(n=>n.type==='a'&&n.props.href?.startsWith('/oauth2')).length,0);
 loginEffects[0]();await new Promise(resolve=>setImmediate(resolve));loginTree=renderLogin();
 assert.equal(nodes(loginTree).filter(n=>n.type==='a'&&n.props.href?.startsWith('/oauth2')).length,2);
 const disabled=nodes(loginTree).find(n=>n.type==='a'&&n.props.className==='social-login-button kakao');
 assert.equal(disabled.props['aria-disabled'],true);assert.equal(disabled.props.href,undefined);
 let prevented=false;disabled.props.onClick({preventDefault(){prevented=true;}});assert.equal(prevented,true);
}
console.log('Social login availability, disabled navigation and error classification passed.');

const progress=await compile('../src/discovery/orderProgress.ts',()=>({}));
assert.equal(progress.orderGroup('국내 배송중'),'BUY');
assert.equal(progress.orderGroup('LOCAL_SHIPPING'),'BUY');
assert.equal(progress.orderGroup('국제 배송중'),'SHIP');
assert.equal(progress.orderGroup('포장중'),'WAREHOUSE');
assert.equal(progress.orderGroup('배송완료'),'DONE');
console.log('Korea inbound and Japan international delivery stages remain distinct.');
