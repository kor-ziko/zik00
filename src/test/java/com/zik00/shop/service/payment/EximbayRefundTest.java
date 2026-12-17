package com.zik00.shop.service.payment;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class EximbayRefundTest {
    @Test void sendsPartialRefundUsingVerifiedOriginalAndStableRefundId() {
        var properties = new EximbayProperties(true, "live", "test-merchant", "live_fixture",
                "https://example.test", "https://example.test", "P000", false);
        var gateway = new EximbayGateway(properties, new ObjectMapper());
        var builder = RestClient.builder().baseUrl("https://unused-fixture.test");
        var runtime=org.mockito.Mockito.mock(com.zik00.shop.service.integrations.ConnectedServiceSettings.class);
        org.mockito.Mockito.when(runtime.value(org.mockito.ArgumentMatchers.anyString(),org.mockito.ArgumentMatchers.anyString())).thenAnswer(call->call.getArgument(0).equals("eximbayApiKey")?"live_rotated_fixture":call.getArgument(1));
        ReflectionTestUtils.setField(properties,"runtime",runtime);
        var server = MockRestServiceServer.bindTo(builder).build();
        ReflectionTestUtils.setField(gateway, "restClient", builder.build());
        server.expect(requestTo("https://api.eximbay.com/v1/payments/retrieve"))
                .andExpect(header("Authorization","Basic "+java.util.Base64.getEncoder().encodeToString("live_rotated_fixture:".getBytes(java.nio.charset.StandardCharsets.UTF_8))))
                .andRespond(withSuccess("""
                    {"rescode":"0000","payment":{"order_id":"original","currency":"JPY","amount":"3000","balance":"3000","transaction_id":"txn123"}}
                    """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://api.eximbay.com/v1/payments/retrieve"))
                .andExpect(jsonPath("$.payment.refund_id").value("KF-R-17"))
                .andRespond(withSuccess("{\"rescode\":\"Q004\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://api.eximbay.com/v1/payments/txn123/cancel"))
                .andExpect(jsonPath("$.refund.refund_type").value("P"))
                .andExpect(jsonPath("$.refund.refund_amount").value("500"))
                .andRespond(withSuccess("""
                    {"rescode":"0000","refund":{"refund_id":"KF-R-17","refund_amount":"500.00","refund_transaction_id":"refund123"},"payment":{"order_id":"original","currency":"JPY"}}
                    """, MediaType.APPLICATION_JSON));
        assertThat(gateway.refund("original", "JPY", 3000, 500, "KF-R-17")).isEqualTo("PG:refund123");
        server.verify();
    }
}
