package org.easyhypse.game;

/** Coordinates in DEM intervals east and south. Time in real seconds. */
public final class Run {
 public static final float M=10000f/528;
 public final int[] X=new int[8], Z=new int[8];
 // Map origin relative to the centre crop of the 161-square DEM.
 public int east,south;
 private final java.util.Random random;
 private int round;
 private void generate(){
  int lastX=east,lastZ=south;
  do{
   east=random.nextInt(39)-30;
   south=11+random.nextInt(23);
  }while(round>0&&Math.abs(east-lastX)+Math.abs(south-lastZ)<12);
  round++;
  // One control per angular sector. Monotone angles keep the legs from crossing.
  double angle=random.nextDouble()*Math.PI*2;
  int direction=random.nextBoolean()?1:-1;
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
  generate();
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
  float dx=x-X[next],dz=z-Z[next];
  if((dx*dx+dz*dz)*M*M<=100)next++;
 }
 private float limit(float a){return Math.max(0,Math.min(80,a));}
}
