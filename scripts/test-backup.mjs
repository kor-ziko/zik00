import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import {randomBytes,randomUUID,createHash} from 'node:crypto';
import {inside,safeEntry,envProperties,encryptBundle,decryptBundle} from './backup.mjs';
const root=inside('.codex_tmp/backup-tests/'+randomUUID());fs.mkdirSync(root,{recursive:true});
try{
 assert.throws(()=>inside('../zik00_jp/nope'));assert.throws(()=>inside('C:/Windows/Temp/nope'));
 for(const name of ['../escape','uploads/../escape','uploads\\escape','C:/escape','/escape','uploads/a/../../escape'])assert.equal(safeEntry(name),false);
 const settings=envProperties('A=a\\=b\nB=test\\\\password\nC=line\\\n next');assert.equal(settings.A,'a=b');assert.equal(settings.B,'test\\password');assert.equal(settings.C,'linenext');
 const dump=path.join(root,'dump.sql'),image=path.join(root,'image.bin');fs.writeFileSync(dump,'CREATE TABLE fixture(id INT);\nINSERT INTO fixture VALUES(7);');fs.writeFileSync(image,randomBytes(200001));
 const entries=[{name:'database.sql',file:dump},{name:'uploads/homepage/한글 이미지.bin',file:image}];
 const files=entries.map(e=>({path:e.name,size:fs.statSync(e.file).size,sha256:createHash('sha256').update(fs.readFileSync(e.file)).digest('hex')}));
 const manifest=path.join(root,'manifest.json');fs.writeFileSync(manifest,JSON.stringify({version:1,files,tables:[]}));
 const key=randomBytes(32),archive=path.join(root,'test.zkb');await encryptBundle([{name:'manifest.json',file:manifest},...entries],archive,key);
 const restored=path.join(root,'restored');fs.mkdirSync(restored);await decryptBundle(archive,key,restored);
 assert.deepEqual(fs.readFileSync(path.join(restored,'database.sql')),fs.readFileSync(dump));assert.deepEqual(fs.readFileSync(path.join(restored,'uploads/homepage/한글 이미지.bin')),fs.readFileSync(image));
 const wrong=path.join(root,'wrong');fs.mkdirSync(wrong);await assert.rejects(decryptBundle(archive,randomBytes(32),wrong),/인증 실패/);assert.equal(fs.existsSync(path.join(wrong,'database.sql')),false);
 const damaged=path.join(root,'damaged.zkb'),bytes=fs.readFileSync(archive);bytes[35]^=1;fs.writeFileSync(damaged,bytes);const damagedOut=path.join(root,'damaged');fs.mkdirSync(damagedOut);await assert.rejects(decryptBundle(damaged,key,damagedOut),/인증 실패/);
 const escaped=path.join(root,'escape.zkb');await encryptBundle([{name:'../escaped.sql',file:dump}],escaped,key);const escapeOut=path.join(root,'escape');fs.mkdirSync(escapeOut);await assert.rejects(decryptBundle(escaped,key,escapeOut),/경로/);assert.equal(fs.existsSync(path.join(root,'escaped.sql')),false);
 console.log('Backup checks passed: encrypted binary/Unicode round-trip, wrong key, tampering, path traversal, workspace boundary, environment parsing.');
}finally{fs.rmSync(inside(root),{recursive:true,force:true});}
