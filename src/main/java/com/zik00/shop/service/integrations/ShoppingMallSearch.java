package com.zik00.shop.service.integrations;

import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.jsoup.Jsoup;
import tools.jackson.databind.ObjectMapper;
import static com.zik00.shop.service.integrations.LiveProductSearch.*;

@Service
public class ShoppingMallSearch {
 private final RuntimeIntegrationSettings settings;private final IntegrationProperties config;private final ProviderHttpClient http;private final ObjectMapper mapper;
 public ShoppingMallSearch(RuntimeIntegrationSettings settings,IntegrationProperties config,ProviderHttpClient http,ObjectMapper mapper){this.settings=settings;this.config=config;this.http=http;this.mapper=mapper;}
 String value(ShoppingSearchProvider p,String key){return settings.value(p.prefix()+key,p.fallback(key));}
 public boolean configured(){return ShoppingSearchProvider.ALL.stream().anyMatch(this::ready);}
 boolean ready(ShoppingSearchProvider p){if(!Boolean.parseBoolean(value(p,"enabled"))||value(p,"url").isBlank())return false;if(p.partner()){try{if(!Boolean.parseBoolean(value(p,"verified")))return false;var mapping=PartnerSearchMapping.parse(value(p,"mapping"));return !value(p,"apiKey").isBlank()&&!mapping.apiKeyHeader().isBlank()||!value(p,"clientId").isBlank()&&!value(p,"clientSecret").isBlank()&&!mapping.clientIdHeader().isBlank()&&!mapping.clientSecretHeader().isBlank();}catch(IllegalArgumentException e){return false;}}return !value(p,"apiKey").isBlank()||!value(p,"clientId").isBlank()&&!value(p,"clientSecret").isBlank();}
 public Found search(String query){
  if(query==null||query.isBlank()||query.length()>200)throw new IllegalArgumentException("검색어를 200자 이내로 입력하세요.");
  var providers=ShoppingSearchProvider.ALL.stream().filter(this::ready).toList();if(providers.isEmpty())return new Found(List.of(),"NOT_CONFIGURED");
  var batches=new ArrayList<List<Offer>>();boolean success=false,failed=false;String status="UNAVAILABLE";
  // Bounded HTTP timeouts plus virtual threads avoid adding every provider's latency serially.
  try(var executor=java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()){
   var futures=providers.stream().map(p->executor.submit(()->searchOne(p,query))).toList();
   for(var future:futures){Found result;try{result=future.get();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("검색이 중단되었습니다.");}catch(java.util.concurrent.ExecutionException e){result=new Found(List.of(),"UNAVAILABLE");}
    if(result.status().equals("LIVE")){success=true;batches.add(result.offers());}else{failed=true;status=result.status();}
   }
  }
  var unique=new LinkedHashMap<String,Offer>();for(int i=0;i<12&&unique.size()<30;i++)for(var batch:batches){if(i<batch.size())unique.putIfAbsent(batch.get(i).url(),batch.get(i));if(unique.size()>=30)break;}
  return new Found(List.copyOf(unique.values()),success?(failed?"PARTIAL":"LIVE"):status);
 }
 private Found searchOne(ShoppingSearchProvider p,String query){try{
    String url=value(p,"url");List<Offer> result;
    if(p.id().equals("elevenst")){
     if(!p.id().equals("elevenst")||!url.equals(p.fallback("url")))throw new ProviderHttpClient.Unavailable("INVALID_PROVIDER");
     String xml=http.call(url+"?apiCode=ProductSearch&key="+enc(value(p,"apiKey"))+"&keyword="+enc(query)+"&pageSize=12",Map.of("Accept","application/xml"),null,config.getDailyRequestLimit());
     result=parseElevenst(xml,p);
    }else if(p.id().equals("navershopping")) {
     Map<String,String> headers=Map.of("X-Naver-Client-Id",value(p,"clientId"),"X-Naver-Client-Secret",value(p,"clientSecret"));
     result=parseJson(http.call(url+"?query="+enc(query)+"&display=12&sort=sim&exclude=cbshop",headers,null,config.getDailyRequestLimit()),p);
    }else {
     var mapping=PartnerSearchMapping.parse(value(p,"mapping"));var headers=new HashMap<String,String>();
     if(!mapping.apiKeyHeader().isBlank()&&!value(p,"apiKey").isBlank())headers.put(mapping.apiKeyHeader(),value(p,"apiKey"));
     if(!mapping.clientIdHeader().isBlank()&&!value(p,"clientId").isBlank())headers.put(mapping.clientIdHeader(),value(p,"clientId"));
     if(!mapping.clientSecretHeader().isBlank()&&!value(p,"clientSecret").isBlank())headers.put(mapping.clientSecretHeader(),value(p,"clientSecret"));
     String queryString="?"+mapping.queryParameter()+"="+enc(query)+(mapping.limitParameter().isBlank()?"":"&"+mapping.limitParameter()+"=12");
     result=parsePartner(http.call(url+queryString,headers,null,config.getDailyRequestLimit()),p,mapping);
    }
    return new Found(result,"LIVE");
  }catch(RuntimeException e){return new Found(List.of(),ProviderHttpClient.failureStatus(e));}
 }
 List<Offer> parseJson(String json,ShoppingSearchProvider p){var root=mapper.readTree(json);if(!root.path("items").isArray())throw new IllegalArgumentException("INVALID_SEARCH_SCHEMA");var out=new ArrayList<Offer>();for(var item:root.path("items")){if(out.size()>=12)break;String url=productUrl(item.path("link").asText()),name=Jsoup.parse(item.path("title").asText()).text();long price=item.path("lprice").asLong(0);if(!p.accepts(url)||name.isBlank()||price<=0||!"KRW".equals(item.path("currency").asText("KRW")))continue;String image=safeImage(item.path("image").asText());Long shipping=item.path("shippingFee").isIntegralNumber()&&item.path("shippingFee").asLong()>=0?item.path("shippingFee").asLong():null;out.add(new Offer(name.substring(0,Math.min(500,name.length())),url,image,p.name(),"KR","KRW",price,shipping,"MALL_"+p.id(),Instant.now()));}return out;}
 List<Offer> parsePartner(String json,ShoppingSearchProvider p,PartnerSearchMapping mapping){var items=mapper.readTree(json).at(mapping.itemsPath());if(!items.isArray())throw new IllegalArgumentException("INVALID_SEARCH_SCHEMA");var result=new ArrayList<Offer>();for(var item:items){if(result.size()>=12)break;String url=productUrl(mapping.read(item,mapping.urlPath()).asText()),name=Jsoup.parse(mapping.read(item,mapping.namePath()).asText()).text();long price=price(mapping.read(item,mapping.pricePath()).asText());String currency=mapping.read(item,mapping.currencyPath()).asText("KRW");if(!p.accepts(url)||name.isBlank()||price<=0||!currency.equals("KRW"))continue;long shipping=price(mapping.read(item,mapping.shippingPath()).asText());result.add(new Offer(name.substring(0,Math.min(500,name.length())),url,safeImage(mapping.read(item,mapping.imagePath()).asText()),p.name(),"KR","KRW",price,shipping<0?null:shipping,"MALL_"+p.id(),Instant.now()));}return result;}
 private long price(String raw){try{String digits=raw.replace(",","");return digits.matches("[0-9]{1,12}")?Long.parseLong(digits):-1;}catch(Exception e){return -1;}}
 List<Offer> parseElevenst(String xml,ShoppingSearchProvider p){
  if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new IllegalArgumentException("INVALID_XML");
  var document=Jsoup.parse(xml,"",org.jsoup.parser.Parser.xmlParser());
  if(!document.select("ResultCode").isEmpty()&&!Set.of("0","200").contains(document.select("ResultCode").text()))throw new ProviderHttpClient.Unavailable("PROVIDER_UNAVAILABLE");
  if(document.selectFirst("ProductSearchResponse")==null)throw new IllegalArgumentException("INVALID_SEARCH_SCHEMA");
  var out=new ArrayList<Offer>();for(var item:document.select("Products > Product")){if(out.size()>=12)break;String url=productUrl(item.select("DetailPageUrl").text()),name=item.select("ProductName").text();long price;try{price=Long.parseLong(item.select("SalePrice").text().replace(",",""));}catch(Exception e){continue;}if(!p.accepts(url)||name.isBlank()||price<=0)continue;out.add(new Offer(name,url,safeImage(item.select("ProductImage").text()),p.name(),"KR","KRW",price,null,"MALL_"+p.id(),Instant.now()));}return out;
 }
 private String productUrl(String value){return value.startsWith("http://")?"https://"+value.substring(7):value;}
 private String safeImage(String value){value=productUrl(value);try{var uri=java.net.URI.create(value);return "https".equals(uri.getScheme())&&uri.getHost()!=null&&uri.getUserInfo()==null?value:"";}catch(Exception e){return "";}}
}
