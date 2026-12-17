package com.zik00.shop.controller.discovery;
import com.zik00.shop.service.discovery.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/discovery")
public class DiscoveryController {
    private final DiscoveryService service;
    public DiscoveryController(DiscoveryService service){this.service=service;}
    public record Url(@NotBlank @Size(max=2000)String url){}
    @PostMapping("/resolve") public DiscoveryService.Resolution resolve(@Valid @RequestBody Url request,HttpServletRequest http){return service.resolve(request.url(),http.getSession());}
    @GetMapping("/products/{id}") public DiscoveryService.View product(@PathVariable String id){return service.product(id);}
    @PostMapping("/products/{id}/refresh") public DiscoveryService.View refresh(@PathVariable String id,HttpServletRequest http){return service.refresh(id,http.getSession());}
    @GetMapping("/products/{id}/quote") public DiscoveryService.View quote(@PathVariable String id,@RequestParam int quantity){return service.quote(id,quantity);}
    public record QuoteRequest(@Min(1) @Max(10)int quantity,Map<String,String> options){}
    @PostMapping("/products/{id}/quote") public DiscoveryService.View quoteOptions(@PathVariable String id,@Valid @RequestBody QuoteRequest input){return service.quote(id,input.quantity(),input.options());}
    @GetMapping("/featured") public List<DiscoveryService.View> featured(){return service.featured();}
    @PostMapping("/manual") public DiscoveryService.View manual(@Valid @RequestBody DiscoveryService.Manual request,HttpServletRequest http){return service.manual(request,http.getSession());}
    @GetMapping("/manual-images/{id}") public ResponseEntity<byte[]> image(@PathVariable String id){return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(service.image(id));}
    @GetMapping("/search") public DiscoveryService.Results search(@RequestParam(defaultValue="")String q,@RequestParam(defaultValue="ALL")String category,@RequestParam(required=false)Long budget,@RequestParam(defaultValue="RELEVANCE")String sort,@RequestParam(required=false)String reference,HttpServletRequest http){service.limit(http.getSession());return service.search(q,category,budget,sort,reference,null,true);}
    @PostMapping(value="/image-search",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public DiscoveryService.Results imageSearch(@RequestParam MultipartFile image,@RequestParam(defaultValue="")String q,HttpServletRequest http)throws java.io.IOException{
        service.limit(http.getSession());
        if(image.getSize()>10000000)throw new IllegalArgumentException("画像は10MB以内にしてください。");
        return service.searchImage(image.getBytes(),q);
    }
    @GetMapping("/history") public List<DiscoveryService.HistoryView> history(){return service.histories();}
    @DeleteMapping("/history") public void clear(){service.deleteHistory(null);}
    @DeleteMapping("/history/{id}") public void remove(@PathVariable long id){service.deleteHistory(id);}
    @PostMapping("/history/{id}/replay") public DiscoveryService.Results replay(@PathVariable long id){return service.replay(id);}
    @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> invalid(IllegalArgumentException failure){return ResponseEntity.badRequest().body(Map.of("message",failure.getMessage()==null?"入力内容を確認してください。":failure.getMessage()));}
}
