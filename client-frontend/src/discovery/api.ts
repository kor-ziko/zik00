import {uiText} from "../i18n/text";
import { fetchAuthenticated, getCsrfToken, hasBrowserSession } from '../api/auth';
import type { Product } from '../data';
import {discoveryResponse} from './searchFeedback';
export type Quote = {productJpy:number;localShippingJpy:number;agencyFeeJpy:number;internationalShippingJpy:number;estimatedTaxJpy:number|null;otherFeesJpy:number;totalJpy:number;includesAllCosts:boolean;exchangeRate:number;calculatedAt:string;note:string};
export type Item = {product:Product;country:string;mall:string;manual:boolean;checkedAt:string;matchStatus:string;quote:Quote|null};
export type Resolution = {success:boolean;item:Item|null;sourceUrl:string;country:string;mall:string;fallbackToken:string|null;failureCode?:string|null;message:string};
export type ExternalOffer={name:string;url:string;image:string;mall:string;country:string;currency:string;price:number|null;shippingFee:number|null;provider:string;checkedAt:string};
export type Capabilities={ai:boolean;liveSearch:boolean;rakuten:boolean;rendering:boolean;tracking:boolean;lineSupportUrl:string;automaticPurchase:false};
export type Results = {searchStatus?:string;japaneseSearchStatus?:string;externalOffers?:ExternalOffer[];japaneseOffers?:ExternalOffer[];analysisMode?:string;analysis?:{brand:string;model:string;color:string;ocrText:string;confidence:number}|null;query:string;koreanQuery:string;items:Item[];note:string;reference:Item|null};
export type History = {id:number;kind:string;query:string;productId:string|null;createdAt:string};
export async function request<T>(path:string,method='GET',body?:unknown):Promise<T>{
 const csrf=method==='GET'?null:await getCsrfToken();
 const form=body instanceof FormData;
 const transport=hasBrowserSession()?fetchAuthenticated:fetch;
 try{
 const response=await transport('/api/discovery'+path,{method,credentials:'include',signal:AbortSignal.timeout(120000),headers:{...(csrf?{[csrf.headerName]:csrf.token}:{}),...(body&&!form?{'Content-Type':'application/json'}:{})},body:body===undefined?undefined:form?body:JSON.stringify(body)});
 return await discoveryResponse<T>(response);
 }catch(error){if(error instanceof DOMException&&['TimeoutError','AbortError'].includes(error.name))throw new Error(uiText("検索がタイムアウトしました。 / 검색 시간이 초과됐습니다. 잠시 후 다시 시도해주세요."));throw error;}
}
