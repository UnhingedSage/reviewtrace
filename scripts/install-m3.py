from pathlib import Path
import subprocess
root=Path.cwd()
assert (root/'backend/src/main/java/com/reviewtrace/workspace/WorkspaceService.java').is_file(), 'Run from ReviewTrace root'
p=root/'backend/pom.xml'; s=p.read_text()
if '<artifactId>commons-csv</artifactId>' not in s:
    s=s.replace('<dependencies>','<dependencies>\n        <dependency><groupId>org.apache.commons</groupId><artifactId>commons-csv</artifactId><version>1.14.1</version></dependency>',1);p.write_text(s)
p=root/'backend/src/main/resources/application.properties';s=p.read_text()
for line in ['spring.servlet.multipart.max-file-size=20MB','spring.servlet.multipart.max-request-size=21MB']:
    if line.split('=')[0]+'=' not in s:s+='\n'+line+'\n'
p.write_text(s)
print('M3 dependencies configured. Run scripts/test-backend.sh next.')
