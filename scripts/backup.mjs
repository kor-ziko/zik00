import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {spawn,execFileSync} from 'node:child_process';
import {randomBytes,randomUUID,createHash,createCipheriv,createDecipheriv} from 'node:crypto';
import {Readable,Transform} from 'node:stream';
import {pipeline} from 'node:stream/promises';
import {createGzip,createGunzip} from 'node:zlib';

export const workspace=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const magic=Buffer.from('ZIK00B1\n');
export function inside(value){
 const target=path.resolve(workspace,value);
 if(!target.startsWith(workspace+path.sep))throw new Error('zik00 외부 경로는 허용하지 않습니다.');
 let current=workspace;
 for(const segment of path.relative(workspace,target).split(path.sep)){
  current=path.join(current,segment);if(fs.existsSync(current)&&fs.lstatSync(current).isSymbolicLink())throw new Error('링크 경로는 허용하지 않습니다.');
 }
 return target;
}
function privatePath(target){
 if(process.platform==='win32'){
  const identity=execFileSync('whoami.exe',['/user','/fo','csv','/nh'],{encoding:'utf8',windowsHide:true});
  const sid=identity.match(/S-1-5-(?:\d+-)*\d+/)?.[0];if(!sid)throw new Error('백업 파일 소유자를 확인할 수 없습니다.');
  const directory=fs.statSync(target).isDirectory(),inherit=directory?'(OI)(CI)':'';
  execFileSync('icacls.exe',[target,'/inheritance:r','/grant:r',`*${sid}:${inherit}F`,`*S-1-5-18:${inherit}F`],{stdio:'pipe',windowsHide:true});
 }else fs.chmodSync(target,fs.statSync(target).isDirectory()?0o700:0o600);
}
function mkdir(value){const target=inside(value);fs.mkdirSync(target,{recursive:true,mode:0o700});privatePath(target);return target;}
export function envProperties(text){
 const values={};const joined=text.replace(/\\\r?\n[ \t]*/g,'');
 for(const line of joined.split(/\r?\n/)){
  const match=line.match(/^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$/);if(!match)continue;
  values[match[1]]=match[2].trim().replace(/\\u([0-9a-fA-F]{4})|\\(.)/g,(_,hex,char)=>hex?String.fromCharCode(parseInt(hex,16)):({n:'\n',r:'\r',t:'\t',f:'\f'}[char]??char));
 }
 return values;
}
function settings(){return {...envProperties(fs.readFileSync(inside('.env'),'utf8')),...process.env};}
function database(env){
 const uri=new URL((env.SPRING_DATASOURCE_URL||'jdbc:mysql://localhost:3306/shop').replace(/^jdbc:/,''));
 const name=decodeURIComponent(uri.pathname.slice(1));if(!/^[A-Za-z0-9_]+$/.test(name)||uri.protocol!=='mysql:'||uri.username||uri.password)throw new Error('MySQL 연결 URL 형식을 확인하세요.');
 if(!env.SPRING_DATASOURCE_USERNAME||env.SPRING_DATASOURCE_PASSWORD===undefined)throw new Error('DB 계정 환경 설정이 필요합니다.');
 return {host:uri.hostname,port:uri.port||'3306',name,user:env.SPRING_DATASOURCE_USERNAME,password:env.SPRING_DATASOURCE_PASSWORD};
}
function mysqlTool(name){
 const candidates=[process.env.MYSQL_BIN_DIR&&path.join(process.env.MYSQL_BIN_DIR,name+'.exe'),path.join(process.env.ProgramFiles||'C:/Program Files','MySQL/MySQL Server 8.0/bin',name+'.exe')].filter(Boolean);
 for(const candidate of candidates)if(fs.existsSync(candidate))return candidate;
 throw new Error('MySQL 8 mysql.exe·mysqldump.exe가 필요합니다. MYSQL_BIN_DIR로 설치 폴더를 지정하세요.');
}
async function mysql(db,sql,inputFile){
 const args=['--protocol=TCP','--host='+db.host,'--port='+db.port,'--user='+db.user,'--default-character-set=utf8mb4','--batch','--raw','--skip-column-names','--binary-mode'];
 if(inputFile)args.push(db.name);else args.push('--execute='+sql);
 return child(mysqlTool('mysql'),args,db,inputFile);
}
async function child(exe,args,db,inputFile){
 return new Promise((resolve,reject)=>{
  const proc=spawn(exe,args,{cwd:workspace,windowsHide:true,env:{...process.env,MYSQL_PWD:db.password,MYSQL_HISTFILE:process.platform==='win32'?'NUL':'/dev/null'},stdio:['pipe','pipe','pipe']});
  let output='',errorBytes=0;proc.stdout.setEncoding('utf8');proc.stdout.on('data',part=>{output+=part;if(output.length>8_000_000)proc.kill();});proc.stderr.on('data',part=>{errorBytes+=part.length;});
  proc.on('error',()=>reject(new Error('MySQL 도구를 실행하지 못했습니다.')));
  proc.on('close',code=>code===0?resolve(output):reject(new Error(`MySQL 작업 실패 (종료 코드 ${code}, 오류 출력 ${errorBytes}바이트). 계정·권한·연결을 확인하세요.`)));
  if(inputFile){const stream=fs.createReadStream(inputFile);stream.on('error',()=>{proc.kill();reject(new Error('복구 SQL 파일을 읽지 못했습니다.'));});stream.pipe(proc.stdin);}else proc.stdin.end();
  proc.stdin.on('error',()=>{});
 });
}
const ident=value=>'`'+value.replaceAll('`','``')+'`';
async function snapshot(db){
 const rows=(await mysql(db,`SELECT TABLE_NAME,ENGINE FROM information_schema.TABLES WHERE TABLE_SCHEMA='${db.name}' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME`)).trim().split('\n').filter(Boolean).map(row=>row.trimEnd().split('\t'));
 if(!rows.length)throw new Error('백업할 테이블이 없습니다.');
 if(rows.some(([table,engine])=>!/^\w+$/.test(table)||engine!=='InnoDB'))throw new Error('이 도구는 InnoDB 기본 테이블을 지원합니다. 다른 객체는 별도 DBA 백업이 필요합니다.');
 const unsupported=await mysql(db,`SELECT (SELECT COUNT(*) FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA='${db.name}')+(SELECT COUNT(*) FROM information_schema.ROUTINES WHERE ROUTINE_SCHEMA='${db.name}')+(SELECT COUNT(*) FROM information_schema.EVENTS WHERE EVENT_SCHEMA='${db.name}')+(SELECT COUNT(*) FROM information_schema.VIEWS WHERE TABLE_SCHEMA='${db.name}')`);
 if(Number(unsupported.trim()))throw new Error('뷰·트리거·루틴·이벤트가 있어 일반 백업으로는 누락될 수 있습니다. DBA 백업이 필요합니다.');
 const tables=rows.map(([table])=>table);
 const queries=tables.map(table=>`SELECT '${table}',COUNT(*) FROM ${ident(db.name)}.${ident(table)}; CHECKSUM TABLE ${ident(db.name)}.${ident(table)} EXTENDED;`).join('\n');
 const data=(await mysql(db,queries)).trim().split('\n').map(row=>row.trimEnd().split('\t'));
 return tables.map((name,index)=>({name,rows:data[index*2][1],checksum:data[index*2+1][1]}));
}
async function hashFile(file){const hash=createHash('sha256');for await(const chunk of fs.createReadStream(file))hash.update(chunk);return hash.digest('hex');}
async function filesUnder(root){
 const found=[];if(!fs.existsSync(root))return found;
 for(const entry of fs.readdirSync(root,{withFileTypes:true})){
  const file=inside(path.join(root,entry.name));if(entry.isSymbolicLink())throw new Error('업로드 폴더에 링크가 있습니다.');
  if(entry.isDirectory())found.push(...await filesUnder(file));else if(entry.isFile())found.push(file);else throw new Error('일반 파일이 아닌 업로드 항목이 있습니다.');
 }
 return found.sort();
}
export function safeEntry(name){return typeof name==='string'&&name.length<1500&&!name.includes('\\')&&!name.includes(':')&&!name.startsWith('/')&&!name.split('/').some(part=>!part||part==='.'||part==='..')&&(name==='manifest.json'||name==='database.sql'||name.startsWith('uploads/'));}
export async function encryptBundle(entries,archive,key){
 if(entries.length>100000||entries.reduce((total,entry)=>total+fs.statSync(entry.file).size+16384,0)>20*1024**3)throw new Error('백업 파일 개수·크기 상한 초과 (100,000개 / 20GB).');
 const nonce=randomBytes(12),cipher=createCipheriv('aes-256-gcm',key,nonce);cipher.setAAD(magic);
 fs.writeFileSync(archive,Buffer.concat([magic,nonce]),{flag:'wx',mode:0o600});privatePath(archive);
 async function* pack(){for(const entry of entries){yield Buffer.from(JSON.stringify({path:entry.name,size:fs.statSync(entry.file).size,sha256:await hashFile(entry.file)})+'\n');yield* fs.createReadStream(entry.file);yield Buffer.from('\n');}}
 await pipeline(Readable.from(pack()),createGzip(),cipher,fs.createWriteStream(archive,{flags:'a'}));fs.appendFileSync(archive,cipher.getAuthTag());
}
export async function decryptBundle(archive,key,folder){
 const size=fs.statSync(archive).size;if(size<36)throw new Error('백업 파일이 너무 짧습니다.');
 const handle=fs.openSync(archive,'r'),head=Buffer.alloc(20),tag=Buffer.alloc(16);try{fs.readSync(handle,head,0,20,0);fs.readSync(handle,tag,0,16,size-16);}finally{fs.closeSync(handle);}
 if(!head.subarray(0,8).equals(magic))throw new Error('지원하지 않는 백업 형식입니다.');
 const decipher=createDecipheriv('aes-256-gcm',key,head.subarray(8));decipher.setAAD(magic);decipher.setAuthTag(tag);
 const payload=inside(path.join(folder,'authenticated-payload.bin'));let bytes=0;
 try{await pipeline(fs.createReadStream(archive,{start:20,end:size-17}),decipher,createGunzip(),new Transform({transform(chunk,encoding,done){bytes+=chunk.length;done(bytes>20*1024**3?new Error('복구 크기 상한 초과'):null,chunk);}}),fs.createWriteStream(payload,{flags:'wx',mode:0o600}));}catch{if(fs.existsSync(payload))fs.unlinkSync(payload);throw new Error('백업 인증 실패: 키가 다르거나 파일이 손상되었습니다. DB는 변경하지 않았습니다.');}
 const input=fs.createReadStream(payload)[Symbol.asyncIterator]();let buffer=Buffer.alloc(0),ended=false;
 async function fill(){if(ended)return false;const part=await input.next();if(part.done){ended=true;return false;}buffer=Buffer.concat([buffer,part.value]);return true;}
 async function line(){while(!buffer.includes(10)&&await fill()){if(!buffer.includes(10)&&buffer.length>16384)throw new Error('백업 헤더 길이 초과');}if(!buffer.length)return null;const end=buffer.indexOf(10);if(end<0||end>16384)throw new Error('백업 헤더 손상');const value=buffer.subarray(0,end).toString('utf8');buffer=buffer.subarray(end+1);return value;}
 const extracted=[];
 try{for(let count=0;;count++){
  const header=await line();if(header===null)break;if(count>=100000)throw new Error('파일 개수 상한 초과');const entry=JSON.parse(header);
  if(!safeEntry(entry.path)||extracted.some(item=>item.path===entry.path)||!Number.isSafeInteger(entry.size)||entry.size<0||entry.size>20*1024**3||!/^\w{64}$/.test(entry.sha256))throw new Error('백업 파일 경로·크기 오류');
  const target=inside(path.join(folder,...entry.path.split('/')));fs.mkdirSync(path.dirname(target),{recursive:true});const output=fs.openSync(target,'wx',0o600),hash=createHash('sha256');let remaining=entry.size;
  try{while(remaining){if(!buffer.length&&!await fill())throw new Error('백업 내용 누락');const chunk=buffer.subarray(0,Math.min(buffer.length,remaining));let written=0;while(written<chunk.length){const amount=fs.writeSync(output,chunk,written,chunk.length-written);if(!amount)throw new Error('복구 파일을 쓰지 못했습니다.');written+=amount;}hash.update(chunk);remaining-=chunk.length;buffer=buffer.subarray(chunk.length);}}finally{fs.closeSync(output);}
  if(!buffer.length)await fill();if(buffer[0]!==10)throw new Error('백업 경계 손상');buffer=buffer.subarray(1);if(hash.digest('hex')!==entry.sha256)throw new Error('파일 해시 불일치');extracted.push(entry);
 }}finally{await input.return?.();fs.unlinkSync(payload);}
 const manifest=JSON.parse(fs.readFileSync(path.join(folder,'manifest.json'),'utf8'));
 if(manifest.version!==1||!Array.isArray(manifest.files)||manifest.files.length!==extracted.length-1)throw new Error('백업 목록 오류');
 for(const entry of manifest.files){const actual=extracted.find(item=>item.path===entry.path);if(!actual||actual.sha256!==entry.sha256||actual.size!==entry.size)throw new Error('백업 목록 무결성 오류');}
 return manifest;
}
async function backup(env,db){
 const id=new Date().toISOString().replace(/[:.]/g,'-')+'-'+randomUUID().slice(0,8),stage=mkdir('.codex_tmp/backup-work/'+id),outDir=mkdir('.codex_tmp/backups'),keyDir=mkdir('.codex_tmp/backup-keys');
 const key=randomBytes(32),keyFile=inside(path.join(keyDir,id+'.key'));fs.writeFileSync(keyFile,key,{flag:'wx',mode:0o600});privatePath(keyFile);
 try{
  const before=await snapshot(db),sql=inside(path.join(stage,'database.sql'));
  await child(mysqlTool('mysqldump'),['--protocol=TCP','--host='+db.host,'--port='+db.port,'--user='+db.user,'--default-character-set=utf8mb4','--single-transaction','--quick','--hex-blob','--no-tablespaces','--skip-triggers','--skip-comments','--skip-add-drop-table','--set-gtid-purged=OFF','--column-statistics=0','--result-file='+sql,db.name],db);
  if(JSON.stringify(before)!==JSON.stringify(await snapshot(db)))throw new Error('백업 중 DB가 변경됐습니다. 쓰기 작업을 멈춘 뒤 다시 백업하세요.');
  const entries=[{name:'database.sql',file:sql}];
  const roots=[['inquiries',env.SHOP_INQUIRY_IMAGE_DIR||'uploads/inquiries_images'],['homepage',env.SHOP_HOMEPAGE_IMAGE_DIR||'uploads/homepage_images']];
  for(const [label,dir] of roots){const root=inside(dir);for(const file of await filesUnder(root))entries.push({name:'uploads/'+label+'/'+path.relative(root,file).split(path.sep).join('/'),file});}
  const files=[];for(const entry of entries)files.push({path:entry.name,size:fs.statSync(entry.file).size,sha256:await hashFile(entry.file)});
  const manifest={version:1,createdAt:new Date().toISOString(),database:db.name,tables:before,files,piiKeyFingerprint:createHash('sha256').update(env.PII_ENCRYPTION_KEYS||'').digest('hex'),uploads:roots.map(([label])=>label),sessions:'Redis/session data intentionally excluded; users must sign in again after disaster recovery'};
  const manifestPath=inside(path.join(stage,'manifest.json'));fs.writeFileSync(manifestPath,JSON.stringify(manifest),{mode:0o600});
  const archive=inside(path.join(outDir,id+'.zkb'));await encryptBundle([{name:'manifest.json',file:manifestPath},...entries],archive,key);
  for(const entry of entries){const expected=files.find(item=>item.path===entry.name);if(expected.sha256!==await hashFile(entry.file))throw new Error('백업 중 업로드 파일이 바뀌었습니다. 백업을 사용하지 말고 쓰기를 멈춘 후 다시 실행하세요.');}
  return {action:'backup',archive:path.relative(workspace,archive),key:path.relative(workspace,keyFile),tables:before.length,files:files.length,verified:true};
 }finally{fs.rmSync(inside(stage),{recursive:true,force:true});key.fill(0);}
}
async function restore(env,db,archive,keyFile,verifyOnly){
 const stage=mkdir('.codex_tmp/restores/'+randomUUID());let key,databaseCreated=false;
 try{
 key=fs.readFileSync(inside(keyFile));if(key.length!==32)throw new Error('백업 키 길이 오류');
 const manifest=await decryptBundle(inside(archive),key,stage);
 if(manifest.piiKeyFingerprint!==createHash('sha256').update(env.PII_ENCRYPTION_KEYS||'').digest('hex'))throw new Error('현재 PII 키가 백업과 다릅니다. 올바른 원래 키를 준비하세요. 운영 DB는 변경하지 않았습니다.');
 if(verifyOnly)return {action:'verify',verified:true,tables:manifest.tables.length,files:manifest.files.length};
 const target='zik00_restore_'+Date.now()+'_'+randomUUID().slice(0,8);if(target===db.name||!/^zik00_restore_[a-z0-9_]+$/.test(target))throw new Error('검증 DB 이름 오류');
 const exists=await mysql(db,`SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='${target}'`);if(Number(exists.trim()))throw new Error('이미 존재하는 복구 DB는 덮어쓰지 않습니다.');
 await mysql(db,`CREATE DATABASE ${ident(target)} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`);
 databaseCreated=true;
 await mysql({...db,name:target},null,inside(path.join(stage,'database.sql')));
 const actual=await snapshot({...db,name:target});if(JSON.stringify(actual)!==JSON.stringify(manifest.tables))throw new Error('복구 DB의 테이블·행 수·체크섬이 다릅니다. 검증 DB를 유지합니다.');
 fs.unlinkSync(inside(path.join(stage,'database.sql')));fs.unlinkSync(inside(path.join(stage,'manifest.json')));
 return {action:'restore',verified:true,database:target,uploads:path.relative(workspace,path.join(stage,'uploads')),tables:actual.length,files:manifest.files.length,productionDatabaseUnchanged:true};
 }finally{key?.fill(0);if(verifyOnly||!databaseCreated)fs.rmSync(inside(stage),{recursive:true,force:true});}
}
export async function main(args=process.argv.slice(2)){
 const [action,...values]=args;if(!['backup','verify','restore'].includes(action))throw new Error('사용법: node scripts/backup.mjs backup | verify <archive.zkb> <key> | restore <archive.zkb> <key>');
 if(action!=='backup'&&values.length!==2)throw new Error('백업 파일과 별도 키 파일을 지정하세요.');
 mkdir('.codex_tmp');const lock=inside('.codex_tmp/backup.lock');let handle;
 try{handle=fs.openSync(lock,'wx',0o600);}catch{throw new Error('다른 백업·복구 작업이 실행 중이거나 이전 잠금이 남아 있습니다. 실행 상태를 확인하세요.');}
 fs.writeFileSync(handle,JSON.stringify({pid:process.pid,startedAt:new Date().toISOString()}));
 try{const env=settings(),db=database(env);const result=action==='backup'?await backup(env,db):await restore(env,db,values[0],values[1],action==='verify');const report=inside('.codex_tmp/backup-'+action+'-result.json');fs.writeFileSync(report,JSON.stringify(result,null,2),{mode:0o600});console.log(JSON.stringify(result,null,2));return result;}
 finally{fs.closeSync(handle);fs.unlinkSync(lock);}
}
if(process.argv[1]&&path.resolve(process.argv[1])===fileURLToPath(import.meta.url))main().catch(error=>{console.error(error.message);process.exitCode=1;});
