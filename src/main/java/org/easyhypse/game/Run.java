package org.easyhypse.game;

/** Coordinates in DEM intervals east and south. Time in real seconds. */
public final class Run {
 public static final float M=10000f/528;
 public static final int[] X={41,41,30,14,11,33,56,53}, Z={31,25,17,34,55,67,60,35};
 public static final int POSITION=1, LINES=2, CAMERA=4;
 public int aids=1, next;
 public float x,z,yaw,time,walk;
 private boolean assisted;
 public Run(){reset();}
 public void reset(){
  x=X[0];z=Z[0];yaw=time=walk=0;next=1;assisted=aids!=0;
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
