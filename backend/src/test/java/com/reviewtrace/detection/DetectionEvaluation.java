package com.reviewtrace.detection;
import java.util.*;
import java.time.*;
import java.math.*;
public class DetectionEvaluation {
 static final Instant START=Instant.parse("2026-10-01T00:00:00Z");
 static DetectionEngine.Tx tx(int id,String account,String currency,int amount,String merchant,String country,long minutes){return new DetectionEngine.Tx(new UUID(0,id),account,currency,BigDecimal.valueOf(amount),merchant,country,"PURCHASE",START.plusSeconds(minutes*60));}
 static List<DetectionEngine.Finding> run(List<DetectionEngine.Tx> rows){return new DetectionEngine().analyze(rows,BigDecimal.valueOf(10000));}
 static Set<String> rules(List<DetectionEngine.Finding> f,int id){var s=new HashSet<String>();for(var x:f)if(x.transactionId().equals(new UUID(0,id)))s.add(x.rule());return s;}
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS "+name);}
 public static void correctness(){
 var rows=new ArrayList<DetectionEngine.Tx>();for(int i=0;i<12;i++)rows.add(tx(i+1,"A","CAD",40+i%4,"Store","CA",60*i));
 rows.add(tx(13,"A","CAD",20000,"New","US",780));
 var f=run(rows);check(rules(f,13).equals(Set.of("Z_SCORE","IQR","THRESHOLD","NEW_COUNTRY","NEW_MERCHANT")),"statistical and novelty rules");
 check(f.stream().anyMatch(x->x.rule().equals("IQR")&&x.explanation().contains("44.50")),"IQR numerical fence");
 check(f.stream().anyMatch(x->x.rule().equals("Z_SCORE")&&x.explanation().contains("17851.43")),"population Z-score");
 rows.add(tx(14,"A","USD",500,"New","US",781));check(rules(run(rows),14).isEmpty(),"currency isolation");
 rows.add(tx(15,"B","CAD",500,"New","US",781));check(rules(run(rows),15).isEmpty(),"account isolation");
 var burst=new ArrayList<DetectionEngine.Tx>();for(int i=0;i<7;i++)burst.add(tx(i+1,"A","CAD",25,"Store","CA",i));
 check(rules(run(burst),6).equals(Set.of("VELOCITY","REPEATED_PAYMENT")),"velocity and repeats");
 check(rules(run(List.of(tx(1,"A","CAD",25,"Store","CA",0),tx(2,"A","CAD",25,"Store","CA",0))),2).isEmpty(),"equal timestamp isolation");
 var past=run(rows);rows.add(tx(16,"A","CAD",99999,"Future","US",99999));check(run(rows).stream().filter(x->!x.transactionId().equals(new UUID(0,16))).toList().equals(past),"future leakage");
 check(rules(run(List.of(tx(1,"A","CAD",25,"Store","CA",0),tx(2,"A","CAD",25,"Store","CA",6))),2).isEmpty(),"repeat window expiry");
 var constant=new ArrayList<DetectionEngine.Tx>();for(int i=0;i<12;i++)constant.add(tx(i+1,"A","CAD",40,"Store","CA",60*i));constant.add(tx(13,"A","CAD",500,"Store","CA",780));check(rules(run(constant),13).isEmpty(),"documented zero variance limitation");
 }
 public static void main(String[] args){correctness();var rows=new ArrayList<DetectionEngine.Tx>();var labels=new HashSet<UUID>();var random=new Random(20261205);for(int a=0;a<100;a++){for(int i=0;i<50;i++){int id=a*50+i+1;boolean anomaly=i==49&&a%2==0;int amount=anomaly?(a%4==0?20000:350):30+random.nextInt(41);String merchant=i==40?"NewStore":"Store";String country=i==41?"US":"CA";rows.add(tx(id,"A"+a,"CAD",amount,merchant,country,i*60L));if(anomaly)labels.add(new UUID(0,id));}}
 long start=System.nanoTime();var findings=run(rows);double seconds=(System.nanoTime()-start)/1e9;var flagged=new HashSet<UUID>();for(var f:findings)flagged.add(f.transactionId());long tp=flagged.stream().filter(labels::contains).count(),fp=flagged.size()-tp,fn=labels.size()-tp,tn=rows.size()-tp-fp-fn;double p=(double)tp/Math.max(1,tp+fp),r=(double)tp/Math.max(1,tp+fn);System.out.printf(Locale.ROOT,"rows=%d findings=%d TP=%d FP=%d FN=%d TN=%d precision=%.4f recall=%.4f F1=%.4f engine_seconds=%.4f%n",rows.size(),findings.size(),tp,fp,fn,tn,p,r,2*p*r/Math.max(1e-12,p+r),seconds);
 }
}
