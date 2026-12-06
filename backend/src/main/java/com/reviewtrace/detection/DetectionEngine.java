package com.reviewtrace.detection;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
public final class DetectionEngine {
 public record Tx(UUID id,String account,String currency,BigDecimal amount,String merchant,String country,String type,Instant time){}
 public record Finding(UUID transactionId,String rule,int score,String explanation){}
 private static double quantile(double[] a,double p){double x=p*(a.length-1);int i=(int)x;return a[i]+(a[Math.min(i+1,a.length-1)]-a[i])*(x-i);}
 public List<Finding> analyze(List<Tx> input,BigDecimal threshold){
  var sorted=new ArrayList<>(input);sorted.sort(Comparator.comparing(Tx::time).thenComparing(Tx::id));
  Map<List<String>,ArrayDeque<Tx>> histories=new HashMap<>();List<Finding> out=new ArrayList<>();
  for(int i=0;i<sorted.size();){int end=i+1;while(end<sorted.size()&&sorted.get(end).time().equals(sorted.get(i).time()))end++;
   for(int j=i;j<end;j++){Tx t=sorted.get(j);var h=histories.computeIfAbsent(List.of(t.account(),t.currency()),k->new ArrayDeque<>());
    while(!h.isEmpty()&&h.peekFirst().time().isBefore(t.time().minus(Duration.ofDays(30))))h.removeFirst();
    double x=t.amount().doubleValue();
    if(t.amount().compareTo(threshold)>=0)add(out,t,"THRESHOLD",70,"Amount "+t.amount()+" >= "+threshold+" "+t.currency());
    if(h.size()>=10){double[] a=h.stream().mapToDouble(v->v.amount().doubleValue()).sorted().toArray();double mean=Arrays.stream(a).average().orElseThrow();double sd=Math.sqrt(Arrays.stream(a).map(v->(v-mean)*(v-mean)).average().orElseThrow());
     if(sd>0&&(x-mean)/sd>=3)add(out,t,"Z_SCORE",85,String.format(Locale.ROOT,"z=%.2f; mean=%.2f; sd=%.2f; n=%d",(x-mean)/sd,mean,sd,a.length));
     double q1=quantile(a,.25),q3=quantile(a,.75),iqr=q3-q1;if(iqr>0&&x>q3+1.5*iqr)add(out,t,"IQR",75,String.format(Locale.ROOT,"amount=%.2f; upper fence=%.2f; n=%d",x,q3+1.5*iqr,a.length));
     if(h.stream().noneMatch(v->v.country().equals(t.country())))add(out,t,"NEW_COUNTRY",65,"Country "+t.country()+" absent from "+h.size()+" prior records");
     if(h.stream().noneMatch(v->v.merchant().equals(t.merchant())))add(out,t,"NEW_MERCHANT",40,"Merchant absent from "+h.size()+" prior records");
    }
    long recent=h.stream().filter(v->!v.time().isBefore(t.time().minus(Duration.ofMinutes(10)))).count();if(recent>=5)add(out,t,"VELOCITY",80,recent+" prior transactions in 10 minutes");
    long repeats=h.stream().filter(v->!v.time().isBefore(t.time().minus(Duration.ofMinutes(5)))&&v.amount().compareTo(t.amount())==0&&v.merchant().equals(t.merchant())&&v.type().equals(t.type())).count();if(repeats>0)add(out,t,"REPEATED_PAYMENT",70,repeats+" matching prior payments in 5 minutes");
   }
   for(int j=i;j<end;j++){Tx t=sorted.get(j);var h=histories.get(List.of(t.account(),t.currency()));h.addLast(t);while(h.size()>200)h.removeFirst();}i=end;
  }return out;
 }
 private static void add(List<Finding> out,Tx t,String rule,int score,String explanation){out.add(new Finding(t.id(),rule,score,explanation));}
}
