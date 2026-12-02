package com.reviewtrace.workspace;
import java.util.*;
import java.security.Principal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/workspaces")
public class WorkspaceController {
 private final WorkspaceService service;
 public WorkspaceController(WorkspaceService service){this.service=service;}
 public record WorkspaceInput(@NotBlank @Size(max=120) String name,@Size(max=2000) String description){}
 public record MemberInput(@NotNull UUID userId,@NotBlank String role){}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(Principal p,@Valid @RequestBody WorkspaceInput i){return service.create(p.getName(),i.name(),i.description());}
 @GetMapping public List<Map<String,Object>> list(Principal p){return service.list(p.getName());}
 @GetMapping("/{id}") public Map<String,Object> get(Principal p,@PathVariable UUID id){return service.get(id,p.getName());}
 @PatchMapping("/{id}") public Map<String,Object> update(Principal p,@PathVariable UUID id,@Valid @RequestBody WorkspaceInput i){return service.update(id,p.getName(),i.name(),i.description());}
 @GetMapping("/{id}/members") public List<Map<String,Object>> members(Principal p,@PathVariable UUID id){return service.members(id,p.getName());}
 @PostMapping("/{id}/members") @ResponseStatus(HttpStatus.CREATED) public void add(Principal p,@PathVariable UUID id,@Valid @RequestBody MemberInput i){service.add(id,p.getName(),i.userId(),i.role());}
}
