package com.zik00.admin.controller.settings_management.operations;
import com.zik00.shop.service.integrations.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/settings-management/country-services")
public class CountryServiceController {
 private final CountryServicePolicy countries;private final InternationalTaxEstimate tax;
 public CountryServiceController(CountryServicePolicy countries,InternationalTaxEstimate tax){this.countries=countries;this.tax=tax;}
 public record Update(CountryServicePolicy.Profile profile,boolean confirmed){}
 @GetMapping("/countries") public List<Map<String,String>> countries(){return Arrays.stream(Locale.getISOCountries()).map(code->Map.of("code",code,"name",new Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.KOREAN))).sorted(Comparator.comparing(row->row.get("name"))).toList();}
 @GetMapping("/{country}") public CountryServicePolicy.Profile get(@PathVariable String country){return countries.get(country);}
 @PutMapping("/{country}") public CountryServicePolicy.Profile save(@PathVariable String country,@RequestBody Update update){if(update==null||update.profile()==null||!CountryServicePolicy.country(country).equals(update.profile().country()))throw new IllegalArgumentException("국가를 확인하세요.");return countries.save(update.profile(),update.confirmed());}
 @PostMapping("/tax-estimate") public InternationalTaxEstimate.Estimate estimate(@RequestBody InternationalTaxEstimate.Request input){return tax.estimate(input);}
 @ExceptionHandler(IllegalArgumentException.class) public org.springframework.http.ResponseEntity<?> invalid(IllegalArgumentException error){return org.springframework.http.ResponseEntity.badRequest().body(Map.of("message",error.getMessage()));}
}
