package com.zik00.shop.service.integrations;
import tools.jackson.databind.*;
import java.util.*;

/** Declarative GET/JSON search adapter. No scripts, purchases, arbitrary HTTP methods or request bodies. */
public record PartnerSearchMapping(String queryParameter,String limitParameter,String apiKeyHeader,String clientIdHeader,String clientSecretHeader,String itemsPath,String namePath,String urlPath,String imagePath,String pricePath,String currencyPath,String shippingPath){
 public static String example(){return "{\"queryParameter\":\"q\",\"limitParameter\":\"limit\",\"apiKeyHeader\":\"X-API-Key\",\"clientIdHeader\":\"X-Client-Id\",\"clientSecretHeader\":\"X-Client-Secret\",\"itemsPath\":\"/items\",\"namePath\":\"/name\",\"urlPath\":\"/url\",\"imagePath\":\"/image\",\"pricePath\":\"/price\",\"currencyPath\":\"/currency\",\"shippingPath\":\"/shippingFee\"}";}
 public static PartnerSearchMapping parse(String raw){
  try{
   var node=new ObjectMapper().readTree(raw);if(!node.isObject())throw new IllegalArgumentException();
   var allowed=Set.of("queryParameter","limitParameter","apiKeyHeader","clientIdHeader","clientSecretHeader","itemsPath","namePath","urlPath","imagePath","pricePath","currencyPath","shippingPath");
   for(String key:node.propertyNames())if(!allowed.contains(key))throw new IllegalArgumentException();
   var mapping=new PartnerSearchMapping(text(node,"queryParameter"),text(node,"limitParameter"),text(node,"apiKeyHeader"),text(node,"clientIdHeader"),text(node,"clientSecretHeader"),text(node,"itemsPath"),text(node,"namePath"),text(node,"urlPath"),text(node,"imagePath"),text(node,"pricePath"),text(node,"currencyPath"),text(node,"shippingPath"));
   if(!mapping.queryParameter.matches("[A-Za-z][A-Za-z0-9_-]{0,63}")||!mapping.limitParameter.isEmpty()&&!mapping.limitParameter.matches("[A-Za-z][A-Za-z0-9_-]{0,63}")||mapping.queryParameter.equals(mapping.limitParameter))throw new IllegalArgumentException();
   var headers=new HashSet<String>();for(String header:List.of(mapping.apiKeyHeader,mapping.clientIdHeader,mapping.clientSecretHeader)){if(header.isEmpty())continue;String lower=header.toLowerCase(Locale.ROOT);if(!header.matches("[A-Za-z][A-Za-z0-9-]{0,63}")||Set.of("host","cookie","origin","referer","content-length","connection","accept").contains(lower)||lower.startsWith("proxy-")||lower.startsWith("sec-")||!headers.add(lower))throw new IllegalArgumentException();}
   for(String path:List.of(mapping.itemsPath,mapping.namePath,mapping.urlPath,mapping.pricePath))path(path,true);
   for(String path:List.of(mapping.imagePath,mapping.currencyPath,mapping.shippingPath))path(path,false);
   return mapping;
  }catch(Exception invalid){throw new IllegalArgumentException("검색 규격 JSON을 확인하세요. GET 검색 파라미터·안전한 인증 헤더·JSON Pointer 응답 경로만 사용할 수 있습니다.");}
 }
 private static String text(JsonNode node,String key){var value=node.path(key);if(value.isMissingNode())return "";if(!value.isTextual())throw new IllegalArgumentException();return value.asText();}
 private static void path(String path,boolean required){if(path.isEmpty()&&!required)return;if(!path.startsWith("/")||path.length()>200||path.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException();new ObjectMapper().createObjectNode().at(path);}
 public JsonNode read(JsonNode node,String pointer){return pointer.isEmpty()?node.path("__missing_optional_field__"):node.at(pointer);}
}
