package com.zik00.admin.service.agency_management.warehouse;

import com.zik00.shop.domain.warehouse.WarehouseOrder;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class WarehouseOrderReferencesTest {
    @Test void storesBothNumbersAndTheCarrierOnTheSameProduct() {
        var order = new WarehouseOrder(7, 11L, "PURCHASE", "상품");
        order.references(" TRACK-100 ", " ORDER-200 ", "CJ");
        assertThat(order.getLocalTrackingNumber()).isEqualTo("TRACK-100");
        assertThat(order.getExternalOrderNumber()).isEqualTo("ORDER-200");
        assertThat(order.getCarrier()).isEqualTo("CJ");
        assertThat(order.getTrackingKey()).isEqualTo("TRACK100");
        assertThat(order.getExternalOrderKey()).isEqualTo("ORDER200");
    }

    @Test void oldApiClientsDoNotClearTheSavedCarrierAndUnknownCarriersCannotChangeNumbers() {
        var order = new WarehouseOrder(7, 11L, "PURCHASE", "상품");
        order.references("TRACK-100", "ORDER-200", "LOTTE");
        order.references("TRACK-101", "ORDER-201", null);
        assertThat(order.getCarrier()).isEqualTo("LOTTE");
        assertThatThrownBy(() -> order.references("changed", "changed", "NOT_A_CARRIER"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("택배사");
        assertThat(order.getExternalOrderNumber()).isEqualTo("ORDER-201");
        assertThat(order.getLocalTrackingNumber()).isEqualTo("TRACK-101");
    }
}
