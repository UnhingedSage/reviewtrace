from pathlib import Path
p=Path('backend/pom.xml')
s=p.read_text()
if '<artifactId>spring-boot-starter-security</artifactId>' not in s:
    s=s.replace('<dependencies>', '<dependencies>\n        <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>',1)
    p.write_text(s)
p=Path('backend/src/main/resources/application.properties')
s=p.read_text()
if 'server.servlet.session.cookie.http-only' not in s:
    p.write_text(s.rstrip()+'\nserver.servlet.session.cookie.http-only=true\nserver.servlet.session.cookie.same-site=lax\nserver.servlet.session.timeout=30m\n')
