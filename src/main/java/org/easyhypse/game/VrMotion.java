package org.easyhypse.game;

/** Horizontal gaze and a local, cadence-based running-in-place detector.
 * Inputs are centre-eye positions in metres and elapsed time in seconds.
 * No position data is recorded or sent anywhere. */
public final class VrMotion {
 private float smooth,high,low,age,lastY,still,period,reference;
 private boolean initialized,rising;
 private int cycles;

 /** Clockwise angle from the controller index to geographic north on the course. */
 public static float northAngle(float bodyYaw,float gripHeading){
  return -bodyYaw-gripHeading;
 }
 public static float heading(float qx,float qy,float qz,float qw,float fallback){
  float x=-2*(qx*qz+qw*qy),z=1-2*(qx*qx+qy*qy);
  return x*x+z*z<.04f?fallback:(float)Math.atan2(x,z);
 }
 public void reset(){initialized=false;cycles=0;}
 public float sample(float y,float dt){
  if(!initialized||dt<=0||dt>.12f||Math.abs(y-lastY)>.12f){
   smooth=high=low=lastY=reference=y;age=still=period=0;
   cycles=0;initialized=true;rising=true;
   return 0;
  }
  lastY=y;age+=dt;still+=dt;
  smooth+=(y-smooth)*dt/(.021f+dt);
  if(Math.abs(smooth-reference)>.0035f){reference=smooth;still=0;}
  if(still>.21f||age>.73f){
   cycles=0;period=age=0;low=high=smooth;rising=true;
  }
  if(rising){
   low=Math.min(low,smooth);
   high=Math.max(high,smooth);
   if(high-smooth>=.008f){
    float swing=high-low;
    if(swing>=.016f&&swing<=.155f){
     if(cycles>0&&age>=.23f&&age<=.70f&&(period==0||Math.abs(age-period)<.15f)){
      period=period==0?age:.65f*period+.35f*age;
      cycles=Math.min(3,cycles+1);
     }else{cycles=1;period=0;}
     age=0;
    }else{cycles=0;period=0;}
    rising=false;low=smooth;
   }
  }else{
   low=Math.min(low,smooth);
   if(smooth-low>=.008f){rising=true;high=smooth;}
  }
  if(cycles<3||age>period*1.28f)return 0;
  return Math.min(.55f,.14f/period);
 }
}
