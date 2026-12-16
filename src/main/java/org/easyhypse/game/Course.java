package org.easyhypse.game;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.*;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import static com.badlogic.gdx.Input.Keys.*;
import static org.easyhypse.game.Run.*;
import static org.easyhypse.game.Run.M;


import static org.easyhypse.game.Run.CAMERA;

public class Course extends ApplicationAdapter {
 private final Run run=new Run();
 private final int[] X=run.X,Z=run.Z;
 private Hill hill;
 protected int lang;
 private Preferences preferences;
 private String tr(String ru,String tt,String en){return lang==0?ru:lang==1?tt:en;}
 private void language(){
  lang=(lang+1)%3;
  preferences.putInteger("language",lang).flush();
  title(tr("Верхний Услон","Югары Ослан","Upper Uslon"));
 }
 protected void title(String area){Gdx.graphics.setTitle("Easyhypse · "+area);}
 private boolean web(){return Gdx.app.getType()==Application.ApplicationType.WebGL;}

 private ShapeRenderer s;
 private SpriteBatch batch;
 private BitmapFont font;
 private final GlyphLayout glyph=new GlyphLayout();
 private final PerspectiveCamera cam=new PerspectiveCamera();
 private final Matrix4 ortho=new Matrix4();
 private final Color dark=c("122c31"),paper=c("fffbeb"),ink=c("253635"),mud=c("bc7740"),bold=c("934c21"),
  course=c("b21673"),white=c("ffffff"),teal=c("087b70"),mint=c("a4ead3"),orange=c("ff5925"),nav=c("25454a"),
  sky=c("58ade0"),mist=c("d6edeb"),blue=c("00759a"),glass=c("142f36ca");
 private float W,H,scale,bar,left,bottom,side,vw,vh,vy,zoom=14,pitch=0,orbit,flash;
 private boolean tall;
 private int stick=-1,look=-1;
 private float ox,oy,move,turn,lx,ly;
 private static Color c(String hex){return Color.valueOf(hex);}
 public void create(){
  preferences=Gdx.app.getPreferences("easyhypse");
  lang=preferences.getInteger("language",0);
  title(tr("Верхний Услон","Югары Ослан","Upper Uslon"));
  hill=new Hill();hill.select(run);s=new ShapeRenderer(60000);batch=new SpriteBatch();
  font=new BitmapFont(Gdx.files.internal("ui.fnt"));
  font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
  font.setUseIntegerPositions(false);
  Gdx.input.setInputProcessor(new InputAdapter(){
   public boolean keyDown(int k){
    if(k==L)language();
    if(k==R)restart();
    if(k>=NUM_1&&k<=NUM_3)aid(k-NUM_1);
    return false;
   }
   public boolean scrolled(float x,float y){change(y*5);return true;}
   public boolean touchDown(int x,int y,int p,int b){
    float a=x/scale,f=H-y/scale;
    if(f>H-bar&&a<150){language();return true;}
    if(f<bar){int i=(int)(a*4/W);if(i<3)aid(i);else restart();return true;}
    if(f<vy||f>vy+vh||a>vw)return false;
    if(external()&&a>vw-54&&f>vy+vh-138){change(f>vy+vh-90?-8:8);return true;}
    if(a<vw*.42f||a<104||b==Input.Buttons.RIGHT){
     stick=p;ox=a;oy=f;
     if(Vector2.dst(a,f,66,vy+68)<54){ox=66;oy=vy+68;}
     drag(a,f,p);
    }else{look=p;lx=a;ly=f;}
    return true;
   }
   void drag(float a,float f,int p){
    if(p==stick){move=MathUtils.clamp((f-oy)/32,-1,1);turn=MathUtils.clamp((a-ox)/42,-1,1);}
    if(p==look){
     
     if(external())orbit+=(a-lx)*.007f;else run.yaw+=(a-lx)*.007f;pitch=MathUtils.clamp(pitch+(f-ly)*.005f,-.7f,.7f);
     lx=a;ly=f;
    }
   }
   public boolean touchDragged(int x,int y,int p){drag(x/scale,H-y/scale,p);return true;}
   public boolean touchUp(int x,int y,int p,int b){release(p);return true;}
   public boolean touchCancelled(int x,int y,int p,int b){release(p);return true;}
  });
 }
 private void release(int p){if(stick==p){stick=-1;turn=move=0;}if(look==p)look=-1;}
 public void pause(){release(stick);release(look);}
 void aid(int i){run.toggle(1<<i);pitch=orbit=0;}
 void restart(){run.reset();hill.select(run);pitch=orbit=flash=0;pause();}
 boolean external(){return (run.aids&CAMERA)!=0;}
 void change(float d){if(external())zoom=MathUtils.clamp(zoom+d,5,185);}
 public void resize(int width,int height){
  scale=Math.max(.5f,Math.min(width,height)/(width<height?390f:710f));
  if(width>=height)scale=Math.min(scale,width/920f);
  W=width/scale;H=height/scale;bar=60;tall=H>W;
  side=tall?Math.min(W-20,(H-2*bar)*.54f):Math.min(W*.48f-20,H-2*bar-20);
  left=tall?(W-side)/2:W-side-10;
  bottom=tall?bar+10:(H-side)/2;
  vw=tall?W:2*left+side-W-10;vy=tall?bottom+side+10:bar;vh=H-bar-vy;
  ortho.setToOrtho2D(0,0,W,H);batch.setProjectionMatrix(ortho);
 }
 private int key(int a,int b){return Gdx.input.isKeyPressed(a)||Gdx.input.isKeyPressed(b)?1:0;}
 public void render(){
  float dt=Gdx.graphics.getDeltaTime();
  int old=run.next;
  run.step(dt,MathUtils.clamp(move+key(UP,Input.Keys.W)-key(DOWN,S),-1,1),MathUtils.clamp(turn+key(RIGHT,D)-key(LEFT,A),-1,1));
  change((key(MINUS,Q)-key(EQUALS,E))*dt*60);
  if(old!=run.next)flash=1.8f;else flash-=dt;
  Gdx.gl.glClearColor(.08f,.18f,.2f,1);
  Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
  paint();s.rect(0,vy,vw,vh,mist,mist,sky,sky);
  HdpiUtils.glScissor(0,Math.round(vy*scale),Math.round(vw*scale),Math.round(vh*scale));
  Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
  skyline();
  s.end();
  Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
  world();
  paint();map();hud();s.end();
  batch.begin();labels();batch.end();
 }
 void paint(){
  Gdx.gl.glEnable(GL20.GL_BLEND);Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA,GL20.GL_ONE_MINUS_SRC_ALPHA);
  s.setProjectionMatrix(ortho);s.begin(ShapeRenderer.ShapeType.Filled);
 }
 void skyline(){
  float az=(run.yaw+orbit)/MathUtils.PI2;
  for(int i=0;i<20;i++){
   float x=(i*.05f-az+.05f)%1;
   if(x<-.5f)x++;if(x>.5f)x--;
   float cx=vw*(.5f+x*5),cy=vy+vh*(.66f+.09f*MathUtils.sin(i*7)+.12f*MathUtils.cos(i*3));
   if(cx< -vw*.2f||cx>vw*1.2f)continue;
   if(i==0){
    s.setColor(c("fff6d2"));s.circle(cx,cy,Math.min(vw,vh)*.057f,48);
   }else{
    s.setColor(c("ffffff9a"));
    float a=vw*(.058f+.017f*(i%3));
    s.ellipse(cx-a,cy-a*.12f,2*a,a*.24f,32);
    s.ellipse(cx-a*.56f,cy-a*.09f,a*.95f,a*.38f,32);
   }
  }
  s.setColor(c("a6c8d1"));
  for(int i=0;i<100;i++){
   float a=i/100f, b=a+.01f;
   float ya=vy+vh*(.458f-pitch*.65f+.018f*MathUtils.sin((a/5+az)*69.115f)+.006f*MathUtils.sin((a/5+az)*245.044f));
   float yb=vy+vh*(.458f-pitch*.65f+.018f*MathUtils.sin((b/5+az)*69.115f)+.006f*MathUtils.sin((b/5+az)*245.044f));
   s.triangle(a*vw,vy,a*vw,ya,b*vw,yb);s.triangle(a*vw,vy,b*vw,vy,b*vw,yb);
  }
 }
 void world(){
  HdpiUtils.glViewport(0,Math.round(vy*scale),Math.round(vw*scale),Math.round(vh*scale));
  float x=(run.x+run.east)*M,z=(run.z+run.south)*M,y=hill.height(x/M,z/M);
  float dx=MathUtils.sin(run.yaw+orbit),dz=-MathUtils.cos(run.yaw+orbit);
  cam.viewportWidth=vw;cam.viewportHeight=vh;cam.fieldOfView=63;cam.near=.09f;cam.far=5000;
  cam.up.set(0,1,0);
  if(external()){
   float a=.51f-pitch*.6f,back=zoom*MathUtils.cos(a);
   cam.position.set(x-dx*back,y+1+zoom*MathUtils.sin(a),z-dz*back);
   cam.position.y=Math.max(cam.position.y,hill.height(cam.position.x/M,cam.position.z/M)+2);
   cam.lookAt(x,y+1,z);
  }else{
   cam.position.set(x,y+1.78f,z);
   cam.direction.set(dx,pitch-.07f,dz).nor();cam.normalizeUp();
  }
  cam.update();
  Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
  hill.draw(cam,(run.aids&LINES)!=0);
  s.setProjectionMatrix(cam.combined);s.begin(ShapeRenderer.ShapeType.Filled);
  for(int i=1;i<X.length;i++)flag((X[i]+run.east)*M,hill.height(X[i]+run.east,Z[i]+run.south),(Z[i]+run.south)*M,i<run.next);
  if(external())runner(x,y,z);
  s.end();Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
  HdpiUtils.glViewport(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
 }
 void box(Color col,float x,float y,float z,float w,float h,float d){
  s.setColor(col);s.box(x-w/2,y,z+d/2,w,h,d);
 }
 void flag(float x,float y,float z,boolean done){
  box(dark,x,y-.5f,z,.13f,4.3f,.13f);
  box(white,x,y+1,z,2.6f,2.6f,2.6f);
  Color col=done?teal:orange;
  for(int i=0;i<16;i++){
   float w=2.62f*(i+1)/16;
   box(col,x,y+1+i*.1625f,z,2.62f,.164f,w);
   box(col,x,y+1+i*.1625f,z,w,.164f,2.62f);
  }
  box(dark,x,y+3.6f,z,2.7f,.08f,2.7f);
 }
 void runner(float x,float y,float z){
  float a=MathUtils.sin(run.walk*2.6f)*.25f;
  for(int i=-1;i<=1;i+=2){
   box(dark,x+i*.16f,y,z+i*a,.23f,.86f,.26f);
   box(white,x+i*.38f,y+.89f,z-i*a,.16f,.55f,.2f);
  }
  box(orange,x,y+.8f,z,.62f,.73f,.48f);
  box(c("ebae78"),x,y+1.53f,z,.37f,.36f,.38f);
  box(dark,x,y+1.81f,z,.46f,.16f,.45f);
  box(dark,x+.22f*MathUtils.sin(run.yaw),y+1.8f,z-.22f*MathUtils.cos(run.yaw),.29f,.06f,.29f);
 }
 void rect(Color col,float x,float y,float w,float h){s.setColor(col);s.rect(x,y,w,h);}
 void ring(Color color,float x,float y,float r,float width){
  s.setColor(color);
  for(int i=0;i<48;i++){
   float a=i*MathUtils.PI2/48,b=(i+1)*MathUtils.PI2/48;
   s.rectLine(x+r*MathUtils.cos(a),y+r*MathUtils.sin(a),x+r*MathUtils.cos(b),y+r*MathUtils.sin(b),width);
  }
 }
 float mx(float x){return left+x*side/80;}
 float my(float z){return bottom+side-z*side/80;}
 void pointer(Color color,float x,float y,float angle,float radius){
  s.setColor(color);
  float a=MathUtils.sin(angle)*radius,b=MathUtils.cos(angle)*radius;
  s.triangle(x+a,y+b,x-a*.7f-b*.63f,y-b*.7f+a*.63f,x-a*.7f+b*.63f,y-b*.7f-a*.63f);
 }
 void map(){
  rect(paper,left,bottom,side,side);
  FloatArray l=hill.lines;
  for(int i=0;i<l.size;i+=5){
   boolean index=l.get(i+4)%25==0;
   s.setColor(index?bold:mud);
   s.rectLine(mx(l.get(i)),my(l.get(i+1)),mx(l.get(i+2)),my(l.get(i+3)),index?1.65f:.83f);
  }
  float r=side*.023f;
  for(int i=0;i<X.length;i++){
   Color col=i>0&&i<run.next?teal:course;
   float x=mx(X[i]),y=my(Z[i]);
   if(i>0){
    float px=mx(X[i-1]),py=my(Z[i-1]),t=r/Vector2.dst(x,y,px,py);
    s.setColor(course);s.rectLine(x+(px-x)*t,y+(py-y)*t,px+(x-px)*t,py+(y-py)*t,2);
    ring(col,x,y,r,2.6f);
    if(i==X.length-1)ring(col,x,y,r*.72f,1.8f);
    if(i<run.next){s.setColor(col);s.circle(x,y,3);}
    s.setColor(paper);s.circle(x+r+9,y+r+7,11);
   }else{
    s.setColor(course);
    for(int k=0;k<3;k++){
     float a=k*MathUtils.PI2/3+MathUtils.atan2(X[1]-X[0],Z[0]-Z[1]),b=a+MathUtils.PI2/3;
     s.rectLine(x+r*MathUtils.sin(a),y+r*MathUtils.cos(a),x+r*MathUtils.sin(b),y+r*MathUtils.cos(b),2.5f);
    }
   }
  }
  if((run.aids&POSITION)!=0){
   float x=mx(run.x),y=my(run.z);
   pointer(white,x,y,run.yaw,12);pointer(blue,x,y,run.yaw,9);
  }
  rect(paper,left+4,bottom+side-60,31,56);
  pointer(ink,left+20,bottom+side-36,0,11);
  rect(ink,left+19,bottom+side-55,2,20);
  rect(paper,left+4,bottom+3,150,30);
  rect(ink,left+12,bottom+10,side*100/(80*M),3);
 }
 String[][] buttons={{"Позиция","Изогипсы","Камера","Заново"},{"Урыным","Горизонталь","Камера","Яңадан"},{"Position","Contours","Camera","New round"}};
 void hud(){
  rect(dark,0,H-bar,W,bar);rect(dark,0,0,W,bar);
  for(int i=0;i<4;i++){
   boolean active=(run.aids&(1<<i))!=0;
   rect(active?mint:nav,i*W/4+3,7,W/4-6,46);
  }
  float t=H-30;
  rect(white,13,t-12,24,24);s.setColor(orange);s.triangle(13,t-12,37,t-12,37,t+12);
  rect(glass,12,vy+vh-44,140,32);
  rect(glass,vw-99,vy+vh-44,87,32);
  float x=stick<0?66:ox,y=stick<0?vy+68:oy;
  s.setColor(glass);s.circle(x,y,48,52);
  ring(white,x,y,44,1.3f);
  for(int i=0;i<4;i++)pointer(white,x+MathUtils.sin(i*MathUtils.HALF_PI)*34,y+MathUtils.cos(i*MathUtils.HALF_PI)*34,i*MathUtils.HALF_PI,6);
  s.setColor(mint);s.circle(x+turn*24,y+move*24,15,28);
  if(external()){rect(glass,vw-53,vy+vh-90,41,40);rect(glass,vw-53,vy+vh-135,41,40);}
  if(run.finished()||flash>0)rect(dark,vw/2-117,vy+vh*.6f-23,234,46);
  if(run.time==0)rect(glass,vw-216,vy+14,208,65);
 }
 void label(String value,float x,float y,float size,Color color){
  font.getData().setScale(size/36);font.setColor(color);
  glyph.setText(font,value);font.draw(batch,glyph,x-glyph.width/2,y+glyph.height/2);
 }
 String pad(int x){return x<10?"0"+x:""+x;}
 void labels(){
  float t=H-30;
  label("EASYHYPSE",tall?90:96,t+9,tall?14:16,white);
  label(tr("RU   /   TT   EN","TT   /   EN   RU","EN   /   RU   TT"),tall?90:96,t-11,12,mint);
  if(!tall&&!web())label(tr("ВЕРХНИЙ УСЛОН","ЮГАРЫ ОСЛАН","UPPER USLON"),W*.34f,t,15,mint);
  label(run.eligible()?run.points()+tr(" очков"," очко"," pts"):run.aids==0?tr("Нажми заново","Яңадан башла","Restart now"):tr("Тренировка","Күнегү","Training"),W*(tall?.49f:.59f),t,tall?11:17,run.eligible()?white:mint);
  label(tr("КП ","КП ","CP ")+(run.next-1)+"/7",W*(tall?.71f:.78f),t,tall?13:17,white);
  label(pad((int)run.time/60)+":"+pad((int)run.time%60),W-(tall?39:57),t,tall?16:23,white);
  for(int i=0;i<4;i++)label((tall?"":(i==3?"R   ":i+1+"   "))+buttons[lang][i],(i+.5f)*W/4,30,tall?12:17,(run.aids&(1<<i))!=0?ink:white);
  for(int i=1;i<X.length;i++)label(""+i,mx(X[i])+side*.023f+9,my(Z[i])+side*.023f+7,17,i<run.next?teal:course);
  label(tr("С","Т","N"),left+20,bottom+side-15,14,ink);
  label(tr("100 м","100 м","100 m"),left+32,bottom+22,12,ink);
  label(tr("Сечение 5 м","Адым 5 м","Interval 5 m"),left+109,bottom+19,12,ink);
  label(run.finished()?tr("ФИНИШ","ФИНИШ","FINISH"):tr("ЦЕЛЬ   КП ","МАКСАТ   КП ","NEXT   CP ")+run.next,82,vy+vh-28,15,white);
  int deg=((Math.round(run.yaw*MathUtils.radiansToDegrees)%360)+360)%360;
  label(deg+"°",vw-55,vy+vh-28,16,white);
  if(external()){label("+",vw-33,vy+vh-70,24,white);label("−",vw-33,vy+vh-115,24,white);}
  if(flash>0||run.finished())label(run.finished()?(run.canSubmit()?tr("Финиш · 700 очков","Финиш · 700 очко","Finish · 700 pts"):tr("Финиш · тренировка","Финиш · күнегү","Finish · training")):tr("КП ","КП ","CP ")+(run.next-1)+tr(" взят"," табылды"," reached"),vw/2,vy+vh*.6f,17,mint);
  if(run.time==0){
   label(tr("Стрелки или джойстик","Уклар яки джойстик","Arrows or joystick"),vw-112,vy+64,13,white);
   label(run.eligible()?tr("КП · 100 очков · радиус 10 м","КП · 100 очко · радиус 10 м","100 pts per CP · radius 10 m"):tr("Зачёт · отключите всё и заново","Барысын сүндереп яңадан башла","Scoring: all aids off, then restart"),vw-112,vy+28,11,white);
   label(tr("Обзор · потяните экран","Карау өчен экранны сөйрәгез","Drag to look around"),vw-112,vy+46,12,mint);
  }
 }
 public void dispose(){batch.dispose();font.dispose();hill.dispose();s.dispose();}
}
