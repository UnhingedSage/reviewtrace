package com.reviewtrace.auth;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
 private final JdbcTemplate db; private final PasswordEncoder encoder;
 public AuthController(JdbcTemplate db,PasswordEncoder encoder){this.db=db;this.encoder=encoder;}
 public record Registration(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=12,max=72) String password,@NotBlank @Size(max=120) String displayName){}
 @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
 public Map<String,Object> register(@Valid @RequestBody Registration input){
  if(input.password().getBytes(StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password exceeds BCrypt byte limit");
  String email=input.email().strip().toLowerCase(Locale.ROOT); UUID id=UUID.randomUUID();
  try {db.update("INSERT INTO users(id,email,password_hash,display_name) VALUES (?,?,?,?)",id,email,encoder.encode(input.password()),input.displayName().strip());}
  catch(DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");}
  return Map.of("id",id,"email",email,"displayName",input.displayName().strip());
 }
 @GetMapping("/me") public Map<String,Object> me(Principal p){return db.queryForMap("SELECT id,email,display_name FROM users WHERE email=?",p.getName());}
}
