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
 private static final float PAPER_SCALE=.00072f,DIAL_LIFT=.04f;
 private final Matrix4 paperPose=new Matrix4();
 private final Vector3 localEye=new Vector3();
 private final Matrix4 hand=new Matrix4(),labelPlane=new Matrix4(),tmp=new Matrix4();
 private final Vector3 origin=new Vector3(),head=new Vector3(),point=new Vector3(),table=new Vector3();
 private final Quaternion q=new Quaternion();
 private float yaw,rotation,zoomFactor=1,held,tableDrop=.80f,tableEye;
 private boolean anchored,turned;
 private final VrMotion motion=new VrMotion();
 private boolean steps=true,help,mini,exiting,jogging;
 private float exitHeld,look,tableYaw,notice,gripHeading;
 private int buttons;
 private static final int RIGHT_CLICK=256,GUIDE=512;
 protected void exitVR(){Gdx.app.exit();}
 private void locateModel(){
  tableYaw=look*DEG;
  // Local tracking has no floor. Anchor at half stand height for 1.49 m eyes.
  tableEye=head.y;
  table.set(head).add(1.05f*MathUtils.sin(look),-tableDrop,-1.05f*MathUtils.cos(look));
  rotation=0;zoomFactor=1;
 }
 private String mode(){
  return mini?tr("Макет","Макет","Model"):external()?tr("За спиной","Арттан","Chase"):tr("От глаз","Үз күземнән","First person");
 }
 private static final float DEG=MathUtils.radiansToDegrees;
 private Matrix4 pose(Matrix4 m,int p){
  float[] a=frameData;
  return m.set(point.set(a[p],a[p+1],a[p+2]),q.set(a[p+3],a[p+4],a[p+5],a[p+6]));
 }
 public void recenter(){
  bearing.visible=false;
  anchored=false;buttons=0;turned=false;held=exitHeld=0;
  mini=help=exiting=jogging=false;notice=4;motion.reset();
 }
 public void beginFrame(){
  float[] a=frameData;
  float dt=MathUtils.clamp(a[18],0,.12f);
  head.set((a[20]+a[43])*.5f,(a[21]+a[44])*.5f,(a[22]+a[45])*.5f);
  boolean active=((int)a[3]&4)==0;
  look=VrMotion.heading(a[23],a[24],a[25],a[26],look);
  // Resolve the right grip once for both eyes. Keep the last azimuth
  // while the forward axis is too close to vertical to define one.
  if(((int)a[3]&2)!=0)
   gripHeading=VrMotion.heading(a[14],a[15],a[16],a[17],gripHeading);
  int now=active?(int)a[2]:0,press=now&~buttons;
  notice-=dt;
  if(!active){exitHeld=held=0;buttons=0;motion.reset();}
  if((press&1)!=0)aid(1);
  if((press&2)!=0&&!run.finished()){
   help=false;
   if(!external()){aid(2);mini=false;}
   else if(!mini){mini=true;locateModel();}
   else{mini=false;aid(2);}
   notice=2;motion.reset();
  }
  if((press&4)!=0)aid(0);
  if((press&16)!=0)tool(0);
  if((press&32)!=0)tool(1);
  if((press&64)!=0)language();
  if((press&GUIDE)!=0){help=!help;motion.reset();}
  if((now&RIGHT_CLICK)!=0){
   exitHeld+=dt;
   if(exitHeld>=2&&!exiting){exiting=true;exitVR();}
  }else{
   if((buttons&RIGHT_CLICK)!=0&&exitHeld<.65f){steps=!steps;notice=2;motion.reset();}
   exitHeld=0;
  }
  buttons=now;
  if((now&8)==0)held=0;
  else if(held<1){held+=dt;if(held>=1){
   restart();anchored=false;help=false;notice=2;motion.reset();
   if(mini)locateModel();
  }}
  if(!anchored){origin.set(head);yaw=run.yaw-look;anchored=true;}
  if(!external())mini=false;
  float forward=Math.abs(a[0])>.15f?a[0]:0;
  float strafe=Math.abs(a[19])>.15f?a[19]:0;
  int old=run.next,before=run.penalties;
  jogging=false;
  if(mini||!active||held>0||exitHeld>0){
   if(mini&&active){
    if(Math.abs(a[1])>.15f)rotation+=a[1]*dt*80;
    if(Math.abs(strafe)>Math.abs(forward)){
     tableDrop=MathUtils.clamp(tableDrop-strafe*dt*.42f,.25f,1.12f);
     table.y=tableEye-tableDrop;
    }else zoomFactor=MathUtils.clamp(zoomFactor+dt*forward,.55f,1.7f);
   }
   motion.reset();run.step(dt,0,0);
  }else{
   if(Math.abs(a[1])<.35f)turned=false;
   if(!turned&&Math.abs(a[1])>.72f){
    yaw+=Math.signum(a[1])*MathUtils.PI/6;turned=true;
   }
   float speed=Math.min(1,(float)Math.sqrt(forward*forward+strafe*strafe));
   run.yaw=yaw+look;
   if(speed>0){
    motion.reset();run.yaw+=MathUtils.atan2(strafe,forward);
    speed*=((now&128)!=0?.67f:.28f);
   }else if(steps&&!run.finished()){
    speed=motion.sample(head.y,a[18]);jogging=speed>0;
   }
   run.step(dt,speed,0);
   run.yaw=yaw+look;
  }
  events(dt,old,before);
  bearing.visible=false;
  if(((int)a[3]&1)!=0){
   instrumentPose(paperPose.idt(),4,.093f);
   if(active&&compass&&!help&&((int)a[3]&2)!=0&&!run.finished()){
    tmp.set(paperPose).inv();
    localEye.set(head).mul(tmp);
    point.set(a[11],a[12]+DIAL_LIFT,a[13]).mul(tmp);
    bearing.project(run,localEye.x,localEye.y,localEye.z,point.x,point.y,point.z,400*PAPER_SCALE);
   }
  }
  float x=run.x+run.east,z=run.z+run.south;
  float cx=x*M,cz=z*M,cy=hill.height(x,z)+1.28f;
  if(external()&&!mini){
   cx-=4.3f*MathUtils.sin(run.yaw);cz+=4.3f*MathUtils.cos(run.yaw);
   cy=Math.max(cy+.92f,hill.height(cx/M,cz/M)+1.5f);
  }
  body.idt().translate(cx,cy,cz).rotate(Vector3.Y,-yaw*DEG)
    .translate(-origin.x,-origin.y,-origin.z);
  float k=.00055f*zoomFactor;
  model.idt().translate(table.x,table.y-.38f,table.z)
    .rotate(Vector3.Y,rotation-tableYaw).scale(k,3*k,k).translate(-(run.east+40)*M,-70,-(run.south+40)*M);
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
  if(mini){
   cam.combined.set(pv).mul(model);
   cam.position.set((run.east+40)*M,250,(run.south+40)*M);
  }else{
   cam.combined.set(pv).mul(tmp.set(body).inv());
   cam.position.set(frameData[p],frameData[p+1],frameData[p+2]).mul(body);
  }
  Gdx.gl.glDepthMask(true);Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
  Gdx.gl.glDisable(GL20.GL_BLEND);
  hill.draw(cam,mini||(run.aids&LINES)!=0,marks,!mini);
  shapes(cam.combined);
  for(int i=1;i<8;i++)if(!run.duplicate(i)){
   float x=run.X[i]+run.east,z=run.Z[i]+run.south,h=hill.height(x,z);
   if(mini)box(run.passed(i)?teal:orange,x*M,h,z*M,27,35,27);
   else flag(x*M,h,z*M,run.passed(i));
  }
  if(mini){
   float x=run.x+run.east,z=run.z+run.south;
   float h=hill.height(x,z);
   box(blue,x*M,h,z*M,32,25,32);
   box(orange,x*M,h+28,z*M,19,9,19);
   box(dark,x*M+20*MathUtils.sin(run.yaw),h+30,z*M-20*MathUtils.cos(run.yaw),13,5,13);
  }else if(external()){
   float x=run.x+run.east,z=run.z+run.south;
   runner(x*M,hill.height(x,z),z*M);
  }
  s.end();
  if(!mini)for(int i=1;i<8;i++)if(!run.duplicate(i)){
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
  if(mini){
   // Top of the paper is north, aligned with the model below.
   float k=80*M*.00055f*zoomFactor/400;
   hand.set(pv).translate(table.x,table.y,table.z)
    .rotate(Vector3.Y,rotation-tableYaw).rotate(Vector3.X,-90).scale(k,k,k);
   paperMap(hand,true);
  }
  if(((int)frameData[3]&1)!=0){
   hand.set(pv).mul(paperPose).scale(PAPER_SCALE,PAPER_SCALE,PAPER_SCALE);
   if(help)guideCard();else paperMap(hand,false);
  }
  if(compass&&!bearing.visible&&((int)frameData[3]&2)!=0)dial();
  if(notice>0||exitHeld>.2f||held>.15f||warning>0){
   float k=.0011f;
   hand.set(pv).translate(head).rotate(Vector3.Y,-look*DEG).translate(0,.28f,-1.1f).scale(k,k,k);
   shapes(hand);rect(warning>0?course:dark,-223,-24,446,48);s.end();
   text(hand);
   String line=mode()+" · "+stepName();

   if(warning>0)line=tr("Чужой КП +30 с","Ялгыш КП +30 с","Wrong CP +30 s");
   if(held>.15f)line=tr("Новый старт","Яңа старт","New start");
   if(exitHeld>.2f)line=tr("Выход из VR","VRдан чыгу","Exit VR")+"  "+(int)(Math.min(2,exitHeld)*50)+"%";
   label(line,0,0,19,mint);batch.end();
  }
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
   if(bearing.visible)plotBearing();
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
   if(bearing.visible)label(target+"    "+bearingText(),0,224,26,mint);
   else label(target+"    "+pad((int)run.time/60)+":"+pad((int)run.time%60)+"    "+
    (run.eligible()?run.points()+tr(" очк."," очко"," pts"):tr("Тренировка","Күнегү","Training")),0,224,21,white);
   String hint=tr("Левый курок · управление","Сул курок · идарә","Left trigger · controls");
   if(jogging)hint=tr("Бег на месте","Урында йөгерү","Running in place");
   if(held>0)hint=tr("Новый старт","Яңа старт","New start");
   if(warning>0)hint=tr("Чужой КП +30 с","Ялгыш КП +30 с","Wrong CP +30 s");
   if(flash>0&&!run.finished()&&warning<=0)hint=tr("Взят КП ","КП алынды ","Reached CP ")+(run.next-1);
   label(hint,0,-225,18,mint);
   batch.end();
   shapes(m);rect(dark,-200,-315,400,66);s.end();
   text(m);
   label("B · "+mode()+"   X · "+tr("Я","Мин","Me")+on((run.aids&POSITION)!=0)+"   A · "+tr("Линии","Сызык","Lines")+on((run.aids&LINES)!=0),0,-266,15,white);
   label(tr("Левый стик вперёд · Y 1 с старт","Сул стик алга · Y 1 с старт","Left stick forward · Y 1s reset"),0,-294,17,mint);
  }
  batch.end();left=l;bottom=b;side=d;
 }
 // Grip positions anchor the instruments. Face the midpoint of both eyes,
 // using gravity as up so the Touch grip axes can never turn text upside down.
 private void instrumentPose(Matrix4 m,int i,float lift){
  float x=frameData[i],y=frameData[i+1]+lift,z=frameData[i+2];
  float dx=head.x-x,dy=head.y-y,dz=head.z-z;
  float horizontal=(float)Math.sqrt(dx*dx+dz*dz);
  m.translate(x,y,z).rotate(Vector3.Y,horizontal<.04f?-look*DEG:MathUtils.atan2(dx,dz)*DEG)
    .rotate(Vector3.X,-MathUtils.atan2(dy,horizontal)*DEG);
 }
 private String on(boolean yes){return yes?" +":" −";}
 private String stepName(){return tr("Бег на месте","Урында йөгерү","Run in place")+on(steps);}
 private void guideCard(){
  shapes(hand);rect(dark,-222,-286,444,572);rect(teal,-222,236,444,50);
  for(int i=0;i<13;i+=2)rect(nav,-218,196-i*36,436,34);
  s.end();text(hand);
  label(tr("Управление","Идарә","Controls")+" · "+mode(),0,260,19,white);
  row(0,"L",tr("Стик вперёд · движение","Стик алга · хәрәкәт","Stick forward · move"));
  row(1,"R",tr("Стик вбок · поворот","Стик янга · борылу","Stick sideways · turn"));
  row(2,"A",tr("Изогипсы","Горизонтальләр","Contours")+on((run.aids&LINES)!=0));
  row(3,"B",tr("От глаз > за спиной > макет","Күздән > арттан > макет","First > chase > model"));
  row(4,"X",tr("Позиция","Урын","Position")+on((run.aids&POSITION)!=0));
  row(5,"Y",tr("1 с · новая дистанция","1 с · яңа юл","1s · new course"));
  row(6,"L",tr("Захват · штрихи","Кысу · штрихлар","Grip · ticks")+on(marks));
  row(7,"R",tr("Захват · компас","Кысу · компас","Grip · compass")+on(compass));
  row(8,"R",tr("Курок · ускорение","Курок · тизләнү","Trigger · sprint"));
  row(9,"L",tr("Нажать стик · язык","Стикка бас · тел","Click stick · language"));
  row(10,"R",tr("Нажать · ","Бас · ","Click · ")+stepName());
  row(11,"R",tr("Держать стик 2 с · выход","Стикка 2 с бас · чыгу","Hold stick 2s · exit VR"));
  row(12,"L",tr("Курок · вернуть карту","Курок · карта","Trigger · return to map"));
  label(tr("Компас на карту · азимут","Компасны картага куй · азимут","Compass over map · bearing"),0,-234,15,white);
  label(tr("L масштаб / высота · R поворот","L зурлык / биеклек · R бору","L zoom / height · R rotate"),0,-258,18,mint);
  batch.end();
 }
 private void row(int i,String key,String action){
  label(key,-187,213-i*36,19,mint);label(action,18,213-i*36,18,white);
 }
 private void dial(){
  // Level compass at the grip. Local +Y on the dial follows grip forward.
  // Body yaw maps tracking space to the course, including snap turns.
  hand.set(pv).translate(frameData[11],frameData[12]+DIAL_LIFT,frameData[13])
    .rotate(Vector3.Y,-gripHeading*DEG).rotate(Vector3.X,-90).scale(.00098f,.00098f,.00098f);
  float a=VrMotion.northAngle(yaw,gripHeading);
  shapes(hand);s.setColor(dark);s.circle(0,0,76,48);ring(mint,0,0,72,2);
  for(int i=0;i<32;i++){
   float u=a+i*MathUtils.PI2/32,x=MathUtils.sin(u),y=MathUtils.cos(u);
   s.rectLine(x*64,y*64,x*69,y*69,i%4==0?3:1);
  }
  // Fixed index at the leading edge of the housing.
  s.setColor(mint);s.triangle(0,70,-7,83,7,83);
  float x=MathUtils.sin(a),y=MathUtils.cos(a);
  s.setColor(orange);s.triangle(x*51,y*51,-8*y,8*x,8*y,-8*x);
  s.setColor(white);s.triangle(-x*51,-y*51,-8*y,8*x,8*y,-8*x);s.end();
  text(hand);label("N",x*59,y*59,15,white);
  batch.end();
  // Only the numeric readout faces the reader, below the physical dial.
  instrumentPose(hand.set(pv),11,DIAL_LIFT);hand.scale(.00084f,.00084f,.00084f);hand.translate(0,-120,0);
  shapes(hand);rect(dark,-38,-16,76,32);s.end();
  text(hand);label(((Math.round(-a*DEG)%360+360)%360)+"°",0,0,21,white);batch.end();
 }
}
