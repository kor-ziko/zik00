package com.zik00.shop.service.payment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EximbayPropertiesTest {
    @Test
    void acceptsMatchingTestCredentialsAndConfiguredMethods() {
        EximbayProperties properties = new EximbayProperties(
                true, "test", "1849705C64", "test_key", "https://api.example.com/",
                "https://shop.example.com/", "P354,P000,P354,unknown", true
        );

        assertThat(properties.configured()).isTrue();
        assertThat(properties.apiBaseUrl()).isEqualTo("https://api-test.eximbay.com");
        assertThat(properties.callbackBaseUrl()).isEqualTo("https://api.example.com");
        assertThat(properties.testSimulationEnabled()).isTrue();
        assertThat(properties.paymentMethods()).containsExactly(
                EximbayPaymentMethod.PAYPAY, EximbayPaymentMethod.CARD
        );
    }
}
