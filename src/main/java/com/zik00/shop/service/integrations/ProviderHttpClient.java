package com.zik00.shop.service.integrations;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Server-only credentials, bounded responses, fixed vendor hosts, no automatic redirect. */
@Component
public class ProviderHttpClient {
 private static final Set<String> HOSTS=Set.of("api.openai.com","api.search.brave.com","production-sfo.browserless.io","apis.tracker.delivery","openapi.11st.co.kr","openapi.naver.com","api.aftership.com","public-api.easyship.com");
 @org.springframework.beans.factory.annotation.Autowired(required=false) private RuntimeIntegrationSettings runtime;
 private final RestClient client;
 private LocalDate day=LocalDate.now(ZoneOffset.UTC);private int used;
 public ProviderHttpClient(){var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build());factory.setReadTimeout(Duration.ofSeconds(25));client=RestClient.builder().requestFactory(factory).build();}
 ProviderHttpClient(RestClient client){this.client=client;}
 private synchronized void budget(int limit){var current=LocalDate.now(ZoneOffset.UTC);if(!day.equals(current)){day=current;used=0;}if(limit<=0||used>=limit)throw new Unavailable("DAILY_LIMIT");used++;}
 public String call(String url,Map<String,String> headers,Object body,int dailyLimit){
  URI uri=URI.create(url);if(!"https".equals(uri.getScheme())||(!HOSTS.contains(uri.getHost())&&(runtime==null||!runtime.allowedEndpoint(uri)))||uri.getUserInfo()!=null||uri.getPort()!=-1&&uri.getPort()!=443)throw new Unavailable("INVALID_PROVIDER");budget(dailyLimit);
  try{
   var request=client.method(body==null?HttpMethod.GET:HttpMethod.POST).uri(uri).headers(h->{h.set("Accept","application/json");headers.forEach(h::set);if(body!=null)h.set("Content-Type","application/json");});
   return (body==null?request:request.body(body)).exchange((req,response)->{if(!response.getStatusCode().is2xxSuccessful())throw new Unavailable("PROVIDER_HTTP_"+response.getStatusCode().value());byte[] bytes=response.getBody().readNBytes(2_000_001);if(bytes.length>2_000_000)throw new Unavailable("RESPONSE_TOO_LARGE");return new String(bytes,java.nio.charset.StandardCharsets.UTF_8);});
  }catch(Unavailable e){throw e;}catch(Exception e){throw new Unavailable("PROVIDER_UNAVAILABLE");}
 }
 public static class Unavailable extends RuntimeException {public Unavailable(String code){super(code);}}
 public static String failureStatus(RuntimeException failure){
  if(!(failure instanceof Unavailable))return "UNAVAILABLE";
  return switch(String.valueOf(failure.getMessage())){
   case "DAILY_LIMIT" -> "DAILY_LIMIT";
   case "PROVIDER_HTTP_401","PROVIDER_HTTP_403" -> "UNAUTHORIZED";
   case "PROVIDER_HTTP_429" -> "RATE_LIMITED";
   default -> "UNAVAILABLE";
  };
 }
}
