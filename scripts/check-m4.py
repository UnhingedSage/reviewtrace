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
admin,_=account('admin');reviewer,rid=account('reviewer');viewer,vid=account('viewer');outsider,_=account('outsider')
w='/workspaces/'+admin.call('POST','/workspaces',201,{'name':'M4 '+suffix})['id'];other='/workspaces/'+outsider.call('POST','/workspaces',201,{'name':'M4 other '+suffix})['id']
admin.call('POST',w+'/members',201,{'userId':rid,'role':'REVIEWER'});admin.call('POST',w+'/members',201,{'userId':vid,'role':'VIEWER'})
header='transaction_id,account_id,amount,currency,type,merchant,country,timestamp\n'
row='T1,A1,42.50,CAD,PURCHASE,"Store, Inc.",CA,2026-10-01T10:30:00Z\n'
def upload(c,path,content,status,csrf=True):
 boundary=uuid.uuid4().hex;data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+content+f'\r\n--{boundary}--\r\n').encode();headers={'Content-Type':'multipart/form-data; boundary='+boundary}
 if csrf:headers['X-CSRF-TOKEN']=c.token
 try:r=c.op.open(u.Request(base+path+'/imports',data,headers,method='POST'),timeout=180)
 except urllib.error.HTTPError as e:r=e
 body=r.read();assert r.code==status,(r.code,body);print('PASS upload',status);return json.loads(body) if body else None
from datetime import datetime,timedelta,timezone
start=datetime(2026,10,1,tzinfo=timezone.utc)
rows=[]
for i in range(12):
 rows.append([f'N{i}','A1',40+i%4,'CAD','PURCHASE','Store','CA',(start+timedelta(hours=i)).isoformat()])
rows.append(['ANOM','A1',20000,'CAD','PURCHASE','NewStore','US',(start+timedelta(hours=13)).isoformat()])
for i in range(7):
 rows.append([f'V{i}','A2',25,'CAD','PURCHASE','Store','CA',(start+timedelta(minutes=i)).isoformat()])
buf=io.StringIO();writer=csv.writer(buf);writer.writerows(rows)
assert upload(admin,w,header+buf.getvalue(),201)['accepted_rows']==len(rows)
viewer.call('POST',w+'/analysis',403);outsider.call('POST',w+'/analysis',404)
admin.call('POST',w+'/analysis',403,csrf=False)
r=admin.call('POST',w+'/analysis',200);assert r['transactions']==len(rows) and r['inserted']>0,r
f=viewer.call('GET',w+'/findings?size=200',200)['items'];rules={x['detection_type'] for x in f};assert rules=={'THRESHOLD','Z_SCORE','IQR','NEW_COUNTRY','NEW_MERCHANT','VELOCITY','REPEATED_PAYMENT'},rules
assert reviewer.call('POST',w+'/analysis',200)['inserted']==0
assert outsider.call('GET',other+'/findings',200)['total']==0
outsider.call('GET',w+'/findings',404);admin.call('GET',w+'/findings?size=201',400)
print('All M4 HTTP checks passed; synthetic records retained:',suffix)
