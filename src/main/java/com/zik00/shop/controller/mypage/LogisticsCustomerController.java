package com.zik00.shop.controller.mypage;
import com.zik00.admin.service.agency_management.fulfillment.LogisticsOperationsService;
import com.zik00.admin.service.agency_management.fulfillment.LogisticsOperationsService.*;
import com.zik00.shop.service.auth.AuthenticatedUserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mypage/logistics")
public class LogisticsCustomerController {
    private final LogisticsOperationsService service;private final AuthenticatedUserService auth;
    public LogisticsCustomerController(LogisticsOperationsService service,AuthenticatedUserService auth){this.service=service;this.auth=auth;}
    private long member(){return auth.getCurrentUser().getMemberId();}
    @GetMapping("/orders") public Object orders(@RequestParam(defaultValue="0")int page){return service.board("","ALL",false,page,50,member());}
    @PostMapping("/orders/{id}/expected") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void expected(@PathVariable long id,@Valid @RequestBody com.zik00.admin.controller.agency_management.fulfillment.LogisticsOperationsController.Expected input){service.declare(id,input.quantity(),input.version(),member());}
    @GetMapping("/cases") public Object cases(){return service.cases(member());}
    @GetMapping("/orders/{id}/photos") public Object evidence(@PathVariable long id){return service.evidence(id,member());}
    @GetMapping("/photos/{id}") public org.springframework.http.ResponseEntity<byte[]> image(@PathVariable long id){return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.IMAGE_JPEG).cacheControl(org.springframework.http.CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(service.image(id,member()));}
    @PostMapping("/cases") public Object open(@Valid @RequestBody OpenCase input){return service.open(input,member());}
    @GetMapping("/cases/{id}/events") public Object events(@PathVariable long id){return service.caseEvents(id,member());}
    @PostMapping("/cases/{id}/cancel") public Object cancel(@PathVariable long id,@Valid @RequestBody CaseAction input){return service.transition(id,"cancel",input,member());}
}
