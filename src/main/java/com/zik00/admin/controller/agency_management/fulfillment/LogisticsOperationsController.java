package com.zik00.admin.controller.agency_management.fulfillment;

import com.zik00.admin.service.agency_management.fulfillment.*;
import com.zik00.admin.service.agency_management.fulfillment.LogisticsOperationsService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/admin/agency-management/operations")
public class LogisticsOperationsController {
    private final LogisticsOperationsService service;private final LogisticsSpreadsheetService spreadsheets;
    public LogisticsOperationsController(LogisticsOperationsService service,LogisticsSpreadsheetService spreadsheets){this.service=service;this.spreadsheets=spreadsheets;}
    public record Expected(@Min(1)@Max(100000)int quantity,@Min(0)long version){}
    @GetMapping("/orders") public Object board(@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="ALL")String state,@RequestParam(defaultValue="false")boolean delayed,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="50")int size){return service.board(q,state,delayed,page,size,null);}
    @PutMapping("/orders/{id}/expected") @ResponseStatus(HttpStatus.NO_CONTENT) public void expected(@PathVariable long id,@Valid @RequestBody Expected input){service.declare(id,input.quantity(),input.version(),null);}
    @GetMapping("/policy") public Object policy(){return service.policy();}
    @PutMapping("/policy") public Object policy(@Valid @RequestBody Policy input){return service.policy(input);}
    @GetMapping("/receipts/{id}/photos") public Object photos(@PathVariable long id){return service.photos(id,null);}
    @GetMapping("/receipts/{id}") public Object receipt(@PathVariable long id){return service.receipt(id);}
    @PostMapping("/receipts/{id}/photos") public Object photo(@PathVariable long id,@RequestParam long version,@RequestParam(defaultValue="")String caption,@RequestParam MultipartFile file)throws java.io.IOException{return service.photo(id,version,caption,file.getBytes());}
    @GetMapping("/photos/{id}") public ResponseEntity<byte[]> image(@PathVariable long id){return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(service.image(id,null));}
    @GetMapping("/cases") public Object cases(){return service.cases(null);}
    @PostMapping("/cases") public Object open(@Valid @RequestBody OpenCase input){return service.open(input,null);}
    @GetMapping("/cases/{id}/events") public Object history(@PathVariable long id){return service.caseEvents(id,null);}
    @PostMapping("/cases/{id}/{action}") public Object transition(@PathVariable long id,@PathVariable String action,@Valid @RequestBody CaseAction input){return service.transition(id,action,input,null);}
    @GetMapping("/labels") public Object labels(){return service.labels();}
    @PutMapping("/labels") public Object label(@Valid @RequestBody LabelInput input){return service.label(input);}
    @GetMapping("/scan") public Object lookup(@RequestParam String tracking){return service.preview(tracking);}
    @PostMapping("/scan") public Object scan(@Valid @RequestBody Scan input){return service.scan(input);}
    @GetMapping("/scan/history") public Object scanHistory(){return service.scanHistory();}
    @GetMapping("/xlsx/template") public ResponseEntity<byte[]> template(@RequestParam String kind){return xlsx(spreadsheets.template(kind),"template.xlsx");}
    @GetMapping("/xlsx/export") public ResponseEntity<byte[]> export(@RequestParam String kind,@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="ALL")String state){return xlsx(spreadsheets.export(kind,q,state),"orders.xlsx");}
    @PostMapping("/xlsx/import") public Object importFile(@RequestParam String kind,@RequestParam(defaultValue="false")boolean apply,@RequestParam MultipartFile file)throws java.io.IOException{return spreadsheets.importFile(kind,file.getBytes(),apply);}
    private ResponseEntity<byte[]> xlsx(byte[] bytes,String name){return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).header("Content-Disposition","attachment; filename="+name).cacheControl(CacheControl.noStore()).body(bytes);}
}
