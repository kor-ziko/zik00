import messages from './messages.json';
export type UiLocale='ko'|'ja'|'en';
let active:UiLocale='ja';
export function setUiLocale(locale:UiLocale){active=locale;}
export function getUiLocale(){return active;}
export function translateText(value:string,locale:UiLocale=active):string{
 const key=value.replace(/\s+/g,' ').trim();
 const entry=(messages as Record<string,Partial<Record<UiLocale,string>>>)[key];
 if(!entry||entry[locale]===undefined)return value;
 return value.match(/^\s*/)?.[0]+entry[locale]+(value.match(/\s*$/)?.[0]??'');
}
/** Translate known interface copy only. Unknown product content and identifiers are retained. */
export function uiText<T>(value:T):T{return (typeof value==='string'?translateText(value):value) as T;}
export function uiFormat(pattern:string,...values:unknown[]):string{return translateText(pattern).replace(/\{(\d+)\}/g,(_,index)=>String(values[Number(index)]??''));}
