package com.zik00.shop.dto.mypage;
import jakarta.validation.constraints.*;
public record WarehouseOrderRequest(@NotBlank @Pattern(regexp="DELIVERY|PURCHASE") String serviceType,@NotBlank @Size(max=255) String productName,@Size(max=2000) String localTrackingNumber,@Size(max=2000) String externalOrderNumber,@Positive Long purchaseId){}
