package com.reviewtrace.ingestion;

import com.reviewtrace.workspace.WorkspaceService;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.time.*;
import java.util.*;
import org.apache.commons.csv.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class IngestionService {
 private final JdbcTemplate db;
 private final WorkspaceService workspaces;
 private static final List<String> HEADER=List.of("transaction_id","account_id","amount","currency","type","merchant","country","timestamp");
 public IngestionService(JdbcTemplate db,WorkspaceService workspaces){this.db=db;this.workspaces=workspaces;}
 private static ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
 private void access(UUID w,String email,boolean write){
  Object role=workspaces.get(w,email).get("role");
  if(write&&!Set.of("ADMIN","REVIEWER").contains(role))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Import permission required");
 }
 private static String field(CSVRecord r,int i,int max){String s=r.get(i).strip();if(s.isEmpty()||s.length()>max||s.indexOf(0)>=0)throw new IllegalArgumentException("Invalid "+HEADER.get(i));return s;}
 record Row(String external,String account,BigDecimal amount,String currency,String type,String merchant,String country,OffsetDateTime time){}
 private static Row parse(CSVRecord r){
  if(r.size()!=8)throw new IllegalArgumentException("Expected eight fields");
  String external=field(r,0,120),account=field(r,1,120),currency=field(r,3,3),type=field(r,4,30),merchant=field(r,5,200),country=field(r,6,2);
  BigDecimal amount;try{String raw=field(r,2,24);if(!raw.matches("[0-9]{1,15}(\\.[0-9]{1,4})?"))throw new NumberFormatException();amount=new BigDecimal(raw);if(amount.signum()<=0)throw new NumberFormatException();}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid amount");}
  try{Currency.getInstance(currency);}catch(IllegalArgumentException e){throw new IllegalArgumentException("Invalid currency");}
  if(!Set.of("PURCHASE","TRANSFER","WITHDRAWAL","DEPOSIT","REFUND").contains(type))throw new IllegalArgumentException("Invalid type");
  if(!Set.of(Locale.getISOCountries()).contains(country))throw new IllegalArgumentException("Invalid country");
  OffsetDateTime time;try{time=OffsetDateTime.parse(field(r,7,64));if(time.getYear()<1900||time.getYear()>2100)throw new IllegalArgumentException();}catch(RuntimeException e){throw new IllegalArgumentException("Invalid timestamp");}
  return new Row(external,account,amount,currency,type,merchant,country,time);
 }
 @Transactional public Map<String,Object> upload(UUID w,String email,MultipartFile file){
  access(w,email,true);if(file.isEmpty()||file.getSize()>20*1024*1024)throw bad("File must be between 1 byte and 20 MiB");
  UUID batch=UUID.randomUUID();String name=Objects.toString(file.getOriginalFilename(),"upload.csv").replace('\\','/');name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]","");if(name.isBlank())name="upload.csv";if(name.length()>255)name=name.substring(0,255);
  UUID user=db.queryForObject("SELECT id FROM users WHERE email=?",UUID.class,email);
  db.update("INSERT INTO import_batches(id,workspace_id,imported_by,filename) VALUES (?,?,?,?)",batch,w,user,name);
  int total=0,accepted=0,rejected=0,duplicates=0;
  try(var reader=new PushbackReader(new InputStreamReader(file.getInputStream(),StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)),1)){
   int first=reader.read();if(first!=-1&&first!=0xfeff)reader.unread(first);
   try(var parser=CSVFormat.RFC4180.parse(reader)){
    var it=parser.iterator();if(!it.hasNext()||!it.next().toList().equals(HEADER))throw bad("Unexpected CSV header");
    while(it.hasNext()){
     CSVRecord record=it.next();if(++total>50000)throw bad("Maximum 50000 data records");
     Row row;try{row=parse(record);}catch(IllegalArgumentException e){rejected++;db.update("INSERT INTO import_errors(batch_id,record_number,reason) VALUES (?,?,?)",batch,record.getRecordNumber(),e.getMessage());continue;}
     int inserted=db.update("INSERT INTO transactions(workspace_id,import_batch_id,external_id,account_reference,amount,currency,transaction_type,merchant,country,occurred_at) VALUES (?,?,?,?,?,?,?,?,?,?) ON CONFLICT(workspace_id,external_id) DO NOTHING",w,batch,row.external(),row.account(),row.amount(),row.currency(),row.type(),row.merchant(),row.country(),row.time());
     accepted+=inserted;duplicates+=1-inserted;
    }
   }
  }catch(IOException|UncheckedIOException e){throw bad("Malformed CSV or invalid UTF-8");}
  db.update("UPDATE import_batches SET total_rows=?,accepted_rows=?,rejected_rows=?,duplicate_rows=? WHERE id=?",total,accepted,rejected,duplicates,batch);
  return batch(w,email,batch);
 }
 private static void page(int page,int size){if(page<0||page>100000||size<1||size>200)throw bad("Invalid pagination");}
 public List<Map<String,Object>> batches(UUID w,String email,int page,int size){access(w,email,false);page(page,size);return db.queryForList("SELECT * FROM import_batches WHERE workspace_id=? ORDER BY imported_at DESC,id LIMIT ? OFFSET ?",w,size,(long)page*size);}
 public Map<String,Object> batch(UUID w,String email,UUID id){access(w,email,false);var rows=db.queryForList("SELECT * FROM import_batches WHERE workspace_id=? AND id=?",w,id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Import not found");var result=new LinkedHashMap<>(rows.getFirst());result.put("errors",db.queryForList("SELECT record_number,reason FROM import_errors WHERE batch_id=? ORDER BY record_number LIMIT 100",id));return result;}
 public Map<String,Object> transaction(UUID w,String email,UUID id){access(w,email,false);var rows=db.queryForList("SELECT * FROM transactions WHERE workspace_id=? AND id=?",w,id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found");return rows.getFirst();}
 public Map<String,Object> transactions(UUID w,String email,int page,int size,String account,String currency,String type,String sort){
  access(w,email,false);page(page,size);StringBuilder where=new StringBuilder(" WHERE workspace_id=?");List<Object> args=new ArrayList<>();args.add(w);
  if(account!=null){where.append(" AND account_reference=?");args.add(account);}if(currency!=null){where.append(" AND currency=?");args.add(currency);}if(type!=null){where.append(" AND transaction_type=?");args.add(type);}
  String order=switch(sort){case "newest"->"occurred_at DESC,id";case "oldest"->"occurred_at ASC,id";case "amount_desc"->"amount DESC,id";default->throw bad("Invalid sort");};
  Long total=db.queryForObject("SELECT count(*) FROM transactions"+where,Long.class,args.toArray());args.add(size);args.add((long)page*size);
  return Map.of("items",db.queryForList("SELECT * FROM transactions"+where+" ORDER BY "+order+" LIMIT ? OFFSET ?",args.toArray()),"total",total,"page",page,"size",size);
 }
}
