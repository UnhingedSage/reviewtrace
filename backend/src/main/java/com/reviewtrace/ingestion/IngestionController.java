package com.reviewtrace.ingestion;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
@RestController
@RequestMapping("/api/v1/workspaces/{id}")
public class IngestionController {
 private final IngestionService service;
 public IngestionController(IngestionService service){this.service=service;}
 @PostMapping(value="/imports",consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED)
 public Map<String,Object> upload(Principal p,@PathVariable UUID id,@RequestParam("file") MultipartFile file){return service.upload(id,p.getName(),file);}
 @GetMapping("/imports") public List<Map<String,Object>> batches(Principal p,@PathVariable UUID id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.batches(id,p.getName(),page,size);}
 @GetMapping("/imports/{batchId}") public Map<String,Object> batch(Principal p,@PathVariable UUID id,@PathVariable UUID batchId){return service.batch(id,p.getName(),batchId);}
 @GetMapping("/transactions/{transactionId}") public Map<String,Object> transaction(Principal p,@PathVariable UUID id,@PathVariable UUID transactionId){return service.transaction(id,p.getName(),transactionId);}
 @GetMapping("/transactions") public Map<String,Object> transactions(Principal p,@PathVariable UUID id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size,@RequestParam(required=false) String account,@RequestParam(required=false) String currency,@RequestParam(required=false) String type,@RequestParam(defaultValue="newest") String sort){return service.transactions(id,p.getName(),page,size,account,currency,type,sort);}
}
