package org.easyhypse.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import static org.easyhypse.game.Run.*;

/** Shared renderer. All tracked poses are in metres, right handed, -Z forward.
 * Input: forward, turn, buttons, tracking bits, L/R grip poses (xyz, xyzw),
 * seconds, strafe, two eye poses followed by column-major projection matrices. */
public class Immersive extends Course {
 protected final float[] frameData=new float[66];
 private final Matrix4 view=new Matrix4(),body=new Matrix4(),model=new Matrix4(),pv=new Matrix4();
 private final Matrix4 hand=new Matrix4(),labelPlane=new Matrix4(),tmp=new Matrix4();
 private final Vector3 origin=new Vector3(),head=new Vector3(),point=new Vector3(),north=new Vector3();
 private final Quaternion q=new Quaternion();
 private float yaw,rotation,zoomFactor=1,held;
 private boolean anchored,turned;
 private int buttons;
 private static final float DEG=MathUtils.radiansToDegrees;
 private Matrix4 pose(Matrix4 m,int p){
  float[] a=frameData;
  return m.set(point.set(a[p],a[p+1],a[p+2]),q.set(a[p+3],a[p+4],a[p+5],a[p+6]));
 }
 public void recenter(){
  anchored=false;buttons=0;turned=false;held=0;
 }
 public void beginFrame(){
  float[] a=frameData;
  float dt=MathUtils.clamp(a[18],0,.12f);
  head.set((a[20]+a[43])*.5f,(a[21]+a[44])*.5f,(a[22]+a[45])*.5f);
  int now=(int)a[2],press=now&~buttons;buttons=now;
  if((press&1)!=0)aid(1);
  if((press&2)!=0){aid(2);rotation=0;zoomFactor=1;}
  if((press&4)!=0)aid(0);
  if((press&16)!=0)tool(0);
  if((press&32)!=0)tool(1);
  if((press&64)!=0)language();
  if((now&8)==0)held=0;
  else if(held<1){held+=dt;if(held>=1){restart();anchored=false;}}
  if(!anchored){
   origin.set(head);yaw=run.yaw;anchored=true;
   // Align initial gaze with the first leg, even if the user faces away from -Z.
   pose(tmp,20);yaw-=MathUtils.atan2(-tmp.val[Matrix4.M02],tmp.val[Matrix4.M22]);
  }
  float forward=Math.abs(a[0])>.15f?a[0]:0;
  float strafe=Math.abs(a[19])>.15f?a[19]:0;
  int old=run.next,before=run.penalties;
  if(external()){
   rotation+=a[1]*dt*80;
   zoomFactor=MathUtils.clamp(zoomFactor+dt*forward,.55f,1.7f);
   run.step(dt,0,0);
  }else{
   if(Math.abs(a[1])<.35f)turned=false;
   if(!turned&&Math.abs(a[1])>.72f){
    yaw+=Math.signum(a[1])*MathUtils.PI/6;turned=true;
   }
   run.yaw=yaw;
   float speed=Math.min(1,(float)Math.sqrt(forward*forward+strafe*strafe));
   if(speed>0)run.yaw+=MathUtils.atan2(strafe,forward);
   run.step(dt,speed*((now&128)!=0?.67f:.28f),0);
   run.yaw=yaw;
  }
  events(dt,old,before);
  float x=run.x+run.east,z=run.z+run.south;
  body.idt().translate(x*M,hill.height(x,z)+1.28f,z*M).rotate(Vector3.Y,-yaw*DEG)
    .translate(-origin.x,-origin.y,-origin.z);
  float k=.00055f*zoomFactor;
  model.idt().translate(origin.x,origin.y-.49f,origin.z-.86f)
    .rotate(Vector3.Y,rotation).scale(k,3*k,k).translate(-(run.east+40)*M,-70,-(run.south+40)*M);
 }
 private void shapes(Matrix4 m){
  s.setProjectionMatrix(m);s.begin(ShapeRenderer.ShapeType.Filled);
 }
 private void text(Matrix4 m){batch.setProjectionMatrix(m);batch.begin();}
 public void eye(int index){
  int p=20+23*index;
  pose(view,p).inv();
  System.arraycopy(frameData,p+7,pv.val,0,16);
  pv.mul(view);
  if(external()){
   cam.combined.set(pv).mul(model);
   cam.position.set((run.east+40)*M,250,(run.south+40)*M);
  }else{
   cam.combined.set(pv).mul(tmp.set(body).inv());
   cam.position.set(frameData[p],frameData[p+1],frameData[p+2]).mul(body);
  }
  Gdx.gl.glDepthMask(true);Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
  Gdx.gl.glDisable(GL20.GL_BLEND);
  hill.draw(cam,external()||(run.aids&LINES)!=0,marks);
  shapes(cam.combined);
  for(int i=1;i<8;i++)if(!run.duplicate(i)){
   float x=run.X[i]+run.east,z=run.Z[i]+run.south,h=hill.height(x,z);
   if(external())box(run.passed(i)?teal:orange,x*M,h,z*M,27,35,27);
   else flag(x*M,h,z*M,run.passed(i));
  }
  if(external()){
   float x=run.x+run.east,z=run.z+run.south;
   box(blue,x*M,hill.height(x,z),z*M,30,45,30);
  }
  s.end();
  if(!external())for(int i=1;i<8;i++)if(!run.duplicate(i)){
   float x=run.X[i]+run.east,z=run.Z[i]+run.south,y=hill.height(x,z);
   float d=cam.position.dst(x*M,y,z*M);
   if(d>125)continue;
   float k=MathUtils.clamp(.0012f*d,.004f,.035f);
   labelPlane.set(cam.combined).translate(x*M,y+1.38f+10*k,z*M)
     .rotate(Vector3.Y,MathUtils.atan2(cam.position.x-x*M,cam.position.z-z*M)*DEG).scale(k,k,k);
   shapes(labelPlane);rect(dark,-24,-12,48,24);s.end();
   text(labelPlane.translate(0,0,.3f));label(run.number(i),0,0,16,white);batch.end();
  }
  Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
  Gdx.gl.glEnable(GL20.GL_BLEND);Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
  if(external()){
   // Top of the paper is north, aligned with the model below.
   float k=80*M*.00055f*zoomFactor/400;
   hand.set(pv).translate(origin.x,origin.y-.11f,origin.z-.86f)
    .rotate(Vector3.Y,rotation).rotate(Vector3.X,-90).scale(k,k,k);
   paperMap(hand,true);
  }
  if(((int)frameData[3]&1)!=0){
   hand.set(pv).mul(pose(tmp,4)).rotate(Vector3.X,-55).translate(0,.148f,0).scale(.00064f,.00064f,.00064f);
   paperMap(hand,false);
  }
  if(compass&&((int)frameData[3]&2)!=0)dial();
  batch.setProjectionMatrix(ortho);
  Gdx.gl.glDepthMask(true);
 }
 private void paperMap(Matrix4 m,boolean floating){
  float l=left,b=bottom,d=side;
  left=bottom=-200;side=400;
  float alpha=paper.a;
  if(floating)paper.a=.38f;
  shapes(m);map();paper.a=alpha;
  if(!floating){
   rect(dark,-200,200,400,49);
   rect(warning>0?course:dark,-200,-250,400,50);
  }
  s.end();
  text(m);
  for(int i=1;i<8;i++)if(!run.duplicate(i)){
   label(run.number(i),mx(run.X[i])+(run.number(i).length()>1?30:18),my(run.Z[i])+16,16,run.passed(i)?teal:course);
  }
  label("N",-180,185,16,ink);label(tr("100 м","100 м","100 m"),-168,-178,12,ink);
  label(tr("Сечение 5 м","Адым 5 м","Interval 5 m"),-90,-178,13,ink);
  if(!floating){
   String target=run.finished()?tr("Финиш","Финиш","Finish"):tr("КП ","КП ","CP ")+run.next;
   label(target+"    "+pad((int)run.time/60)+":"+pad((int)run.time%60)+"    "+
    (run.eligible()?run.points()+tr(" очк."," очко"," pts"):tr("Тренировка","Күнегү","Training")),0,224,21,white);
   String hint=tr("A линии · B макет · X я · Y старт","A сызык · B макет · X мин · Y старт","A lines · B model · X me · Y reset");
   if(held>0)hint=tr("Новый старт","Яңа старт","New start");
   if(warning>0)hint=tr("Чужой КП +30 с","Ялгыш КП +30 с","Wrong CP +30 s");
   if(flash>0&&!run.finished()&&warning<=0)hint=tr("Взят КП ","КП алынды ","Reached CP ")+(run.next-1);
   label(hint,0,-225,18,mint);
  }
  batch.end();left=l;bottom=b;side=d;
 }
 private void dial(){
  pose(hand,11).rotate(Vector3.X,-55).translate(0,.074f,0);
  tmp.set(body).mul(hand);
  // Derive azimuth from the horizontal heading of the top edge.
  north.set(0,1,0).rot(tmp);
  float a=-MathUtils.atan2(north.x,-north.z);
  hand.mulLeft(pv).scale(.00072f,.00072f,.00072f);
  shapes(hand);s.setColor(dark);s.circle(0,0,76,48);ring(mint,0,0,72,2);
  for(int i=0;i<32;i++){
   float u=a+i*MathUtils.PI2/32,x=MathUtils.sin(u),y=MathUtils.cos(u);
   s.rectLine(x*64,y*64,x*69,y*69,i%4==0?3:1);
  }
  float x=MathUtils.sin(a),y=MathUtils.cos(a);
  s.setColor(orange);s.triangle(x*51,y*51,-8*y,8*x,8*y,-8*x);
  s.setColor(white);s.triangle(-x*51,-y*51,-8*y,8*x,8*y,-8*x);s.end();
  text(hand);label("N",x*59,y*59,15,white);
  label(((Math.round(-a*DEG)%360+360)%360)+"°",0,-89,21,white);batch.end();
 }
}
