"""Local synthetic acceptance and latency test; retains test records."""
import urllib.request as u, urllib.error, urllib.parse, http.cookiejar, json, uuid, time, math, threading, concurrent.futures, datetime, csv, io
BASE='http://127.0.0.1:8080/api/v1'
class Client:
    def __init__(self):
        self.op=u.build_opener(u.HTTPCookieProcessor(http.cookiejar.CookieJar())); self.token=None
    def call(self,method,path,expected,data=None,form=False,raw=None,headers=None):
        h=dict(headers or {})
        if self.token: h['X-CSRF-TOKEN']=self.token
        if data is not None:
            h['Content-Type']='application/x-www-form-urlencoded' if form else 'application/json'
            raw=(urllib.parse.urlencode(data) if form else json.dumps(data)).encode()
        start=time.perf_counter()
        try: r=self.op.open(u.Request(BASE+path,raw,h,method=method),timeout=180)
        except urllib.error.HTTPError as e: r=e
        with r: code=r.code; body=r.read()
        elapsed=(time.perf_counter()-start)*1000
        assert code in expected,(method,path,code,body)
        return code,json.loads(body) if body else None,elapsed
    def refresh(self): self.token=self.call('GET','/auth/csrf',{200})[1]['token']

def main():
    suffix=uuid.uuid4().hex; pw='Synthetic-test-123!'
    def account(label):
        c=Client(); c.refresh(); email=f'm8-{label}-{suffix}@example.test'
        uid=c.call('POST','/auth/register',{201},{'email':email,'password':pw,'displayName':label})[1]['id']
        c.call('POST','/auth/login',{200},{'email':email,'password':pw},True); c.refresh(); return c,uid
    admin,_=account('admin'); reviewer,rid=account('reviewer')
    w='/workspaces/'+admin.call('POST','/workspaces',{201},{'name':'M8 '+suffix})[1]['id']
    admin.call('POST',w+'/members',{201},{'userId':rid,'role':'REVIEWER'})
    f=io.StringIO(); writer=csv.writer(f); writer.writerow('transaction_id,account_id,amount,currency,type,merchant,country,timestamp'.split(','))
    start=datetime.datetime(2026,10,1,tzinfo=datetime.timezone.utc)
    for i in range(5000):
        writer.writerow([f'T{i}',f'A{i%100}',20000 if i%500==0 else 30+i%41,'CAD','PURCHASE','Store','CA',(start+datetime.timedelta(minutes=i)).isoformat().replace('+00:00','Z')])
    boundary=uuid.uuid4().hex
    raw=(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic.csv"\r\nContent-Type: text/csv\r\n\r\n'+f.getvalue()+f'\r\n--{boundary}--\r\n').encode()
    _,batch,ms=admin.call('POST',w+'/imports',{201},raw=raw,headers={'Content-Type':'multipart/form-data; boundary='+boundary}); assert batch['accepted_rows']==5000; print('Import ms:',round(ms,2))
    _,_,ms=admin.call('POST',w+'/analysis',{200}); print('Analysis ms:',round(ms,2))
    assert admin.call('GET',w+'/analytics',{200})[1]['transactions']==5000
    tx=admin.call('GET',w+'/findings',{200})[1]['items'][0]['transaction_id']
    p=w+'/investigations'; case=admin.call('POST',p,{201},{'transactionId':tx,'title':'M8 concurrency','description':'Synthetic benchmark','priority':'HIGH'})[1]; q=p+'/'+case['id']
    for trial in range(10):
        before=admin.call('GET',q,{200})[1]; v=before['version']; events=admin.call('GET',q+'/events',{200})[1]['total']; priorities=[x for x in ['LOW','MEDIUM','HIGH','CRITICAL'] if x!=before['priority']][:2]
        barrier=threading.Barrier(2)
        def race(c,priority):
            barrier.wait(timeout=10); return c.call('PATCH',q+'/priority',{200,409},{'priority':priority,'version':v})
        with concurrent.futures.ThreadPoolExecutor(2) as pool:
            a=pool.submit(race,admin,priorities[0]); b=pool.submit(race,reviewer,priorities[1]); results=[a.result(),b.result()]
        assert sorted(r[0] for r in results)==[200,409],results
        after=admin.call('GET',q,{200})[1]; assert after['version']==v+1; assert after['priority']==priorities[next(i for i,r in enumerate(results) if r[0]==200)]
        assert admin.call('GET',q+'/events',{200})[1]['total']==events+1
        print('PASS race',trial+1,'one success, one conflict, one version increment, one event')
    report={};
    def measure(name,fn,target):
        for _ in range(5): fn()
        values=sorted(fn() for _ in range(50)); p95=values[math.ceil(.95*len(values))-1]; report[name]={'samples':50,'p50_ms':round((values[24]+values[25])/2,2),'p95_ms':round(p95,2),'max_ms':round(values[-1],2),'target_ms':target,'passed':p95<target}; print(name,report[name])
    for name,path,target in [('analytics',w+'/analytics',500),('transactions',w+'/transactions?size=50',300),('findings',w+'/findings?size=50',300),('investigations',p+'?size=50',300)]:
        measure(name,lambda path=path: admin.call('GET',path,{200})[2],target)
    state=admin.call('GET',q,{200})[1]
    def update():
        nonlocal state
        _,state,ms=admin.call('PATCH',q+'/priority',{200},{'priority':'LOW' if state['priority']!='LOW' else 'HIGH','version':state['version']}); return ms
    measure('priority_update',update,300)
    print('Workspace:',w,'case:',case['id']); print(json.dumps(report,indent=2)); assert all(r['passed'] for r in report.values()),'Latency target missed'; print('All M8 checks passed')
if __name__=='__main__': main()
