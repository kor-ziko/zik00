package com.zik00.shop.dto.mypage;
import com.zik00.shop.domain.warehouse.WarehouseOrder;
public record WarehouseOrderView(WarehouseOrder order,String orderNumber,String memberName){}
