package com.reviewtrace.investigation;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/workspaces/{w}/investigations")
public class InvestigationController {
 private final InvestigationService service;
 public InvestigationController(InvestigationService service){this.service=service;}
 public record Create(UUID transactionId,String title,String description,String priority){}
 public record Assign(UUID assigneeId,Long version){}
 public record Priority(String priority,Long version){}
 public record Transition(String status,String resolution,String notes,Long version){}
 public record Comment(String content){}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(Principal p,@PathVariable UUID w,@RequestBody Create b){return service.create(w,p.getName(),b.transactionId(),b.title(),b.description(),b.priority());}
 @GetMapping public Map<String,Object> list(Principal p,@PathVariable UUID w,@RequestParam(required=false) String status,@RequestParam(required=false) String priority,@RequestParam(required=false) UUID assignee,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.list(w,p.getName(),status,priority,assignee,page,size);}
 @GetMapping("/{id}") public Map<String,Object> get(Principal p,@PathVariable UUID w,@PathVariable UUID id){return service.get(w,p.getName(),id);}
 @PatchMapping("/{id}/assignment") public Map<String,Object> assign(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestBody Assign b){return service.assign(w,p.getName(),id,b.assigneeId(),b.version());}
 @PatchMapping("/{id}/priority") public Map<String,Object> priority(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestBody Priority b){return service.priority(w,p.getName(),id,b.priority(),b.version());}
 @PostMapping("/{id}/transition") public Map<String,Object> transition(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestBody Transition b){return service.transition(w,p.getName(),id,b.status(),b.resolution(),b.notes(),b.version());}
 @PostMapping("/{id}/comments") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> comment(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestBody Comment b){return service.comment(w,p.getName(),id,b.content());}
 @GetMapping("/{id}/comments") public Map<String,Object> comments(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.history(w,p.getName(),id,false,page,size);}
 @GetMapping("/{id}/events") public Map<String,Object> events(Principal p,@PathVariable UUID w,@PathVariable UUID id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.history(w,p.getName(),id,true,page,size);}
}
