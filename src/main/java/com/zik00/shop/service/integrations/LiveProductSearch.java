package com.zik00.shop.service.integrations;
import com.zik00.shop.service.discovery.ShopRegion;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.jsoup.Jsoup;
import tools.jackson.databind.ObjectMapper;

@Service
public class LiveProductSearch {
 public record Offer(String name,String url,String image,String mall,String country,String currency,Long price,Long shippingFee,String provider,Instant checkedAt){}
 public record Found(List<Offer> offers,String status){}
 private record Cache(Found value,Instant expires){}
 private final IntegrationProperties config;private final ProviderHttpClient http;private final ObjectMapper mapper;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ShoppingMallSearch shopping;
 private final Map<String,Cache> cache=new java.util.concurrent.ConcurrentHashMap<>();
 public LiveProductSearch(IntegrationProperties config,ProviderHttpClient http,ObjectMapper mapper){this.config=config;this.http=http;this.mapper=mapper;}
 static String enc(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
 public Found search(String query,String country){
  if(query==null||query.isBlank())return new Found(List.of(),"EMPTY_QUERY");if(query.length()>200||!Set.of("KR","JP").contains(country))throw new IllegalArgumentException("検索条件を確認してください。");
  if(country.equals("JP"))return new Found(List.of(),"REFERENCE_ONLY");
  String key=config.getRevision()+":"+country+":"+query;var saved=cache.get(key);if(saved!=null&&saved.expires.isAfter(Instant.now()))return saved.value;
  var found=new ArrayList<Offer>();String status="NOT_CONFIGURED";
  try{
   if(config.searchConfigured()){
    String sites="(site:musinsa.com OR site:11st.co.kr OR site:oliveyoung.co.kr OR site:ssg.com OR site:kream.co.kr OR site:lotteon.com OR site:ktown4u.com OR site:lotteimall.com OR site:bunjang.co.kr OR site:joongna.com)";
    String url=config.getBraveUrl()+"?q="+enc(query+" "+sites)+"&count=20&country="+country+"&search_lang="+(country.equals("KR")?"ko":"jp")+"&safesearch=strict&text_decorations=false";
    var result=mapper.readTree(http.call(url,Map.of("X-Subscription-Token",config.getBraveKey()),null,config.getDailyRequestLimit()));
    for(var item:result.path("web").path("results")){String link=item.path("url").asText();if(!supported(link,country))continue;var region=ShopRegion.of(link);found.add(new Offer(Jsoup.parse(item.path("title").asText()).text(),link,safeImage(item.path("thumbnail").path("src").asText()),region.mall(),country,region.currency(),null,null,"BRAVE",Instant.now()));}
    status="LIVE";
   }
  }catch(RuntimeException failed){status=ProviderHttpClient.failureStatus(failed);}
  if("KR".equals(country)&&shopping!=null&&shopping.configured()){
   var malls=shopping.search(query);found.addAll(0,malls.offers());
   boolean generalSuccess=status.equals("LIVE");
   if(malls.status().equals("LIVE"))status=generalSuccess||status.equals("NOT_CONFIGURED")?"LIVE":"PARTIAL";
   else if(malls.status().equals("PARTIAL")||generalSuccess)status="PARTIAL";else status=malls.status();
  }
  var unique=found.stream().collect(java.util.stream.Collectors.toMap(Offer::url,o->o,(a,b)->a,LinkedHashMap::new));
  var result=new Found(unique.values().stream().limit(30).toList(),status);if(cache.size()>500)cache.clear();cache.put(key,new Cache(result,Instant.now().plusSeconds(status.equals("LIVE")?300:30)));return result;
 }
 private static boolean supported(String url,String country){try{return ShopRegion.of(url).country().equals(country);}catch(Exception e){return false;}}
 private static String safeImage(String url){try{var uri=java.net.URI.create(url);return "https".equals(uri.getScheme())&&uri.getHost()!=null&&uri.getUserInfo()==null?url:"";}catch(Exception e){return "";}}
}
