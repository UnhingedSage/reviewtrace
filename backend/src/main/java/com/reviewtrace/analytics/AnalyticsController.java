package com.reviewtrace.analytics;
import java.security.Principal;
import java.util.*;
import com.reviewtrace.workspace.WorkspaceService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
@RestController @RequestMapping("/api/v1/workspaces/{id}")
public class AnalyticsController {
 private final JdbcTemplate db; private final WorkspaceService workspaces;
 public AnalyticsController(JdbcTemplate db,WorkspaceService workspaces){this.db=db;this.workspaces=workspaces;}
 @GetMapping("/analytics") @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public Map<String,Object> analytics(@PathVariable UUID id,Principal p){
  workspaces.get(id,p.getName());
  return Map.of("transactions",db.queryForObject("SELECT count(*) FROM transactions WHERE workspace_id=?",Long.class,id),
   "findings",db.queryForObject("SELECT count(*) FROM findings WHERE workspace_id=?",Long.class,id),
   "flagged",db.queryForObject("SELECT count(DISTINCT transaction_id) FROM findings WHERE workspace_id=?",Long.class,id),
   "investigations",db.queryForObject("SELECT count(*) FROM investigations WHERE workspace_id=?",Long.class,id),
   "severity",db.queryForList("SELECT severity AS label,count(*) AS count FROM findings WHERE workspace_id=? GROUP BY severity ORDER BY severity",id),
   "statuses",db.queryForList("SELECT status AS label,count(*) AS count FROM investigations WHERE workspace_id=? GROUP BY status ORDER BY status",id),
   "currencies",db.queryForList("SELECT currency AS label,count(*) AS count,sum(amount) AS amount FROM transactions WHERE workspace_id=? GROUP BY currency ORDER BY currency",id),
   "trend",db.queryForList("SELECT * FROM (SELECT to_char(occurred_at AT TIME ZONE 'UTC','YYYY-MM-DD') AS label,count(*) AS count FROM transactions WHERE workspace_id=? GROUP BY 1 ORDER BY 1 DESC LIMIT 30) d ORDER BY label",id));
 }
 public record EmailMember(@NotBlank @Email @Size(max=254) String email,@NotBlank String role){}
 @PostMapping("/members/by-email") @ResponseStatus(HttpStatus.CREATED) @Transactional
 public void add(@PathVariable UUID id,Principal p,@Valid @RequestBody EmailMember input){
  if(!"ADMIN".equals(workspaces.get(id,p.getName()).get("role")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator required");
  var ids=db.queryForList("SELECT id FROM users WHERE email=? AND active",UUID.class,input.email().strip().toLowerCase(Locale.ROOT));
  if(ids.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found");
  workspaces.add(id,p.getName(),ids.getFirst(),input.role());
 }
}
