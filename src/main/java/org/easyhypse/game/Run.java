package org.easyhypse.game;

/** Coordinates in DEM intervals east and south. Time in real seconds. */
public final class Run {
 public static final float M=10000f/528;
 public final int[] X=new int[8], Z=new int[8];
 // Map origin relative to the centre crop of the 161-square DEM.
 public int east,south;
 private final java.util.Random random;
 private int round;
 public static final int LOOP=0,BUTTERFLY=1,ZIGZAG=2,PENALTY=30;
 public int layout,penalties,wrong;
 private int inside;
 public boolean duplicate(int i){return layout==BUTTERFLY&&(i==4||i==7);}
 public int physical(int i){return duplicate(i)?1:i;}
 public String number(int i){return layout==BUTTERFLY&&physical(i)==1?"1/4/7":""+i;}
 public boolean passed(int i){return next>(layout==BUTTERFLY&&i==1?7:i);}
 private void place(int i,int u,int v,double angle){
  X[i]=40+(int)Math.round(u*Math.cos(angle)-v*Math.sin(angle));
  Z[i]=40+(int)Math.round(u*Math.sin(angle)+v*Math.cos(angle));
 }

 private void generate(){
  int lastX=east,lastZ=south;
  do{
   east=random.nextInt(39)-30;
   south=11+random.nextInt(23);
  }while(round>0&&Math.abs(east-lastX)+Math.abs(south-lastZ)<12);
  layout=round++%3;
  // One control per angular sector. Monotone angles keep the legs from crossing.
  double angle=random.nextDouble()*Math.PI*2;
  int direction=random.nextBoolean()?1:-1;
  if(layout!=LOOP){
   // Two triangular wings share a physical control. The same stand is
   // punched three times, including the finish.
   int[][] legs=layout==BUTTERFLY?
    new int[][]{{0,28},{0,0},{-23,15},{-24,-14},{0,0},{23,-15},{23,15},{0,0}}:
    new int[][]{{-21,20},{-21,-19},{-7,-20},{-7,19},{7,20},{7,-19},{21,-20},{21,19}};
   for(int i=0;i<8;i++){
    int jitter=layout==BUTTERFLY&&physical(i)==1?0:2;
    place(i,direction*(legs[i][0]+random.nextInt(2*jitter+1)-jitter),
     legs[i][1]+random.nextInt(2*jitter+1)-jitter,angle);
   }
   return;
  }
  for(int i=0;i<X.length;i++){
   double a=angle+direction*i*Math.PI/4+random.nextDouble()*.26-.13;
   double radius=18+random.nextDouble()*14;
   X[i]=40+(int)Math.round(radius*Math.cos(a));
   Z[i]=40+(int)Math.round(radius*Math.sin(a));
  }
 }
 public static final int POSITION=1, LINES=2, CAMERA=4;
 public int aids=1, next;
 public float x,z,yaw,time,walk;
 private boolean assisted;
 public Run(){this(System.currentTimeMillis());}
 public Run(long seed){random=new java.util.Random(seed);reset();}
 public void reset(){
  generate();inside=penalties=wrong=0;
  x=X[0];z=Z[0];yaw=(float)Math.atan2(X[1]-x,z-Z[1]);time=walk=0;next=1;assisted=aids!=0;
 }
 public boolean finished(){return next==X.length;}
 public boolean eligible(){return !assisted&&aids==0;}
 public int points(){return eligible()?(next-1)*100:0;}
 public boolean canSubmit(){return finished()&&eligible();}
 public void toggle(int bit){
  if(finished())return;
  aids^=bit;
  assisted=true;
 }
 public void step(float seconds,float forward,float turn){
  if(finished())return;
  if(time==0&&forward==0&&turn==0)return;
  time+=seconds;
  float dt=Math.min(seconds,.12f);
  yaw+=turn*dt*1.85f;
  float d=forward*dt*12/M;
  x=limit(x+(float)Math.sin(yaw)*d);
  z=limit(z-(float)Math.cos(yaw)*d);
  walk+=Math.abs(d)*M;
  int zone=0;
  for(int i=1;i<X.length;i++){
   if(duplicate(i))continue;
   float dx=x-X[i],dz=z-Z[i];
   if((dx*dx+dz*dz)*M*M<=100){zone=i;break;}
  }
  if(zone!=0&&inside!=zone){
   if(physical(next)==zone)next++;
   else if(zone!=physical(next-1)){wrong=zone;penalties++;time+=PENALTY;}
  }
  inside=zone;
 }
 private float limit(float a){return Math.max(0,Math.min(80,a));}
}
