package com.zik00.shop.service.integrations;

import com.zik00.shop.service.security.PiiEncryptionService;
import com.zik00.shop.service.security.SafeWebReader;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class RuntimeIntegrationSettings {
 public record Definition(String key,String label,String group,boolean secret,String kind){}
 public static final List<Definition> DEFINITIONS=definitions();
 private static List<Definition> definitions(){var fields=new ArrayList<Definition>(List.of(
  new Definition("openaiKey","API 키","OpenAI",true,"SECRET"),new Definition("openaiModel","모델","OpenAI",false,"MODEL"),new Definition("openaiUrl","Responses API URL","OpenAI",false,"ENDPOINT"),
  new Definition("braveKey","API 키","Brave",true,"SECRET"),new Definition("braveUrl","검색 API URL","Brave",false,"ENDPOINT"),
  new Definition("browserlessToken","API 토큰","Browserless",true,"SECRET"),new Definition("browserlessUrl","Content API URL","Browserless",false,"ENDPOINT"),
  new Definition("trackerClientId","Client ID","Delivery Tracker",true,"SECRET"),new Definition("trackerClientSecret","Client Secret","Delivery Tracker",true,"SECRET"),new Definition("trackerUrl","GraphQL API URL","Delivery Tracker",false,"ENDPOINT"),
  new Definition("lineSupportUrl","LINE 상담 URL","LINE",false,"LINE"),new Definition("dailyRequestLimit","하루 외부 요청 상한 (0=중지)","사용량",false,"LIMIT"),
  new Definition("aftershipKey","API Key","AfterShip 배송 조회",true,"SECRET"),new Definition("aftershipUrl","Tracking API 목록 URL","AfterShip 배송 조회",false,"ENDPOINT"),
  new Definition("easyshipKey","API Token","Easyship 세금·관세",true,"SECRET"),new Definition("easyshipUrl","Tax and Duty API URL","Easyship 세금·관세",false,"ENDPOINT")));
  for(var login:SocialLoginCatalog.ALL){String provider=login.id(),name=login.name();fields.add(new Definition(provider+"Enabled","로그인 사용",name,false,"BOOLEAN"));fields.add(new Definition(provider+"ClientId","Client ID / 채널 ID",name,true,"SECRET"));fields.add(new Definition(provider+"ClientSecret","Client Secret",name,true,"SECRET"));fields.add(new Definition(provider+"RedirectUri","로그인 Callback URL",name,false,"CALLBACK"));fields.add(new Definition(provider+"Countries","추천 국가 (ISO 코드, * = 전체)",name,false,"COUNTRIES"));}
  fields.addAll(List.of(new Definition("eximbayEnabled","결제 서비스 사용","Eximbay 결제",false,"BOOLEAN"),new Definition("eximbayMode","테스트 / 운영 모드","Eximbay 결제",false,"PAYMENT_MODE"),new Definition("eximbayMid","MID (상점 ID)","Eximbay 결제",true,"SECRET"),new Definition("eximbayApiKey","API Key","Eximbay 결제",true,"SECRET"),new Definition("eximbayCallbackUrl","결제 결과 Callback 기준 URL","Eximbay 결제",false,"ORIGIN"),new Definition("eximbayClientUrl","결제 후 고객 화면 기준 URL","Eximbay 결제",false,"CLIENT_ORIGIN"),new Definition("eximbayTestUrl","테스트 API 기준 URL","Eximbay 결제",false,"PG_ORIGIN"),new Definition("eximbayLiveUrl","운영 API 기준 URL","Eximbay 결제",false,"PG_ORIGIN"),new Definition("ecbUrl","표시 환율 XML URL","환율·세관 자료",false,"READ_URL"),new Definition("customsExchangeUrl","일본 세관 환율 목록 URL","환율·세관 자료",false,"READ_URL"),new Definition("customsTariffUrl","일본 간이세율 자료 URL","환율·세관 자료",false,"READ_URL"),new Definition("customsTaxUrl","일본 소비세 자료 URL","환율·세관 자료",false,"READ_URL"),new Definition("kakaoSupportUrl","카카오 채널 상담 URL","카카오 상담",false,"KAKAO")));for(var mall:ShoppingSearchProvider.ALL){for(String suffix:mall.fields()){String label=switch(suffix){case "enabled"->"상품 검색 사용";case "verified"->"제휴 검색 권한·응답 규격 확인";case "mapping"->"제휴 검색 규격 JSON";case "url"->"상품 검색 API URL";case "apiKey"->"검색 API Key";case "clientId"->"Client ID";default->"Client Secret";};String kind=switch(suffix){case "enabled","verified"->"BOOLEAN";case "mapping"->"SEARCH_MAPPING";case "url"->"ENDPOINT";default->"SECRET";};fields.add(new Definition(mall.prefix()+suffix,label,mall.group(),kind.equals("SECRET"),kind));}}return List.copyOf(fields);
 }
 private record Stored(String cipher,boolean environment,long version){}
 private final JdbcTemplate jdbc;private final PiiEncryptionService encryption;
 private volatile Map<String,Stored> snapshot=Map.of();private volatile long expires;
 public RuntimeIntegrationSettings(JdbcTemplate jdbc,PiiEncryptionService encryption){this.jdbc=jdbc;this.encryption=encryption;}
 private synchronized Map<String,Stored> snapshot(){if(System.currentTimeMillis()<expires)return snapshot;var map=new TreeMap<String,Stored>();jdbc.query("select setting_key,ciphertext,use_environment,version from integration_runtime_settings",rs->{map.put(rs.getString(1),new Stored(rs.getString(2),rs.getBoolean(3),rs.getLong(4)));});snapshot=Map.copyOf(map);expires=System.currentTimeMillis()+5000;return snapshot;}
 public String value(String key,String fallback){var stored=snapshot().get(key);return stored==null||stored.environment()?fallback:encryption.decrypt(stored.cipher());}
 public long version(String key){var stored=snapshot().get(key);return stored==null?0:stored.version();}
 public boolean overridden(String key){var stored=snapshot().get(key);return stored!=null&&!stored.environment();}
 public String revision(){return new TreeMap<>(snapshot()).entrySet().stream().map(e->e.getKey()+":"+e.getValue().version()).reduce("",(a,b)->a+"|"+b);}
 public static Definition definition(String key){return DEFINITIONS.stream().filter(d->d.key().equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("지원하지 않는 연동 설정입니다."));}
 @Transactional public void save(String key,String action,String value,long version,boolean confirmed,String actor){
  var definition=definition(key);if(!Set.of("SET","DISABLE","RESET").contains(action))throw new IllegalArgumentException("설정 작업을 확인해 주세요.");String cleaned=value==null?"":value.strip();if("SET".equals(action))validate(definition,cleaned,confirmed);
  var versions=jdbc.query("select version from integration_runtime_settings where setting_key=? for update",(rs,n)->rs.getLong(1),key);long actual=versions.isEmpty()?0:versions.getFirst();if(actual!=version)throw new ResponseStatusException(HttpStatus.CONFLICT,"다른 관리자가 변경했습니다. 다시 조회해 주세요.");
  String ciphertext=encryption.encrypt("SET".equals(action)?cleaned:"");boolean environment="RESET".equals(action);
  if(versions.isEmpty())jdbc.update("insert into integration_runtime_settings(setting_key,ciphertext,use_environment,version,updated_by,updated_at) values(?,?,?,?,?,?)",key,ciphertext,environment,1,actor,java.sql.Timestamp.from(Instant.now()));
  else jdbc.update("update integration_runtime_settings set ciphertext=?,use_environment=?,version=version+1,updated_by=?,updated_at=? where setting_key=?",ciphertext,environment,actor,java.sql.Timestamp.from(Instant.now()),key);
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){invalidate();}});
 }
 public synchronized void invalidate(){expires=0;}
 static void validate(Definition d,String value,boolean confirmed){
  if(value.isBlank()||value.length()>4000||value.chars().anyMatch(c->Character.isISOControl(c)&&!(d.kind().equals("SEARCH_MAPPING")&&(c=='\n'||c=='\r'||c=='\t'))))throw new IllegalArgumentException("설정 값을 제어문자 없이 4,000자 이내로 입력해 주세요.");
  if(d.kind().equals("SEARCH_MAPPING"))PartnerSearchMapping.parse(value);
  if(d.kind().equals("COUNTRIES"))SocialLoginCatalog.parseCountries(value);
  if(d.kind().equals("BOOLEAN")&&!Set.of("true","false").contains(value))throw new IllegalArgumentException("사용 여부는 true/false로 선택해 주세요.");
  if(d.kind().equals("PAYMENT_MODE")&&!Set.of("test","live").contains(value))throw new IllegalArgumentException("결제 모드는 test/live로 선택해 주세요.");
  if(d.kind().equals("KAKAO")&&!value.matches("https://pf\\.kakao\\.com/_[A-Za-z0-9]+(?:/chat)?/?"))throw new IllegalArgumentException("공식 카카오 채널 상담 주소를 입력해 주세요.");
  if(Set.of("ORIGIN","CLIENT_ORIGIN","PG_ORIGIN","CALLBACK").contains(d.kind()))validateConnectedUrl(d,value,confirmed);
  if(d.kind().equals("READ_URL"))validatePublicUrl(value,confirmed);
  if(d.kind().equals("MODEL")&&!value.matches("[A-Za-z0-9._:-]{1,120}"))throw new IllegalArgumentException("모델 이름 형식을 확인해 주세요.");
  if(d.kind().equals("LIMIT"))try{int limit=Integer.parseInt(value);if(limit<0||limit>100000)throw new IllegalArgumentException();}catch(Exception e){throw new IllegalArgumentException("요청 상한은 0~100,000 정수입니다.");}
  if(d.kind().equals("LINE")&&!value.matches("https://(?:lin\\.ee/[A-Za-z0-9]+|line\\.me/R/(?:ti/p|oaMessage)/[A-Za-z0-9@_%+.-]+/?)"))throw new IllegalArgumentException("공식 LINE 상담 주소를 입력해 주세요.");
  if(d.kind().equals("ENDPOINT")){if(!confirmed)throw new IllegalArgumentException("인증키를 전송할 API 주소를 확인해 주세요.");try{URI uri=URI.create(value);if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null||uri.getPort()!=-1&&uri.getPort()!=443)throw new IllegalArgumentException();SafeWebReader.validate(value);}catch(Exception e){throw new IllegalArgumentException("API 주소는 인증정보·쿼리 없이 공개 HTTPS 주소로 입력해 주세요. 내부 IP는 허용하지 않습니다.");}}
 }
 private static void validatePublicUrl(String value,boolean confirmed){if(!confirmed)throw new IllegalArgumentException("연결할 공개 HTTPS 주소를 확인해 주세요.");try{URI uri=URI.create(value);if(!"https".equals(uri.getScheme())||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null)throw new IllegalArgumentException();SafeWebReader.validate(value);}catch(Exception e){throw new IllegalArgumentException("인증정보·쿼리 없이 공개 HTTPS 주소를 입력해 주세요.");}}
 private static void validateConnectedUrl(Definition d,String value,boolean confirmed){
  if(!confirmed)throw new IllegalArgumentException("서비스의 등록 주소와 일치하는지 확인해 주세요.");
  try{URI uri=URI.create(value);if(uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null)throw new IllegalArgumentException();boolean local=Set.of("localhost","127.0.0.1").contains(uri.getHost());if(!"https".equals(uri.getScheme())&&!(local&&"http".equals(uri.getScheme())&&Set.of("CALLBACK","CLIENT_ORIGIN").contains(d.kind())))throw new IllegalArgumentException();if(!d.kind().equals("CALLBACK")&&uri.getPath()!=null&&!uri.getPath().isEmpty()&&!uri.getPath().equals("/"))throw new IllegalArgumentException();
   if(d.kind().equals("PG_ORIGIN")){if(!Set.of("api.eximbay.com","api-test.eximbay.com").contains(uri.getHost())||uri.getPort()!=-1&&uri.getPort()!=443)throw new IllegalArgumentException();}
   else if(!local)SafeWebReader.validate(value);else if(!Set.of("CALLBACK","CLIENT_ORIGIN").contains(d.kind()))throw new IllegalArgumentException();
  }catch(Exception e){throw new IllegalArgumentException("서비스 URL 형식을 확인해 주세요. 로컬 HTTP는 로그인 Callback·고객 화면에만 허용하며 PG API는 공식 Eximbay 주소만 허용합니다.");}
 }
 public boolean allowedEndpoint(URI request){for(var d:DEFINITIONS){if(!d.kind().equals("ENDPOINT"))continue;String configured=value(d.key(),"");if(configured.isBlank())continue;URI uri=URI.create(configured);if(Objects.equals(uri.getScheme(),request.getScheme())&&Objects.equals(uri.getHost(),request.getHost())&&uri.getPort()==request.getPort()&&Objects.equals(uri.getPath(),request.getPath())){SafeWebReader.validate(request.toString());return true;}}return false;}
}
