import argparse,csv,random,datetime
p=argparse.ArgumentParser();p.add_argument('output');p.add_argument('--rows',type=int,default=5000);p.add_argument('--seed',type=int,default=42);a=p.parse_args();assert 1<=a.rows<=50000
r=random.Random(a.seed); start=datetime.datetime(2026,10,1,tzinfo=datetime.timezone.utc)
with open(a.output,'w',newline='',encoding='utf-8') as f:
 w=csv.writer(f);w.writerow('transaction_id account_id amount currency type merchant country timestamp'.split())
 for i in range(a.rows):
  cents=r.randint(100,200000);w.writerow([f'S{a.seed}-TX{i:06}',f'ACC{r.randrange(100):03}',f'{cents//100}.{cents%100:02}','CAD',r.choice(['PURCHASE','TRANSFER','DEPOSIT']),r.choice(['Synthetic Grocery','Synthetic Store, Inc.','Synthetic Bank']),'CA',(start+datetime.timedelta(minutes=i)).isoformat()])
