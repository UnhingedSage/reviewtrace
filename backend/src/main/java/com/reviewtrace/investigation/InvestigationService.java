package com.reviewtrace.investigation;

import com.reviewtrace.workspace.WorkspaceService;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvestigationService {
    private final JdbcTemplate db;
    private final WorkspaceService workspaces;
    private static final Set<String> PRIORITIES=Set.of("LOW","MEDIUM","HIGH","CRITICAL");
    private static final Set<String> STATES=Set.of("OPEN","ASSIGNED","IN_REVIEW","RESOLVED","CLOSED");
    private static final Set<String> RESOLUTIONS=Set.of("FALSE_POSITIVE","EXPECTED_ACTIVITY","POLICY_VIOLATION","ESCALATED","INCONCLUSIVE");
    public InvestigationService(JdbcTemplate db, WorkspaceService workspaces){this.db=db;this.workspaces=workspaces;}
    private ResponseStatusException error(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private UUID actor(UUID w,String email,boolean write){
        var role=workspaces.get(w,email).get("role");
        if(write&&!Set.of("ADMIN","REVIEWER").contains(role))throw error(HttpStatus.FORBIDDEN,"Write permission required");
        return db.queryForObject("SELECT id FROM users WHERE email=?",UUID.class,email);
    }
    private String text(String value,int max){if(value==null||value.isBlank()||value.strip().length()>max)throw error(HttpStatus.BAD_REQUEST,"Invalid text");return value.strip();}
    private String choice(String value,Set<String> allowed){if(value==null||!allowed.contains(value))throw error(HttpStatus.BAD_REQUEST,"Invalid option");return value;}
    private Map<String,Object> row(UUID w,UUID id){var rows=db.queryForList("SELECT * FROM investigations WHERE workspace_id=? AND id=?",w,id);if(rows.isEmpty())throw error(HttpStatus.NOT_FOUND,"Investigation not found");return rows.getFirst();}
    private String snapshot(UUID w,UUID id){return db.queryForObject("SELECT to_jsonb(i)::text FROM investigations i WHERE workspace_id=? AND id=?",String.class,w,id);}
    private void event(UUID w,UUID id,UUID actor,String action,String before,String reason){db.update("INSERT INTO investigation_events(workspace_id,investigation_id,actor_id,action,previous_state,new_state,reason) VALUES (?,?,?,?,CAST(? AS jsonb),CAST(? AS jsonb),?)",w,id,actor,action,before,snapshot(w,id),reason);}
    private void version(Map<String,Object> old,Long expected){if(expected==null||expected<0)throw error(HttpStatus.BAD_REQUEST,"Version required");if(((Number)old.get("version")).longValue()!=expected)throw error(HttpStatus.CONFLICT,"Stale version");}
    private void changed(int count){if(count!=1)throw error(HttpStatus.CONFLICT,"Concurrent update");}
    @Transactional public Map<String,Object> create(UUID w,String email,UUID tx,String title,String description,String priority){
        UUID a=actor(w,email,true),id=UUID.randomUUID();
        if(tx==null||!Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM findings WHERE workspace_id=? AND transaction_id=?)",Boolean.class,w,tx)))throw error(HttpStatus.NOT_FOUND,"Flagged transaction not found");
        int n=db.update("INSERT INTO investigations(id,workspace_id,transaction_id,title,description,priority,created_by) VALUES (?,?,?,?,?,?,?) ON CONFLICT(workspace_id,transaction_id) DO NOTHING",id,w,tx,text(title,160),text(description,4000),choice(priority,PRIORITIES),a);
        if(n==0)throw error(HttpStatus.CONFLICT,"Investigation already exists");event(w,id,a,"CREATE",null,null);return row(w,id);
    }
    public Map<String,Object> get(UUID w,String email,UUID id){actor(w,email,false);return row(w,id);}
    public Map<String,Object> list(UUID w,String email,String status,String priority,UUID assignee,int page,int size){
        actor(w,email,false);if(page<0||page>100000||size<1||size>200)throw error(HttpStatus.BAD_REQUEST,"Invalid pagination");
        String sql=" FROM investigations WHERE workspace_id=?";List<Object> args=new ArrayList<>();args.add(w);
        if(status!=null){sql+=" AND status=?";args.add(choice(status,STATES));}if(priority!=null){sql+=" AND priority=?";args.add(choice(priority,PRIORITIES));}if(assignee!=null){sql+=" AND assigned_to=?";args.add(assignee);}
        Long total=db.queryForObject("SELECT count(*)"+sql,Long.class,args.toArray());args.add(size);args.add((long)page*size);
        return Map.of("total",total,"items",db.queryForList("SELECT *"+sql+" ORDER BY updated_at DESC,id LIMIT ? OFFSET ?",args.toArray()));
    }
    @Transactional public Map<String,Object> assign(UUID w,String email,UUID id,UUID assignee,Long expected){
        UUID a=actor(w,email,true);var old=row(w,id);version(old,expected);String state=(String)old.get("status");
        if(!Set.of("OPEN","ASSIGNED","IN_REVIEW").contains(state))throw error(HttpStatus.CONFLICT,"Case not active");
        if(assignee==null||!Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM workspace_members m JOIN users u ON u.id=m.user_id WHERE m.workspace_id=? AND m.user_id=? AND m.role IN ('ADMIN','REVIEWER') AND u.active)",Boolean.class,w,assignee)))throw error(HttpStatus.BAD_REQUEST,"Assignee must be an active reviewer or admin");
        String before=snapshot(w,id);changed(db.update("UPDATE investigations SET assigned_to=?,status=?,version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",assignee,state.equals("OPEN")?"ASSIGNED":state,w,id,expected));event(w,id,a,"ASSIGN",before,null);return row(w,id);
    }
    @Transactional public Map<String,Object> priority(UUID w,String email,UUID id,String priority,Long expected){UUID a=actor(w,email,true);var old=row(w,id);version(old,expected);if(old.get("status").equals("CLOSED"))throw error(HttpStatus.CONFLICT,"Closed case");String before=snapshot(w,id);changed(db.update("UPDATE investigations SET priority=?,version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",choice(priority,PRIORITIES),w,id,expected));event(w,id,a,"PRIORITY",before,null);return row(w,id);}
    @Transactional public Map<String,Object> transition(UUID w,String email,UUID id,String target,String resolution,String notes,Long expected){
        UUID a=actor(w,email,true);var old=row(w,id);version(old,expected);choice(target,STATES);String from=(String)old.get("status");String before=snapshot(w,id);
        if(from.equals("ASSIGNED")&&target.equals("IN_REVIEW")){changed(db.update("UPDATE investigations SET status=?,version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",target,w,id,expected));}
        else if(from.equals("IN_REVIEW")&&target.equals("RESOLVED")){changed(db.update("UPDATE investigations SET status=?,resolution=?,resolution_notes=?,resolved_at=now(),version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",target,choice(resolution,RESOLUTIONS),text(notes,4000),w,id,expected));}
        else if(from.equals("RESOLVED")&&target.equals("CLOSED")){changed(db.update("UPDATE investigations SET status=?,version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",target,w,id,expected));}
        else if(Set.of("RESOLVED","CLOSED").contains(from)&&target.equals("OPEN")){notes=text(notes,4000);changed(db.update("UPDATE investigations SET status='OPEN',assigned_to=NULL,resolution=NULL,resolution_notes=NULL,resolved_at=NULL,version=version+1,updated_at=now() WHERE workspace_id=? AND id=? AND version=?",w,id,expected));}
        else throw error(HttpStatus.CONFLICT,"Invalid status transition");
        event(w,id,a,target.equals("OPEN")?"REOPEN":"TRANSITION",before,target.equals("OPEN")?notes:null);return row(w,id);
    }
    @Transactional public Map<String,Object> comment(UUID w,String email,UUID id,String content){UUID a=actor(w,email,true);row(w,id);UUID cid=UUID.randomUUID();db.update("INSERT INTO investigation_comments(id,workspace_id,investigation_id,author_id,content) VALUES (?,?,?,?,?)",cid,w,id,a,text(content,4000));event(w,id,a,"COMMENT",null,cid.toString());return db.queryForMap("SELECT * FROM investigation_comments WHERE id=?",cid);}
    public Map<String,Object> history(UUID w,String email,UUID id,boolean events,int page,int size){actor(w,email,false);row(w,id);if(page<0||page>100000||size<1||size>200)throw error(HttpStatus.BAD_REQUEST,"Invalid pagination");String table=events?"investigation_events":"investigation_comments";String order=events?"id":"created_at,id";return Map.of("items",db.queryForList("SELECT * FROM "+table+" WHERE workspace_id=? AND investigation_id=? ORDER BY "+order+" LIMIT ? OFFSET ?",w,id,size,(long)page*size),"total",db.queryForObject("SELECT count(*) FROM "+table+" WHERE workspace_id=? AND investigation_id=?",Long.class,w,id));}
}
