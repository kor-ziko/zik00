package com.zik00.admin.dto.agency_management.warehouse;
import jakarta.validation.constraints.*;
import java.time.Instant;
import com.zik00.admin.domain.agency_management.warehouse.WarehouseReceipt;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
public final class WarehouseDtos{
 public record Arrival(@NotBlank @Size(max=255) String productName,@Size(max=100) String trackingNumber,@Size(max=100) String externalOrderNumber,@Size(max=1000) String memo,@Min(1) @Max(100000) int quantity,@NotNull Instant receivedAt,@Positive Long warehouseOrderId){}
 public record ReceiptDetails(@NotBlank @Size(max=255) String productName,@Size(max=100) String trackingNumber,@Size(max=100) String externalOrderNumber,@Size(max=1000) String memo,@Min(1) @Max(100000) int quantity,@Min(0) long version){}
 public record Match(@Positive long warehouseOrderId,@Min(0) long version){}
 public record Version(@Min(0) long version){}
 public record References(@Size(max=2000) String localTrackingNumber,@Size(max=2000) String externalOrderNumber,@Min(0) long version,@Size(max=30) String carrier){
  public References(String localTrackingNumber,String externalOrderNumber,long version){this(localTrackingNumber,externalOrderNumber,version,null);}
 }
 public record ReceiptDates(@Min(0) long version,Instant receivingCompletedAt,Instant noDataRegisteredAt){}
 public record ReceiptView(WarehouseReceipt receipt,WarehouseOrder order,long storageDays,String state){}
}
