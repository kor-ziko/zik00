package com.zik00.shop.dto.mypage;
import java.time.*;
import java.time.temporal.ChronoUnit;
public record WarehouseStorageResponse(long id,long warehouseOrderId,String productName,int quantity,Instant receivedAt,Instant dispatchedAt){
 public long getStorageDays(){return Math.max(0,ChronoUnit.DAYS.between(receivedAt.atZone(ZoneId.of("Asia/Tokyo")).toLocalDate(),(dispatchedAt==null?Instant.now():dispatchedAt).atZone(ZoneId.of("Asia/Tokyo")).toLocalDate()));}
}
