package com.zik00.admin.controller.settings_management.operations;
import com.zik00.shop.service.integrations.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/settings-management/integrations")
public class IntegrationSettingsController {
 private final RuntimeIntegrationSettings settings;private final IntegrationProperties properties;
 public IntegrationSettingsController(RuntimeIntegrationSettings settings,IntegrationProperties properties){this.settings=settings;this.properties=properties;}
 public record Update(@NotBlank @Pattern(regexp="SET|DISABLE|RESET")String action,@Size(max=4000)String value,@Min(0)long version,boolean confirmed){}
 public record Field(String key,String label,String group,boolean secret,String kind,String value,boolean configured,boolean overridden,long version){}
 @GetMapping public List<Field> list(){return RuntimeIntegrationSettings.DEFINITIONS.stream().map(d->{String value=properties.effective(d.key());return new Field(d.key(),d.label(),d.group(),d.secret(),d.kind(),d.secret()?"":value,!value.isBlank(),settings.overridden(d.key()),settings.version(d.key()));}).toList();}
 @PutMapping("/{key}") public List<Field> save(@PathVariable String key,@Valid @RequestBody Update input,java.security.Principal actor){settings.save(key,input.action(),input.value(),input.version(),input.confirmed(),actor.getName());return list();}
 @ExceptionHandler(IllegalArgumentException.class) public org.springframework.http.ResponseEntity<?> invalid(IllegalArgumentException e){return org.springframework.http.ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
 @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class) public org.springframework.http.ResponseEntity<?> conflict(){return org.springframework.http.ResponseEntity.status(409).body(Map.of("message","설정이 동시에 변경되었습니다. 다시 조회해 주세요."));}
}
