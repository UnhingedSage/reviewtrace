package com.reviewtrace.detection;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/workspaces/{id}")
public class DetectionController {
 private final DetectionService service;
 public DetectionController(DetectionService service){this.service=service;}
 @PostMapping("/analysis") public Map<String,Object> run(Principal p,@PathVariable UUID id){return service.run(id,p.getName());}
 @GetMapping("/findings") public Map<String,Object> list(Principal p,@PathVariable UUID id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.list(id,p.getName(),page,size);}
}
