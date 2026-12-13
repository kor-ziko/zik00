package com.zik00.shop.dto.mypage;
import jakarta.validation.constraints.Size;
public record WarehouseReferenceRequest(@Size(max=100) String localTrackingNumber,@Size(max=100) String externalOrderNumber){}
