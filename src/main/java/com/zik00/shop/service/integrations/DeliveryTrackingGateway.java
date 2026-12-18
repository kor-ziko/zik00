package com.zik00.shop.service.integrations;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import tools.jackson.databind.*;

@Service
public class DeliveryTrackingGateway {
 public record Event(String time,String status,String statusName,String location,String description){}
 public record Live(String source,String status,List<Event> events,Instant checkedAt,String message){}
 private record Cached(Live value,Instant expires){}
 private final IntegrationProperties settings;private final ProviderHttpClient http;private final ObjectMapper mapper;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private CountryServicePolicy countries;
 @org.springframework.beans.factory.annotation.Autowired(required=false) private ConnectedServiceSettings connected;
 private final Map<String,Cached> cache=new java.util.concurrent.ConcurrentHashMap<>();
 public DeliveryTrackingGateway(IntegrationProperties settings,ProviderHttpClient http,ObjectMapper mapper){this.settings=settings;this.http=http;this.mapper=mapper;}
 static String carrierId(String carrier){
  if(carrier==null)return null;String c=carrier.strip().toLowerCase(Locale.ROOT);
  if(Set.of("kr.cjlogistics","kr.epost","kr.cupost","kr.cvsnet","kr.daesin","jp.japanpost","jp.sagawa","jp.yamato","de.dhl").contains(c))return c;
  return switch(c){case "cj","cj대한통운","cj logistics"->"kr.cjlogistics";case "korea_post","우체국택배"->"kr.epost";case "cu"->"kr.cupost";case "gs"->"kr.cvsnet";case "dae_shin"->"kr.daesin";case "japan_post","japan post","일본우편","일본 우편","ems","日本郵便"->"jp.japanpost";case "yamato","야마토운수"->"jp.yamato";case "sagawa","사가와"->"jp.sagawa";case "dhl"->"de.dhl";default->null;};
 }
 public Live track(String carrier,String number){
  String id=carrierId(carrier);String country=id!=null&&id.startsWith("kr.")?"KR":"JP";
  return track(carrier,number,country);
 }
 public Live track(String carrier,String number,String shipmentCountry){
  if(number==null||number.isBlank())return fallback("NO_WAYBILL","송장 미등록 / 伝票番号未登録");
  if(countries!=null){var policy=countries.get(shipmentCountry);if(policy.trackingProvider().equals("NONE"))return fallback("NOT_CONFIGURED","배송 조회 서비스 설정 필요 / 配送照会サービス未設定");if(policy.trackingProvider().equals("AFTERSHIP"))return aftership(carrier,number,policy);}
  String id=carrierId(carrier);if(countries!=null&&carrier!=null){String mapped=countries.get(shipmentCountry).carrierMappings().get(carrier);if(mapped!=null)id=mapped;}if(id==null)return fallback("UNSUPPORTED_CARRIER","택배사 실시간 조회 미지원 / 配送会社の自動照会に未対応");
  if(!settings.trackingConfigured())return fallback("NOT_CONFIGURED","배송 조회 서비스 설정 필요 / 配送照会サービス未設定");
  String normalized=number.replaceAll("[\\s-]","");if(normalized.length()>100)return fallback("INVALID_WAYBILL","송장번호 확인 필요 / 伝票番号を確認してください");String key=settings.getRevision()+":"+id+":"+normalized;var saved=cache.get(key);if(saved!=null&&saved.expires.isAfter(Instant.now()))return saved.value;
  try{
   String fields="time status { code name } location { name } description";
   var body=Map.of("query","query Track($carrier:ID!,$number:String!){track(carrierId:$carrier,trackingNumber:$number){lastEvent{"+fields+"} events(last:20){edges{node{"+fields+"}}}}}","variables",Map.of("carrier",id,"number",normalized));
   var root=mapper.readTree(http.call(settings.getTrackerUrl(),Map.of("Authorization","TRACKQL-API-KEY "+settings.getTrackerClientId()+":"+settings.getTrackerClientSecret()),body,settings.getDailyRequestLimit()));
   if(root.has("errors")&&!root.path("errors").isEmpty()||root.path("data").path("track").isNull()||root.path("data").path("track").isMissingNode())throw new IllegalArgumentException();var tracking=root.path("data").path("track");
   var events=new ArrayList<Event>();for(var edge:tracking.path("events").path("edges")){var e=edge.path("node");events.add(new Event(e.path("time").asText(""),e.path("status").path("code").asText(""),e.path("status").path("name").asText(""),e.path("location").path("name").asText(""),e.path("description").asText("")));}
   String status=tracking.path("lastEvent").path("status").path("code").asText("UNKNOWN");var live=new Live("DELIVERY_TRACKER",status,List.copyOf(events),Instant.now(),"배송사 조회 결과 / 配送会社の照会結果");if(cache.size()>1000)cache.clear();cache.put(key,new Cached(live,Instant.now().plusSeconds(300)));return live;
  }catch(RuntimeException unavailable){return fallback("UNAVAILABLE","배송사 조회 실패. 등록된 정보는 유지됩니다. / 配送照会に失敗しました。登録情報は変更されません。");}
 }
 private Live aftership(String carrier,String number,CountryServicePolicy.Profile policy){
  if(connected==null||connected.get("aftershipKey").isBlank())return fallback("NOT_CONFIGURED","배송 조회 서비스 설정 필요 / 配送照会サービス未設定");
  String normalized=number.replaceAll("[\\s-]","");if(!normalized.matches("[A-Za-z0-9]{1,100}"))return fallback("INVALID_WAYBILL","송장번호 확인 필요 / 伝票番号を確認してください");
  String slug=carrier==null?null:policy.carrierMappings().get(carrier);if(slug==null||!slug.matches("[a-z0-9_.-]{1,80}"))return fallback("UNSUPPORTED_CARRIER","배송사 매핑 필요 / 配送会社コード未設定");
  String key=settings.getRevision()+":AFTERSHIP:"+policy.country()+":"+policy.version()+":"+slug+":"+normalized;var cached=cache.get(key);if(cached!=null&&cached.expires.isAfter(Instant.now()))return cached.value;
  try{String url=connected.get("aftershipUrl")+"?tracking_numbers="+java.net.URLEncoder.encode(normalized,java.nio.charset.StandardCharsets.UTF_8)+"&slug="+slug;var result=mapper.readTree(http.call(url,Map.of("as-api-key",connected.get("aftershipKey")),null,settings.getDailyRequestLimit()));
   for(var item:result.path("data").path("trackings")){if(!slug.equals(item.path("slug").asText())||!normalized.equalsIgnoreCase(item.path("tracking_number").asText().replaceAll("[\\s-]","")))continue;var events=new ArrayList<Event>();for(var event:item.path("checkpoints")){if(events.size()==20)events.removeFirst();events.add(new Event(event.path("checkpoint_time").asText(""),status(event.path("tag").asText()),"",event.path("location").asText(""),event.path("message").asText("")));}var live=new Live("AFTERSHIP",status(item.path("tag").asText()),List.copyOf(events),Instant.now(),"배송사 조회 결과 / 配送会社の照会結果");if(cache.size()>1000)cache.clear();cache.put(key,new Cached(live,Instant.now().plusSeconds(300)));return live;}
   return fallback("TRACKING_NOT_REGISTERED","조회 서비스에 송장을 먼저 등록해야 합니다. / 追跡サービスへの伝票登録が必要です。");
  }catch(RuntimeException unavailable){return fallback(ProviderHttpClient.failureStatus(unavailable),"배송사 조회 실패. 등록된 정보는 유지됩니다. / 配送照会に失敗しました。登録情報は変更されません。");}
 }
 private static String status(String raw){return switch(raw){case "Delivered"->"DELIVERED";case "InTransit"->"IN_TRANSIT";case "OutForDelivery"->"OUT_FOR_DELIVERY";case "AvailableForPickup"->"AVAILABLE_FOR_PICKUP";case "Exception","AttemptFail"->"EXCEPTION";case "InfoReceived"->"INFORMATION_RECEIVED";default->"UNKNOWN";};}
 private Live fallback(String status,String message){return new Live("REGISTERED",status,List.of(),Instant.now(),message);}
}
