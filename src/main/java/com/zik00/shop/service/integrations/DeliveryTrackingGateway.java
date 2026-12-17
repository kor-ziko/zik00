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
 private final Map<String,Cached> cache=new java.util.concurrent.ConcurrentHashMap<>();
 public DeliveryTrackingGateway(IntegrationProperties settings,ProviderHttpClient http,ObjectMapper mapper){this.settings=settings;this.http=http;this.mapper=mapper;}
 static String carrierId(String carrier){
  if(carrier==null)return null;String c=carrier.strip().toLowerCase(Locale.ROOT);
  if(Set.of("kr.cjlogistics","kr.epost","kr.cupost","kr.cvsnet","kr.daesin","jp.japanpost","jp.sagawa","jp.yamato","de.dhl").contains(c))return c;
  return switch(c){case "cj","cj대한통운","cj logistics"->"kr.cjlogistics";case "korea_post","우체국택배"->"kr.epost";case "cu"->"kr.cupost";case "gs"->"kr.cvsnet";case "dae_shin"->"kr.daesin";case "japan_post","japan post","일본우편","일본 우편","ems","日本郵便"->"jp.japanpost";case "yamato","야마토운수"->"jp.yamato";case "sagawa","사가와"->"jp.sagawa";case "dhl"->"de.dhl";default->null;};
 }
 public Live track(String carrier,String number){
  if(number==null||number.isBlank())return fallback("NO_WAYBILL","송장 미등록 / 伝票番号未登録");
  String id=carrierId(carrier);if(id==null)return fallback("UNSUPPORTED_CARRIER","택배사 실시간 조회 미지원 / 配送会社の自動照会に未対応");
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
 private Live fallback(String status,String message){return new Live("REGISTERED",status,List.of(),Instant.now(),message);}
}
