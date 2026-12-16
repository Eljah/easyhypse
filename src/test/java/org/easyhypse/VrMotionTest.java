package org.easyhypse;

import org.easyhypse.game.VrMotion;
import org.junit.Test;
import static org.junit.Assert.*;

public class VrMotionTest {
 @Test public void rhythmicBobbingAndStop(){
  for(int fps:new int[]{45,72,90,120})for(float hz:new float[]{1.65f,2.2f,3.4f}){
   VrMotion motion=new VrMotion();
   float dt=1f/fps,speed=0;
   for(int i=0;i<fps*4;i++){
    float y=1.5f+.023f*(float)Math.sin(i*dt*hz*Math.PI*2);
    speed=motion.sample(y,dt);
   }
   assertTrue(fps+" fps "+hz+" Hz",speed>.2f&&speed<=.55f);
   for(int i=0;i<fps*.35;i++)speed=motion.sample(1.5f,dt);
   assertEquals(0,speed,0);
  }
 }
 @Test public void rejectNoiseSlowBendsAndOneDip(){
  for(float hz:new float[]{.45f,2.4f}){
   VrMotion motion=new VrMotion();
   for(int i=0;i<800;i++){
    float y=(hz<1?.08f:.004f)*(float)Math.sin(i*hz*Math.PI*2/90);
    assertEquals(0,motion.sample(y,1/90f),0);
   }
  }
  VrMotion motion=new VrMotion();
  for(int i=0;i<240;i++){
   float y=i<60?-.12f*(float)Math.sin(i*Math.PI/60):0;
   assertEquals(0,motion.sample(y,1/90f),0);
  }
 }
 @Test public void trackingGapStopsMotion(){
  VrMotion m=new VrMotion();float speed=0;
  for(int i=0;i<300;i++)speed=m.sample(.03f*(float)Math.sin(i*Math.PI/18),1/90f);
  assertTrue(speed>0);
  assertEquals(0,m.sample(.02f,.3f),0);
  assertEquals(0,m.sample(.42f,1/90f),0);
 }
 @Test public void headingAndVerticalFallback(){
  float h=(float)Math.sqrt(.5);
  assertEquals(0,VrMotion.heading(0,0,0,1,1),.001);
  assertEquals(Math.PI/2,VrMotion.heading(0,-h,0,h,0),.001);
  assertEquals(-Math.PI/2,VrMotion.heading(0,h,0,h,0),.001);
  assertEquals(.7,VrMotion.heading(h,0,0,h,.7f),.001);
 }
}
