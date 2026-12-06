package com.reviewtrace.detection;
import com.reviewtrace.workspace.WorkspaceService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
public class DetectionService {
 private final JdbcTemplate db;private final WorkspaceService workspaces;
 public DetectionService(JdbcTemplate db,WorkspaceService workspaces){this.db=db;this.workspaces=workspaces;}
 @Transactional public Map<String,Object> run(UUID w,String email){
  if(!Set.of("ADMIN","REVIEWER").contains(workspaces.get(w,email).get("role")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Analysis permission required");
  var rows=db.query("SELECT id,account_reference,currency,amount,merchant,country,transaction_type,occurred_at FROM transactions WHERE workspace_id=? ORDER BY occurred_at,id LIMIT 50001",(r,n)->new DetectionEngine.Tx(r.getObject(1,UUID.class),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getString(5),r.getString(6),r.getString(7),r.getObject(8,OffsetDateTime.class).toInstant()),w);
  if(rows.size()>50000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Analysis limited to 50000 transactions");
  var findings=new DetectionEngine().analyze(rows,new BigDecimal("10000"));int inserted=0;
  for(var f:findings)inserted+=db.update("INSERT INTO findings(workspace_id,transaction_id,detection_type,severity,score,explanation,rule_version) VALUES (?,?,?,?,?,?,?) ON CONFLICT DO NOTHING",w,f.transactionId(),f.rule(),f.score()>=80?"HIGH":f.score()>=60?"MEDIUM":"LOW",f.score(),f.explanation(),"1.0");
  return Map.of("transactions",rows.size(),"findings",findings.size(),"inserted",inserted,"rule_version","1.0");
 }
 public Map<String,Object> list(UUID w,String email,int page,int size){workspaces.get(w,email);if(page<0||page>100000||size<1||size>200)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid pagination");return Map.of("items",db.queryForList("SELECT * FROM findings WHERE workspace_id=? ORDER BY score DESC,id LIMIT ? OFFSET ?",w,size,(long)page*size),"total",db.queryForObject("SELECT count(*) FROM findings WHERE workspace_id=?",Long.class,w));}
}
