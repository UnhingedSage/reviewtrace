package com.reviewtrace.auth;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletResponse;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
 @Bean UserDetailsService userDetailsService(JdbcTemplate db){
  return email -> db.query("SELECT email,password_hash,active FROM users WHERE email=?", (r,n)->User.withUsername(r.getString(1)).password(r.getString(2)).disabled(!r.getBoolean(3)).roles("USER").build(), email.strip().toLowerCase(java.util.Locale.ROOT)).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));
 }
 static void reply(HttpServletResponse r,int status,String message) throws java.io.IOException {r.setStatus(status);r.setContentType("application/json");r.getWriter().write("{\"message\":\""+message+"\"}");}
 @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
  return http.authorizeHttpRequests(a->a.requestMatchers("/api/v1/health","/actuator/health","/api/v1/auth/csrf","/api/v1/auth/register","/api/v1/auth/login").permitAll().anyRequest().authenticated())
   .formLogin(f->f.loginProcessingUrl("/api/v1/auth/login").usernameParameter("email").successHandler((q,r,a)->reply(r,200,"Authenticated")).failureHandler((q,r,e)->reply(r,401,"Invalid credentials")))
   .logout(l->l.logoutUrl("/api/v1/auth/logout").logoutSuccessHandler((q,r,a)->reply(r,200,"Logged out")))
   .exceptionHandling(e->e.authenticationEntryPoint((q,r,x)->reply(r,401,"Authentication required")).accessDeniedHandler((q,r,x)->reply(r,403,"Access denied")))
   .requestCache(c->c.disable()).build();
 }
}
