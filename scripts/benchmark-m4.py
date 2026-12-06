# Run only against the local synthetic development instance. Creates two test accounts and one workspace.
import urllib.request as u, urllib.error, urllib.parse, http.cookiejar, json, uuid
base='http://127.0.0.1:8080/api/v1'
class Client:
    def __init__(self): self.op=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar())); self.token=None
    def call(self,method,path,expected,data=None,form=False,csrf=True):
        headers={}
        if data is not None:
            headers['Content-Type']='application/x-www-form-urlencoded' if form else 'application/json'
            data=(urllib.parse.urlencode(data) if form else json.dumps(data)).encode()
        if csrf and self.token: headers['X-CSRF-TOKEN']=self.token
        try: r=self.op.open(u.Request(base+path,data,headers,method=method),timeout=15)
        except urllib.error.HTTPError as e: r=e
        body=r.read(); assert r.code==expected,(method,path,r.code,body)
        print('PASS',method,path,expected)
        return json.loads(body) if body else None
    def refresh(self): self.token=self.call('GET','/auth/csrf',200)['token']
import time, csv, io
suffix=uuid.uuid4().hex;pw='Synthetic-test-123!'
def account(label):
 c=Client();c.refresh();email=f'm4-{label}-{suffix}@example.test';uid=c.call('POST','/auth/register',201,{'email':email,'password':pw,'displayName':label})['id'];c.call('POST','/auth/login',200,{'email':email,'password':pw},True);c.refresh();return c,uid
header='transaction_id,account_id,amount,currency,type,merchant,country,timestamp\n'
row='T1,A1,42.50,CAD,PURCHASE,"Store, Inc.",CA,2026-10-01T10:30:00Z\n'
def upload(c,path,content,status,csrf=True):
 boundary=uuid.uuid4().hex;data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+content+f'\r\n--{boundary}--\r\n').encode();headers={'Content-Type':'multipart/form-data; boundary='+boundary}
 if csrf:headers['X-CSRF-TOKEN']=c.token
 try:r=c.op.open(u.Request(base+path+'/imports',data,headers,method='POST'),timeout=180)
 except urllib.error.HTTPError as e:r=e
 body=r.read();assert r.code==status,(r.code,body);print('PASS upload',status);return json.loads(body) if body else None
from datetime import datetime,timedelta,timezone
import random
admin,_=account('benchmark');w='/workspaces/'+admin.call('POST','/workspaces',201,{'name':'M4 benchmark '+suffix})['id']
rng=random.Random(20261205);buf=io.StringIO();writer=csv.writer(buf);start=datetime(2026,10,1,tzinfo=timezone.utc)
for a in range(100):
 for i in range(50):
  amount=(20000 if a%4==0 else 350) if i==49 and a%2==0 else rng.randint(30,70)
  writer.writerow([f'T{a*50+i}',f'A{a}',amount,'CAD','PURCHASE','NewStore' if i==40 else 'Store','US' if i==41 else 'CA',(start+timedelta(hours=i)).isoformat()])
assert upload(admin,w,header+buf.getvalue(),201)['accepted_rows']==5000
start_time=time.perf_counter();result=admin.call('POST',w+'/analysis',200);elapsed=time.perf_counter()-start_time
assert result['transactions']==5000
print('First analysis:',result,'seconds:',round(elapsed,4),'target_met:',elapsed<10)
start_time=time.perf_counter();result=admin.call('POST',w+'/analysis',200);elapsed=time.perf_counter()-start_time
assert result['inserted']==0
print('Repeat analysis:',result,'seconds:',round(elapsed,4),'workspace:',w)
