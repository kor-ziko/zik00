package com.zik00.shop.controller.payment;

import com.zik00.shop.dto.payment.PaymentPrepareRequest;
import com.zik00.shop.dto.payment.PaymentPrepareResponse;
import com.zik00.shop.dto.payment.PaymentStartRequest;
import com.zik00.shop.dto.payment.PaymentStartResponse;
import com.zik00.shop.dto.payment.PaymentTestRequest;
import com.zik00.shop.dto.payment.PaymentTestResponse;
import com.zik00.shop.service.payment.EximbayGateway;
import com.zik00.shop.service.payment.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.util.stream.Collectors;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/prepare")
    public PaymentPrepareResponse prepare(@Valid @RequestBody PaymentPrepareRequest request) {
        return paymentService.prepare(request);
    }

    @PostMapping("/start")
    public PaymentStartResponse start(@Valid @RequestBody PaymentStartRequest request) {
        return paymentService.start(request.paymentId(), request.paymentMethod());
    }

    @PostMapping("/test-result")
    public PaymentTestResponse testResult(@Valid @RequestBody PaymentTestRequest request) {
        return paymentService.simulateResult(request.paymentId(), "success".equals(request.result()));
    }

    @RequestMapping(value = "/eximbay/status", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<String> status(HttpServletRequest request) throws IOException {
        try {
            paymentService.processEximbayResult(rawParameters(request));
            return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                    .body("rescode=0000&resmsg=Success");
        } catch (RuntimeException exception) {
            return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN)
                    .body("rescode=9999&resmsg=Failed");
        }
    }

    @RequestMapping(value = "/eximbay/return", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<Void> result(HttpServletRequest request) throws IOException {
        try {
            PaymentService.EximbayProcessingResult processed =
                    paymentService.processEximbayResult(rawParameters(request));
            String message = processed.state() == EximbayGateway.PaymentState.FAILED
                    ? "결제가 승인되지 않았습니다." : processed.message();
            return redirect(paymentService.resultUrl(processed.paymentId(), processed.state(), message));
        } catch (RuntimeException exception) {
            return redirect(paymentService.resultUrl(
                    "", EximbayGateway.PaymentState.FAILED, "결제 결과를 확인하지 못했습니다."
            ));
        }
    }

    private ResponseEntity<Void> redirect(String url) {
        return ResponseEntity.status(303).location(URI.create(url)).build();
    }

    private String rawParameters(HttpServletRequest request) throws IOException {
        if (request.getQueryString() != null && !request.getQueryString().isBlank()) {
            return request.getQueryString();
        }
        return request.getReader().lines().collect(Collectors.joining());
    }
}
