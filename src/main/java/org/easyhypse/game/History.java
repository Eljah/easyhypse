package org.easyhypse.game;

public final class History {
 public static final int LIMIT=20;
 private final int[] times=new int[LIMIT], scores=new int[LIMIT];
 private int size;
 public int size(){return size;}
 public int time(int i){return times[i];}
 public int points(int i){return scores[i];}
 public void finish(Run run){
  if(!run.finished())return;
  if(size<LIMIT)size++;
  for(int i=size-1;i>0;i--){times[i]=times[i-1];scores[i]=scores[i-1];}
  times[0]=(int)run.time;scores[0]=run.points();
 }
 public void clear(){size=0;}
 public String encode(){
  StringBuilder b=new StringBuilder();
  for(int i=0;i<size;i++)b.append(times[i]).append(':').append(scores[i]).append('|');
  return b.toString();
 }
 public void load(String data){
  clear();
  for(String row:data.split("[|]")){
   if(size==LIMIT)break;
   String[] pair=row.split(":");
   if(pair.length!=2)continue;
   try{
    int t=Integer.parseInt(pair[0]),p=Integer.parseInt(pair[1]);
    if(t>=0&&(p==0||p==700)){times[size]=t;scores[size++]=p;}
   }catch(NumberFormatException ignored){}
  }
 }
}
