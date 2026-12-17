type Request={url?:string};
type Response={statusCode:number;setHeader(name:string,value:string):unknown;end(body:string):unknown};

export function sensitivePath(url:string):boolean{
 let path=url.split('?')[0];
 for(let i=0;i<3;i++){
  try{const decoded=decodeURIComponent(path);if(decoded===path)break;path=decoded;}catch{return true;}
 }
 return /(?:^|[\\/])(?:\.env(?:[.\\/]|$)|\.git(?:[\\/]|$)|\.aws(?:[\\/]|$))/i.test(path);
}
function denySecrets(req:Request,res:Response,next:()=>void){
 if(!sensitivePath(req.url||'/')){next();return;}
 res.statusCode=404;res.setHeader('Cache-Control','no-store');res.setHeader('Content-Type','text/plain; charset=utf-8');res.end('Not found');
}
type Server={middlewares:{use(handler:typeof denySecrets):unknown}};
export function frontendSecurity(){return {name:'deny-sensitive-files',configureServer(server:unknown){(server as Server).middlewares.use(denySecrets);},configurePreviewServer(server:unknown){(server as Server).middlewares.use(denySecrets);}};}
