package com.zik00.shop.controller.localization;
import com.zik00.shop.service.integrations.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController
public class CountryServicesController {
 private final CountryServicePolicy policies;private final InternationalTaxEstimate tax;
 public CountryServicesController(CountryServicePolicy policies,InternationalTaxEstimate tax){this.policies=policies;this.tax=tax;}
 public record PublicPolicy(String country,String customsUrl,String tariffUrl,String taxUrl,boolean taxEstimateEnabled){}
 @GetMapping("/api/country-services/{country}") public PublicPolicy policy(@PathVariable String country){var p=policies.get(country);return new PublicPolicy(p.country(),p.customsUrl(),p.tariffUrl(),p.taxUrl(),p.taxEstimateEnabled());}
 @PostMapping("/api/mypage/import-estimate") public InternationalTaxEstimate.Estimate estimate(@RequestBody InternationalTaxEstimate.Request request){return tax.estimate(request);}
 @ExceptionHandler(IllegalArgumentException.class) public org.springframework.http.ResponseEntity<?> invalid(IllegalArgumentException error){return org.springframework.http.ResponseEntity.badRequest().body(Map.of("message",error.getMessage()));}
}
