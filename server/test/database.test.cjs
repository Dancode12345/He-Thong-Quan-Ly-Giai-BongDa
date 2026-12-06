const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const sqlite3 = require('sqlite3').verbose();
const { spawnSync } = require('node:child_process');
const dbModule = path.resolve(__dirname, '../database.js');
const seedModule = path.resolve(__dirname, '../seed.js');
const run = (db, sql, params=[])=>new Promise((resolve,reject)=>db.run(sql,params,function(e){e?reject(e):resolve(this.lastID)}));
const all = (db, sql)=>new Promise((resolve,reject)=>db.all(sql,[],(e,rows)=>e?reject(e):resolve(rows)));
const close = db=>new Promise((resolve,reject)=>db.close(e=>e?reject(e):resolve()));
function execute(file,dbPath,args=[]){const p=spawnSync(process.execPath,[...args,file],{env:{...process.env,DB_PATH:dbPath},encoding:'utf8'});assert.equal(p.status,0,p.stderr||p.stdout);return p;}
function initialize(dbPath){const script=`const d=require(${JSON.stringify(dbModule)});d.ready.then(()=>d.close()).catch(e=>{console.error(e);process.exitCode=1;d.close().catch(()=>{})});`;const p=spawnSync(process.execPath,['-e',script],{env:{...process.env,DB_PATH:dbPath},encoding:'utf8'});assert.equal(p.status,0,p.stderr||p.stdout);}
test('migrate old schema without deleting IDs or related records; repeated seed is safe',async()=>{const dir=fs.mkdtempSync(path.join(os.tmpdir(),'goalazo-'));const dbPath=path.join(dir,'old.db');let db=new sqlite3.Database(dbPath);try{await run(db,'CREATE TABLE teams(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,group_name TEXT,logo TEXT)');await run(db,'CREATE TABLE players(id INTEGER PRIMARY KEY,team_id INTEGER,name TEXT,position TEXT,number INTEGER,FOREIGN KEY(team_id) REFERENCES teams(id))');await run(db,'INSERT INTO teams(id,name,group_name,logo) VALUES(42,?,?,?)',['FC Phố Biển Nha Trang','A','pbnt.png']);await run(db,'INSERT INTO players VALUES(99,42,?,?,?)',['Player','FW',7]);await close(db);db=null;initialize(dbPath);initialize(dbPath);execute(seedModule,dbPath);execute(seedModule,dbPath);db=new sqlite3.Database(dbPath);const rows=await all(db,'SELECT * FROM teams ORDER BY id');assert.equal(rows.length,10);assert.equal(rows.find(t=>t.id===42).public_id,'pbnt');assert.equal(rows.find(t=>t.id===42).short_name,'PBNT');assert.equal((await all(db,'SELECT team_id FROM players'))[0].team_id,42);assert.equal((await all(db,'PRAGMA foreign_key_check')).length,0);}finally{if(db)await close(db);fs.rmSync(dir,{recursive:true,force:true});}});
test('fresh database seeds 10 unique teams and repeated startup preserves them',async()=>{const dir=fs.mkdtempSync(path.join(os.tmpdir(),'goalazo-'));const dbPath=path.join(dir,'new.db');let db;try{initialize(dbPath);initialize(dbPath);db=new sqlite3.Database(dbPath);const rows=await all(db,'SELECT public_id FROM teams');assert.equal(rows.length,10);assert.equal(new Set(rows.map(x=>x.public_id)).size,10);}finally{if(db)await close(db);fs.rmSync(dir,{recursive:true,force:true});}});
