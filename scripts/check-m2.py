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
a,b=Client(),Client(); suffix=uuid.uuid4().hex; pw='Synthetic-test-123!'
a.call('GET','/workspaces',401); a.refresh(); b.refresh()
ea='m2-a-'+suffix+'@example.test'; eb='m2-b-'+suffix+'@example.test'
ra={'email':ea,'password':pw,'displayName':'Test A'}; rb={'email':eb,'password':pw,'displayName':'Test B'}
a.call('POST','/auth/register',403,ra,csrf=False); a.call('POST','/auth/register',201,ra); a.call('POST','/auth/register',409,ra); a.call('POST','/auth/register',400,{**ra,'email':'bad'}); member=b.call('POST','/auth/register',201,rb)['id']
a.call('POST','/auth/login',401,{'email':ea,'password':'wrong'},True)
for c,e in [(a,ea),(b,eb)]:
    c.call('POST','/auth/login',200,{'email':e,'password':pw},True); c.refresh(); c.call('GET','/auth/me',200)
w=a.call('POST','/workspaces',201,{'name':'M2 synthetic '+suffix,'description':'Test'})['id']; path='/workspaces/'+w
assert a.call('GET',path,200)['role']=='ADMIN'; assert b.call('GET','/workspaces',200)==[]; b.call('GET',path,404); b.call('GET',path+'/members',404); b.call('PATCH',path,404,{'name':'Denied'}); a.call('POST',path+'/members',400,{'userId':member,'role':'INVALID'}); a.call('POST',path+'/members',201,{'userId':member,'role':'VIEWER'}); a.call('POST',path+'/members',409,{'userId':member,'role':'VIEWER'}); assert b.call('GET',path,200)['role']=='VIEWER'; b.call('PATCH',path,403,{'name':'Denied'}); b.call('POST',path+'/members',403,{'userId':member,'role':'ADMIN'}); a.call('PATCH',path,200,{'name':'M2 updated '+suffix}); a.call('GET',path+'/members',200); a.call('POST','/auth/logout',200); a.call('GET','/auth/me',401)
print('All M2 HTTP checks passed. Synthetic records retained:',suffix)
