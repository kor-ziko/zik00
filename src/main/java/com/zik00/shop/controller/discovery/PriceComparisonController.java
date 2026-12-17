package com.zik00.shop.controller.discovery;
import com.zik00.shop.service.discovery.PriceComparisonService;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.Map;
@RestController
public class PriceComparisonController {
 private final PriceComparisonService service;
 public PriceComparisonController(PriceComparisonService service){this.service=service;}
 @PostMapping("/api/discovery/compare") public Object compare(@Valid @RequestBody PriceComparisonService.Selection input){return service.compare(input);}
 @PostMapping("/api/admin/discovery/comparison-reviews") public Object review(@Valid @RequestBody PriceComparisonService.Review input,java.security.Principal principal){return service.review(input,principal.getName());}
 @ExceptionHandler(IllegalArgumentException.class) public org.springframework.http.ResponseEntity<?> invalid(IllegalArgumentException e){return org.springframework.http.ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
}
