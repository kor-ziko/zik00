import ExternalLink from 'lucide-react/dist/esm/icons/external-link.js';
import Search from 'lucide-react/dist/esm/icons/search.js';
import { useState, type FormEvent } from 'react';
import { useHomepageContent } from '../../homepage/HomepageContentContext';
import { isExternalHref, managedHref } from '../../homepage/managedLink';
import { useLocale } from '../../locale';

function RecommendedSites(){
  const {locale}=useLocale();
  const sites=useHomepageContent('RECOMMENDED_SITE');
  const [searching,setSearching]=useState<number|null>(null);
  const [query,setQuery]=useState('');
  const text=locale==='ko'?['추천 쇼핑 사이트','등록된 추천 사이트가 없습니다.','검색어 입력','검색']:locale==='ja'?['おすすめショッピングサイト','おすすめサイトはまだ登録されていません。','検索ワード','検索']:['Recommended shopping sites','No recommended sites have been added yet.','Search term','Search'];
  function submit(event:FormEvent,site:(typeof sites)[number]){event.preventDefault();const keyword=query.trim();if(!keyword)return;window.open(searchHref(site.linkUrl,site.content,keyword),'_blank','noopener,noreferrer');}
  return <section className="recommended-sites"><div className="section-heading"><div><span>ZIK:00 PICKS</span><h2>{text[0]}</h2></div></div>{sites.length?<div className="recommended-site-grid">{sites.map(site=>{const href=managedHref(site.linkUrl);return <article key={site.id}><a className="recommended-site-link" href={href} target={isExternalHref(href)?'_blank':undefined} rel={isExternalHref(href)?'noreferrer':undefined}><div>{site.imageUrl?<img src={site.imageUrl} alt=""/>:<span>{site.title.slice(0,1)}</span>}</div><strong>{site.title}</strong><p>{site.subtitle}</p><ExternalLink size={16}/></a><button className="recommended-site-search-toggle" type="button" title={`${site.title} ${text[3]}`} aria-label={`${site.title} ${text[3]}`} aria-expanded={searching===site.id} onClick={()=>{setSearching(searching===site.id?null:site.id);setQuery('')}}><Search size={17}/></button>{searching===site.id&&<form className="recommended-site-search" onSubmit={event=>submit(event,site)}><input autoFocus value={query} onChange={event=>setQuery(event.target.value)} placeholder={text[2]} aria-label={`${site.title} ${text[2]}`}/><button type="submit" disabled={!query.trim()} aria-label={text[3]}><Search size={16}/></button></form>}</article>})}</div>:<p className="recommended-site-empty">{text[1]}</p>}</section>;
}

function searchHref(linkUrl:string|null,template:string|null,query:string){
  const encoded=encodeURIComponent(query);
  if(template?.includes('{query}'))return template.replaceAll('{query}',encoded);
  const url=new URL(managedHref(linkUrl),window.location.origin);
  const host=url.hostname.replace(/^www\./,'');
  const known=host.endsWith('coupang.com')?'https://www.coupang.com/np/search?q={query}'
    :host.endsWith('gmarket.co.kr')?'https://browse.gmarket.co.kr/search?keyword={query}'
    :host.endsWith('11st.co.kr')?'https://search.11st.co.kr/Search.tmall?kwd={query}'
    :host.endsWith('ssg.com')?'https://www.ssg.com/search.ssg?target=all&query={query}'
    :host.endsWith('musinsa.com')?'https://www.musinsa.com/search/goods?keyword={query}'
    :host.endsWith('kream.co.kr')?'https://kream.co.kr/search?keyword={query}'
    :null;
  if(known)return known.replace('{query}',encoded);
  url.search='';url.pathname='/search';url.searchParams.set('q',query);return url.toString();
}
export default RecommendedSites;
