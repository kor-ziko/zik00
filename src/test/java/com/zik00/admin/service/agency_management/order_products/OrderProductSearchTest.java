package com.zik00.admin.service.agency_management.order_products;

import com.zik00.admin.dto.agency_management.order_products.OrderProductResponse;
import com.zik00.admin.service.agency_management.warehouse.WarehouseService;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderProductSearchTest {
    private final WarehouseService warehouse = mock(WarehouseService.class);
    private final OrderProductService service = spy(new OrderProductService(null,null,null,null,null,null,warehouse));

    @Test void externalNumberFindsTheExactPaidProductWithoutMatchingOtherProductsOfTheMember() {
        doReturn(List.of(product(1,"JP-LOCAL-ORDER"), product(2,"JP-SECOND"))).when(service).findAll();
        when(warehouse.matchingPurchaseIds("shoporder100")).thenReturn(Set.of(2L));
        assertThat(service.search(" SHOPORDER100 ","ALL")).extracting(OrderProductResponse::purchaseId).containsExactly(2L);
    }

    @Test void internationalTrackingSearchIgnoresHyphensAndSpaces() {
        doReturn(List.of(product(1,"AB-12 34"),product(2,"DIFFERENT"))).when(service).findAll();
        when(warehouse.matchingPurchaseIds("ab1234")).thenReturn(Set.of());
        assertThat(service.search("ab1234","PURCHASE")).extracting(OrderProductResponse::purchaseId).containsExactly(1L);
    }

    @Test void deliveryFilterDoesNotReturnPaidPurchaseProducts() {
        assertThat(service.search("","DELIVERY")).isEmpty();
        verify(service,never()).findAll();
        verifyNoInteractions(warehouse);
    }

    @Test void emptyQueryKeepsAllPaidOrdersAndInvalidTypeIsRejected() {
        doReturn(List.of(product(1,""),product(2,""))).when(service).findAll();
        assertThat(service.search("","ALL")).hasSize(2);
        verifyNoInteractions(warehouse);
        assertThatThrownBy(()->service.search("","UNKNOWN")).isInstanceOf(IllegalArgumentException.class);
    }

    private OrderProductResponse product(long id,String tracking) {
        return new OrderProductResponse(id,"INTERNAL-"+id,10,"같은 회원","상품 "+id,1,1000,"JPY",null,null,
                "결제완료",LocalDate.of(2026,11,26),null,null,tracking,null,null,0,"NOT_REQUIRED");
    }
}
