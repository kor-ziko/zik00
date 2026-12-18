package com.zik00.shop.service.integrations;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/** Informational estimates only. Never changes checkout amounts or customs declarations. */
@Service
public class InternationalTaxEstimate {
 public record Item(String hsCode,String originCountry,BigDecimal customsValue){}
 public record Request(String originCountry,String destinationCountry,String currency,BigDecimal shipping,BigDecimal insurance,List<Item> items){}
 public record Estimate(String status,String destinationCountry,String currency,BigDecimal tax,BigDecimal duty,Instant checkedAt,String source,boolean estimated){}
 private final ConnectedServiceSettings settings;private final IntegrationProperties limits;private final ProviderHttpClient http;private final CountryServicePolicy countries;private final ObjectMapper mapper;
 public InternationalTaxEstimate(ConnectedServiceSettings settings,IntegrationProperties limits,ProviderHttpClient http,CountryServicePolicy countries,ObjectMapper mapper){this.settings=settings;this.limits=limits;this.http=http;this.countries=countries;this.mapper=mapper;}
 public Estimate estimate(Request request){if(request==null)throw new IllegalArgumentException("조회 조건을 입력하세요.");String origin=CountryServicePolicy.country(request.originCountry()),destination=CountryServicePolicy.country(request.destinationCountry());String currency=request.currency()==null?"":request.currency().toUpperCase(Locale.ROOT);try{java.util.Currency.getInstance(currency);}catch(Exception e){throw new IllegalArgumentException("통화 코드를 확인하세요.");}amount(request.shipping(),true);amount(request.insurance(),true);if(request.items()==null||request.items().isEmpty()||request.items().size()>50)throw new IllegalArgumentException("품목은 1~50개 입력하세요.");var items=new ArrayList<Map<String,Object>>();for(Item item:request.items()){if(item==null||item.hsCode()==null||!item.hsCode().matches("[0-9]{8}"))throw new IllegalArgumentException("품목별 8자리 HS 코드가 필요합니다.");amount(item.customsValue(),false);items.add(Map.of("hs_code",item.hsCode(),"duty_origin_country_alpha2",CountryServicePolicy.country(item.originCountry()),"customs_value",item.customsValue()));}
  if(!countries.get(destination).taxEstimateEnabled())return unavailable("NOT_ENABLED",destination,currency);
  if(settings.get("easyshipKey").isBlank())return unavailable("NOT_CONFIGURED",destination,currency);
  try{var body=Map.of("origin_country_alpha2",origin,"destination_country_alpha2",destination,"currency",currency,"shipment_charge",request.shipping(),"insurance_fee",request.insurance(),"items",items);var result=mapper.readTree(http.call(settings.get("easyshipUrl"),Map.of("Authorization","Bearer "+settings.get("easyshipKey")),body,limits.getDailyRequestLimit())).path("tax_and_duty");if(!currency.equals(result.path("currency").asText()))throw new IllegalArgumentException();BigDecimal tax=result.path("tax").decimalValue(),duty=result.path("duty").decimalValue();if(!result.path("tax").isNumber()||!result.path("duty").isNumber())throw new IllegalArgumentException();amount(tax,true);amount(duty,true);return new Estimate("ESTIMATED",destination,currency,tax,duty,Instant.now(),"EASYSHIP",true);}catch(RuntimeException e){return unavailable(ProviderHttpClient.failureStatus(e),destination,currency);}
 }
 private static void amount(BigDecimal number,boolean zero){if(number==null||number.signum()<0||!zero&&number.signum()==0||number.compareTo(new BigDecimal("1000000000"))>0||number.scale()>4)throw new IllegalArgumentException("금액은 통화 기준 0~1,000,000,000 범위로 입력하세요.");}
 private Estimate unavailable(String status,String destination,String currency){return new Estimate(status,destination,currency,null,null,Instant.now(),"EASYSHIP",true);}
}
