package com.reviewtrace.workspace;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
@Service
public class WorkspaceService {
 private final JdbcTemplate db;
 public WorkspaceService(JdbcTemplate db){this.db=db;}
 private UUID user(String email){return db.queryForObject("SELECT id FROM users WHERE email=?",UUID.class,email);}
 private void require(UUID id,String email,boolean admin){
  var roles=db.queryForList("SELECT role FROM workspace_members WHERE workspace_id=? AND user_id=?",String.class,id,user(email));
  if(roles.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Workspace not found");
  if(admin&&!roles.getFirst().equals("ADMIN"))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator required");
 }
 @Transactional public Map<String,Object> create(String email,String name,String description){UUID id=UUID.randomUUID(),u=user(email);db.update("INSERT INTO workspaces(id,name,description,created_by) VALUES (?,?,?,?)",id,name.strip(),description,u);db.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,'ADMIN')",id,u);return get(id,email);}
 public List<Map<String,Object>> list(String email){return db.queryForList("SELECT w.id,w.name,w.description,w.created_at,m.role FROM workspaces w JOIN workspace_members m ON m.workspace_id=w.id WHERE m.user_id=? ORDER BY w.created_at,w.id",user(email));}
 public Map<String,Object> get(UUID id,String email){require(id,email,false);return db.queryForMap("SELECT w.id,w.name,w.description,w.created_at,m.role FROM workspaces w JOIN workspace_members m ON m.workspace_id=w.id WHERE w.id=? AND m.user_id=?",id,user(email));}
 @Transactional public Map<String,Object> update(UUID id,String email,String name,String description){require(id,email,true);db.update("UPDATE workspaces SET name=?,description=? WHERE id=?",name.strip(),description,id);return get(id,email);}
 public List<Map<String,Object>> members(UUID id,String email){require(id,email,false);return db.queryForList("SELECT u.id,u.display_name,m.role,m.joined_at FROM workspace_members m JOIN users u ON u.id=m.user_id WHERE m.workspace_id=? ORDER BY u.id",id);}
 @Transactional public void add(UUID id,String email,UUID member,String role){require(id,email,true);if(!Set.of("ADMIN","REVIEWER","VIEWER").contains(role))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid role");if(!Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM users WHERE id=? AND active)",Boolean.class,member)))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found");try{db.update("INSERT INTO workspace_members(workspace_id,user_id,role) VALUES (?,?,?)",id,member,role);}catch(DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Already a member");}}
}
