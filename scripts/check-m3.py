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
 c=Client();c.refresh();email=f'm3-{label}-{suffix}@example.test';uid=c.call('POST','/auth/register',201,{'email':email,'password':pw,'displayName':label})['id'];c.call('POST','/auth/login',200,{'email':email,'password':pw},True);c.refresh();return c,uid
admin,_=account('admin');reviewer,rid=account('reviewer');viewer,vid=account('viewer');outsider,_=account('outsider')
w='/workspaces/'+admin.call('POST','/workspaces',201,{'name':'M3 '+suffix})['id'];other='/workspaces/'+outsider.call('POST','/workspaces',201,{'name':'M3 other '+suffix})['id']
admin.call('POST',w+'/members',201,{'userId':rid,'role':'REVIEWER'});admin.call('POST',w+'/members',201,{'userId':vid,'role':'VIEWER'})
header='transaction_id,account_id,amount,currency,type,merchant,country,timestamp\n'
row='T1,A1,42.50,CAD,PURCHASE,"Store, Inc.",CA,2026-10-01T10:30:00Z\n'
def upload(c,path,content,status,csrf=True):
 boundary=uuid.uuid4().hex;data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+content+f'\r\n--{boundary}--\r\n').encode();headers={'Content-Type':'multipart/form-data; boundary='+boundary}
 if csrf:headers['X-CSRF-TOKEN']=c.token
 try:r=c.op.open(u.Request(base+path+'/imports',data,headers,method='POST'),timeout=180)
 except urllib.error.HTTPError as e:r=e
 body=r.read();assert r.code==status,(r.code,body);print('PASS upload',status);return json.loads(body) if body else None
upload(admin,w,header+row,403,False);upload(viewer,w,header+row,403);upload(outsider,w,header+row,404)
b=upload(admin,w,header+row+row+row.replace('T1','T2',1).replace('42.50','-1')+row.replace('T1','T3',1).replace('2026-10-01T10:30:00Z','bad'),201)
assert (b['total_rows'],b['accepted_rows'],b['duplicate_rows'],b['rejected_rows'])==(4,1,1,2),b
assert len(b['errors'])==2
upload(admin,w,'wrong\n',400);upload(admin,w,header+row.replace('T1','rollback',1)+'"unterminated',400)
assert admin.call('GET',w+'/transactions',200)['total']==1
assert len(admin.call('GET',w+'/imports',200))==1
assert upload(reviewer,w,header+row,201)['duplicate_rows']==1
result = upload(reviewer,w,header+row.replace('T1','T4',1),201)
print("REVIEWER IMPORT RESULT:", json.dumps(result, indent=2))
assert result['accepted_rows']==1, result
assert upload(outsider,other,header+row,201)['accepted_rows']==1
items=viewer.call('GET',w+'/transactions?size=1&account=A1&currency=CAD&type=PURCHASE&sort=amount_desc',200);assert items['total']==2 and len(items['items'])==1
id=items['items'][0]['id'];viewer.call('GET',w+'/transactions/'+id,200);outsider.call('GET',other+'/transactions/'+id,404);outsider.call('GET',w+'/transactions',404);outsider.call('GET',other+'/imports/'+b['id'],404);viewer.call('GET',w+'/imports/'+b['id'],200);viewer.call('GET',w+'/transactions?size=201',400);viewer.call('GET',w+'/transactions?sort=bad',400)
start=time.monotonic();bulk=header+''.join(row.replace('T1',f'B{i}',1) for i in range(5000));assert upload(admin,w,bulk,201)['accepted_rows']==5000;print('5000 row import seconds:',round(time.monotonic()-start,3));print('All M3 checks passed; synthetic records retained:',suffix)
