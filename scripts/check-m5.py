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
admin,_=account('admin');reviewer,rid=account('reviewer');viewer,vid=account('viewer');outsider,_=account('outsider')
w='/workspaces/'+admin.call('POST','/workspaces',201,{'name':'M5 '+suffix})['id'];other='/workspaces/'+outsider.call('POST','/workspaces',201,{'name':'M5 other '+suffix})['id']
admin.call('POST',w+'/members',201,{'userId':rid,'role':'REVIEWER'});admin.call('POST',w+'/members',201,{'userId':vid,'role':'VIEWER'})
header='transaction_id,account_id,amount,currency,type,merchant,country,timestamp\n'
row='T1,A1,42.50,CAD,PURCHASE,"Store, Inc.",CA,2026-10-01T10:30:00Z\n'
def upload(c,path,content,status,csrf=True):
 boundary=uuid.uuid4().hex;data=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+content+f'\r\n--{boundary}--\r\n').encode();headers={'Content-Type':'multipart/form-data; boundary='+boundary}
 if csrf:headers['X-CSRF-TOKEN']=c.token
 try:r=c.op.open(u.Request(base+path+'/imports',data,headers,method='POST'),timeout=180)
 except urllib.error.HTTPError as e:r=e
 body=r.read();assert r.code==status,(r.code,body);print('PASS upload',status);return json.loads(body) if body else None
assert upload(admin,w,header+'T1,A1,20000,CAD,PURCHASE,Store,CA,2026-10-01T10:30:00Z\n',201)['accepted_rows']==1
admin.call('POST',w+'/analysis',200)
tx=admin.call('GET',w+'/findings',200)['items'][0]['transaction_id']
p=w+'/investigations'; body={'transactionId':tx,'title':'Synthetic case','description':'Review threshold finding','priority':'HIGH'}
viewer.call('POST',p,403,body);outsider.call('POST',p,404,body);admin.call('POST',p,403,body,csrf=False)
admin.call('POST',other+'/investigations',404,body) # admin is not a member
outsider.call('POST',other+'/investigations',404,body) # transaction belongs elsewhere
case=reviewer.call('POST',p,201,body);assert case['status']=='OPEN' and case['version']==0
q=p+'/'+case['id'];admin.call('POST',p,409,body)
viewer.call('GET',q,200);outsider.call('GET',q,404);outsider.call('GET',other+'/investigations/'+case['id'],404)
admin.call('POST',q+'/transition',409,{'status':'CLOSED','version':0})
admin.call('PATCH',q+'/assignment',400,{'assigneeId':vid,'version':0})
viewer.call('PATCH',q+'/assignment',403,{'assigneeId':rid,'version':0})
a=admin.call('PATCH',q+'/assignment',200,{'assigneeId':rid,'version':0});assert a['status']=='ASSIGNED' and a['version']==1
admin.call('PATCH',q+'/priority',409,{'priority':'LOW','version':0})
a=reviewer.call('PATCH',q+'/priority',200,{'priority':'CRITICAL','version':1});assert a['version']==2
assert viewer.call('GET',p+'?status=ASSIGNED&priority=CRITICAL&assignee='+rid,200)['total']==1
admin.call('GET',p+'?size=201',400)
viewer.call('POST',q+'/comments',403,{'content':'Not allowed'})
reviewer.call('POST',q+'/comments',201,{'content':'Synthetic evidence reviewed'})
assert viewer.call('GET',q+'/comments',200)['total']==1
assert reviewer.call('POST',q+'/transition',200,{'status':'IN_REVIEW','version':2})['version']==3
reviewer.call('POST',q+'/transition',400,{'status':'RESOLVED','version':3,'resolution':'FALSE_POSITIVE'})
assert reviewer.call('POST',q+'/transition',200,{'status':'RESOLVED','version':3,'resolution':'FALSE_POSITIVE','notes':'Synthetic expected activity'})['version']==4
assert admin.call('POST',q+'/transition',200,{'status':'CLOSED','version':4})['version']==5
admin.call('POST',q+'/transition',400,{'status':'OPEN','version':5})
a=admin.call('POST',q+'/transition',200,{'status':'OPEN','version':5,'notes':'Additional evidence'});assert a['version']==6 and a['resolution'] is None and a['assigned_to'] is None
assert viewer.call('GET',q+'/events',200)['total']==8
print('All M5 checks passed; workspace:',w,'case:',case['id'])
