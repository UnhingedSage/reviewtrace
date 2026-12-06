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
 c=Client();c.refresh();email=f'm5-{label}-{suffix}@example.test';uid=c.call('POST','/auth/register',201,{'email':email,'password':pw,'displayName':label})['id'];c.call('POST','/auth/login',200,{'email':email,'password':pw},True);c.refresh();return c,uid
header='transaction_id,account_id,amount,currency,type,merchant,country,timestamp\n'
row='T1,A1,42.50,CAD,PURCHASE,"Store, Inc.",CA,2026-10-01T10:30:00Z\n'
def upload(c,path,content,status,csrf=True):
 boundary=uuid.uuid4().hex;data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+content+f'\r\n--{boundary}--\r\n').encode();headers={'Content-Type':'multipart/form-data; boundary='+boundary}
 if csrf:headers['X-CSRF-TOKEN']=c.token
 try:r=c.op.open(u.Request(base+path+'/imports',data,headers,method='POST'),timeout=180)
 except urllib.error.HTTPError as e:r=e
 body=r.read();assert r.code==status,(r.code,body);print('PASS upload',status);return json.loads(body) if body else None
admin,_=account('admin'); viewer,vid=account('viewer'); outsider,_=account('outsider')
w='/workspaces/'+admin.call('POST','/workspaces',201,{'name':'M7 '+suffix})['id']
assert admin.call('GET',w+'/analytics',200)['transactions']==0
outsider.call('GET',w+'/analytics',404)
email=f'm5-viewer-{suffix}@example.test'
admin.call('POST',w+'/members/by-email',201,{'email':email,'role':'VIEWER'})
admin.call('POST',w+'/members/by-email',409,{'email':email,'role':'VIEWER'})
viewer.call('POST',w+'/members/by-email',403,{'email':email,'role':'VIEWER'})
admin.call('POST',w+'/members/by-email',403,{'email':email,'role':'VIEWER'},csrf=False)
assert upload(admin,w,header+'T1,A1,20000,CAD,PURCHASE,Store,CA,2026-10-01T10:30:00Z\nT2,A1,50,USD,PURCHASE,Store,US,2026-10-02T10:30:00Z\n',201)['accepted_rows']==2
admin.call('POST',w+'/analysis',200)
a=viewer.call('GET',w+'/analytics',200)
assert a['transactions']==2 and a['findings']==1 and a['flagged']==1 and a['investigations']==0,a
assert {r['label']:float(r['amount']) for r in a['currencies']}=={'CAD':20000,'USD':50},a
assert sum(r['count'] for r in a['trend'])==2 and sum(r['count'] for r in a['severity'])==1,a
print('All M7 analytics and authorization checks passed')
