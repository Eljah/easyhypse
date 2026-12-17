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
 final Run run=new Run();
 final Bearing bearing=new Bearing();
 private int mapFinger=-1;
 private boolean erase;
 private float tapX,tapY;
 private boolean onMap(float a,float f){
  return side>0&&a>=left&&a<=left+side&&f>=bottom&&f<=bottom+side;
 }
 private void pick(float a,float f){
  bearing.select(run,80*MathUtils.clamp((a-left)/side,0,1),80*MathUtils.clamp((bottom+side-f)/side,0,1));
 }
 private final int[] X=run.X,Z=run.Z;
 Hill hill;
 protected int lang;
 private Preferences preferences;
 boolean compass,marks,confirm,storageError;
 private int panel,page;
 private Texture projection;
 float warning;
 private final Vector3 tag=new Vector3();
 private final float[] tagX=new float[8],tagY=new float[8];
 private final boolean[] visible=new boolean[8];
 final History history=new History();
 private com.badlogic.gdx.files.FileHandle results(){
  return Gdx.app.getType()==Application.ApplicationType.Desktop?
   Gdx.files.external(".easyhypse/results.txt"):Gdx.files.local("results.txt");
 }
 protected String readHistory(){return results().exists()?results().readString("UTF-8"):"";}
 protected void writeHistory(String value){
  if(value.isEmpty())results().delete();else results().writeString(value,false,"UTF-8");
 }
 void save(){
  try{String data=history.encode();writeHistory(data);storageError=!data.equals(readHistory());}
  catch(RuntimeException e){storageError=true;}
 }
 private boolean mobile(){return Gdx.app.getType()==Application.ApplicationType.Android||Gdx.app.getType()==Application.ApplicationType.iOS;}
 private float stickX(){return mobile()?left+side-51:66;}
 private float stickY(){return mobile()?bottom+50:vy+68;}
 void tool(int i){
  if(i==0)preferences.putBoolean("compass",compass=!compass).flush();
  if(i==1)preferences.putBoolean("marks",marks=!marks).flush();
  if(i>=2){panel=panel==i?0:i;page=0;confirm=false;releaseControls();}
 }
 private void panelTap(float x,float y){
  float dx=x-W/2,dy=y-(H+44)/2;
  if(panel==3){
   float half=helpWidth()/2,edge=half*.86f;
   if(Math.abs(dx)>half||dy>edge+23||dy< -edge-32){panel=0;return;}
   if(dy< -edge+19||page==0)page=1-page;
   return;
  }
  if(Math.abs(dx)>177||Math.abs(dy)>166||dy>115){panel=0;return;}
  if(dy< -108){
   if(panel==2&&dx<40&&history.size()>0){
    if(confirm){history.clear();save();confirm=false;page=0;}
    else confirm=true;
   }else panel=0;
  }else if(panel==2&&dy< -63){
   page=Math.max(0,Math.min((history.size()-1)/5,page+(dx<0?-1:1)));confirm=false;
  }
 }

 String tr(String ru,String tt,String en){return lang==0?ru:lang==1?tt:en;}
 void language(){
  lang=(lang+1)%3;
  preferences.putInteger("language",lang).flush();
  title(tr("Верхний Услон","Югары Ослан","Upper Uslon"));
 }
 protected void title(String area){Gdx.graphics.setTitle("Easyhypse · "+area);}
 private boolean web(){return Gdx.app.getType()==Application.ApplicationType.WebGL;}

 ShapeRenderer s;
 SpriteBatch batch;
 private BitmapFont font;
 private final GlyphLayout glyph=new GlyphLayout();
 final PerspectiveCamera cam=new PerspectiveCamera();
 final Matrix4 ortho=new Matrix4();
 final Color dark=c("122c31"),paper=c("fffbeb"),ink=c("253635"),mud=c("bc7740"),bold=c("934c21"),
  course=c("b21673"),white=c("ffffff"),teal=c("087b70"),mint=c("a4ead3"),orange=c("ff5925"),nav=c("25454a"),
  sky=c("58ade0"),mist=c("d6edeb"),blue=c("00759a"),glass=c("142f36ca");
 float W,H,scale,bar,left,bottom,side,vw,vh,vy,zoom=14,pitch=0,orbit,flash;
 private boolean tall;
 private int stick=-1,look=-1;
 private float ox,oy,move,turn,lx,ly;
 private static Color c(String hex){return Color.valueOf(hex);}
 public void create(){
  preferences=Gdx.app.getPreferences("easyhypse");
  compass=preferences.getBoolean("compass",true);
  marks=preferences.getBoolean("marks",true);
  try{history.load(readHistory());}catch(RuntimeException e){storageError=true;}
  lang=preferences.getInteger("language",0);
  title(tr("Верхний Услон","Югары Ослан","Upper Uslon"));
  hill=new Hill();hill.select(run);s=new ShapeRenderer(60000);batch=new SpriteBatch();
  projection=new Texture(Gdx.files.internal("projection.png"),true);
  projection.setFilter(Texture.TextureFilter.MipMapLinearLinear,Texture.TextureFilter.Linear);
  font=new BitmapFont(Gdx.files.internal("ui.fnt"));
  font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
  font.setUseIntegerPositions(false);
  Gdx.input.setInputProcessor(new InputAdapter(){
   public boolean keyDown(int k){
    if(k==L)language();
    if(k==ESCAPE){panel=0;return true;}
    if(k==C||k==B||k==T||k==F1)tool(k==C?0:k==B?1:k==T?2:3);
    if(panel!=0)return true;
    if(k==R)restart();
    if(k>=NUM_1&&k<=NUM_3)aid(k-NUM_1);
    return false;
   }
   public boolean scrolled(float x,float y){change(y*5);return true;}
   public boolean touchDown(int x,int y,int p,int b){
    float a=x/scale,f=H-y/scale;
    if(f>H-60&&a<150){language();return true;}
    if(f>=60&&f<bar){tool(Math.min(3,(int)(a*4/W)));return true;}
    if(panel!=0){panelTap(a,f);return true;}
    if(f<60){int i=(int)(a*4/W);if(i<3)aid(i);else restart();return true;}
    if(mobile()&&Vector2.dst(a,f,stickX(),stickY())<55){
     stick=p;ox=stickX();oy=stickY();drag(a,f,p);return true;
    }
    if(onMap(a,f)&&!run.finished()){
     if(mapFinger!=-1)return true;
     mapFinger=p;tapX=a;tapY=f;
     erase=bearing.visible&&Vector2.dst(a,f,mx(bearing.x),my(bearing.z))<10;
     if(!erase)pick(a,f);
     return true;
    }
    if(f<vy||f>vy+vh||a>vw)return false;
    if(external()&&a>vw-54&&f>vy+vh-138){change(f>vy+vh-90?-8:8);return true;}
    if(!mobile()&&(a<vw*.42f||a<104||b==Input.Buttons.RIGHT)){
     stick=p;ox=a;oy=f;
     if(Vector2.dst(a,f,66,vy+68)<54){ox=66;oy=vy+68;}
     drag(a,f,p);
    }else{look=p;lx=a;ly=f;}
    return true;
   }
   void drag(float a,float f,int p){
    if(p==mapFinger){
     if(Vector2.dst(a,f,tapX,tapY)>5)erase=false;
     if(!erase)pick(a,f);
     return;
    }
    if(p==stick){move=MathUtils.clamp((f-oy)/32,-1,1);turn=MathUtils.clamp((a-ox)/42,-1,1);}
    if(p==look){
     
     if(external())orbit+=(a-lx)*.007f;else run.yaw+=(a-lx)*.007f;pitch=MathUtils.clamp(pitch+(f-ly)*.005f,-.7f,.7f);
     lx=a;ly=f;
    }
   }
   public boolean touchDragged(int x,int y,int p){drag(x/scale,H-y/scale,p);return true;}
   public boolean touchUp(int x,int y,int p,int b){if(p==mapFinger&&erase)bearing.visible=false;release(p);return true;}
   public boolean touchCancelled(int x,int y,int p,int b){release(p);return true;}
  });
 }
 private void release(int p){if(p==mapFinger)mapFinger=-1;if(stick==p){stick=-1;turn=move=0;}if(look==p)look=-1;}
 public void pause(){releaseControls();}
 private void releaseControls(){release(stick);release(look);mapFinger=-1;}
 void aid(int i){run.toggle(1<<i);pitch=orbit=0;}
 void restart(){bearing.visible=false;run.reset();hill.select(run);pitch=orbit=flash=warning=0;releaseControls();}
 boolean external(){return (run.aids&CAMERA)!=0;}
 void change(float d){if(external())zoom=MathUtils.clamp(zoom+d,5,185);}
 public void resize(int width,int height){
  scale=Math.max(.5f,Math.min(width,height)/(width<height?390f:710f));
  if(width>=height)scale=Math.min(scale,width/920f);
  W=width/scale;H=height/scale;bar=104;tall=H>W;
  side=tall?Math.min(W-20,(H-bar-60)*.54f):Math.min(W*.48f-20,H-bar-80);
  left=tall?(W-side)/2:W-side-10;
  bottom=tall?bar+10:(H-side+44)/2;
  vw=tall?W:2*left+side-W-10;vy=tall?bottom+side+10:bar;vh=H-60-vy;
  ortho.setToOrtho2D(0,0,W,H);batch.setProjectionMatrix(ortho);
 }
 private int key(int a,int b){return Gdx.input.isKeyPressed(a)||Gdx.input.isKeyPressed(b)?1:0;}
 public void render(){
  float dt=Gdx.graphics.getDeltaTime();
  advance(dt);
  flat();
 }
 void advance(float dt){
  int old=run.next,before=run.penalties;
  if(panel==0||run.time>0)run.step(dt,panel!=0?0:MathUtils.clamp(move+key(UP,Input.Keys.W)-key(DOWN,S),-1,1),panel!=0?0:MathUtils.clamp(turn+key(RIGHT,D)-key(LEFT,A),-1,1));
  change((key(MINUS,Q)-key(EQUALS,E))*dt*60);
  events(dt,old,before);
 }
 void events(float dt,int old,int before){
  if(before!=run.penalties)warning=2.5f;else warning-=dt;
  if(old!=run.next){warning=0;bearing.visible=false;mapFinger=-1;}
  if(old!=run.next&&run.finished()){history.finish(run);save();}
  if(old!=run.next)flash=1.8f;else flash-=dt;
 }
 void flat(){
  Gdx.gl.glClearColor(.08f,.18f,.2f,1);
  Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
  paint();s.rect(0,vy,vw,vh,mist,mist,sky,sky);
  HdpiUtils.glScissor(0,Math.round(vy*scale),Math.round(vw*scale),Math.round(vh*scale));
  Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
  skyline();
  s.end();
  Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
  world();
  paint();map();hud();
  if(bearing.visible){
   plotBearing();
   rect(dark,badgeX()-68,bottom+side-36,136,32);
  }
  s.end();
  batch.begin();labels();
  if(bearing.visible)label(bearingText(),badgeX(),bottom+side-20,17,mint);
  batch.end();if(panel!=0)dialog();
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
   cam.position.set(x,y+1.28f,z);
   cam.direction.set(dx,pitch-.07f,dz).nor();cam.normalizeUp();
  }
  cam.update();
  Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
  hill.draw(cam,(run.aids&LINES)!=0,marks);
  s.setProjectionMatrix(cam.combined);s.begin(ShapeRenderer.ShapeType.Filled);
  for(int i=1;i<X.length;i++){
   visible[i]=false;
   if(run.duplicate(i))continue;
   float fx=(X[i]+run.east)*M,fz=(Z[i]+run.south)*M,fy=hill.height(fx/M,fz/M);
   flag(fx,fy,fz,run.passed(i));
   tag.set(fx,fy+1.25f,fz);
   float distance=tag.dst(cam.position);
   if(distance>170||!cam.frustum.pointInFrustum(tag))continue;
   boolean hidden=false;
   for(float d=2;d<distance;d+=2){
    float t=d/distance;
    float sx=MathUtils.lerp(cam.position.x,fx,t),sz=MathUtils.lerp(cam.position.z,fz,t);
    if(hill.height(sx/M,sz/M)>MathUtils.lerp(cam.position.y,fy+1.1f,t)){hidden=true;break;}
   }
   if(hidden)continue;
   cam.project(tag,0,vy,vw,vh);
   tagX[i]=tag.x;tagY[i]=tag.y+14;
   visible[i]=tag.x>27&&tag.x<vw-27&&tagY[i]>vy+13&&tagY[i]<vy+vh-56;
  }
  if(external())runner(x,y,z);
  s.end();Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
  HdpiUtils.glViewport(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
 }
 void box(Color col,float x,float y,float z,float w,float h,float d){
  s.setColor(col);s.box(x-w/2,y,z+d/2,w,h,d);
 }
 void face(Color color,float x,float y,float z,float u,float v,float w,float h){
  com.badlogic.gdx.graphics.glutils.ImmediateModeRenderer r=s.getRenderer();
  r.color(color);r.vertex(x,y,z);
  r.color(color);r.vertex(u,v,w);
  r.color(color);r.vertex(x,h,z);
 }
 void flag(float x,float y,float z,boolean done){
  box(dark,x,y-.12f,z,.028f,1.23f,.028f);
  float radius=.30f/(float)Math.sqrt(3);
  for(int i=0;i<3;i++){
   float a=i*MathUtils.PI2/3,b=(i+1)*MathUtils.PI2/3;
   float ax=x+radius*MathUtils.cos(a),az=z+radius*MathUtils.sin(a);
   float bx=x+radius*MathUtils.cos(b),bz=z+radius*MathUtils.sin(b);
   face(white,ax,y+.75f,az,bx,y+1.05f,bz,y+1.05f);
   face(done?teal:orange,bx,y+1.05f,bz,ax,y+.75f,az,y+.75f);
  }
 }
 void runner(float x,float y,float z){
  float a=MathUtils.sin(run.walk*2.6f)*.18f;
  for(int i=-1;i<=1;i+=2){
   float dx=MathUtils.cos(run.yaw),dz=MathUtils.sin(run.yaw);
   box(dark,x+i*(.09f*dx-a*dz),y,z+i*(.09f*dz+a*dx),.135f,.65f,.15f);
   box(white,x+i*(.21f*dx+a*dz),y+.64f,z+i*(.21f*dz-a*dx),.095f,.39f,.12f);
  }
  box(orange,x,y+.59f,z,.34f,.47f,.23f);
  box(c("ebae78"),x,y+1.06f,z,.22f,.24f,.22f);
  box(dark,x,y+1.30f,z,.25f,.08f,.25f);
  box(dark,x+.13f*MathUtils.sin(run.yaw),y+1.3f,z-.13f*MathUtils.cos(run.yaw),.16f,.024f,.16f);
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
 private float badgeX(){return left+(bearing.x<40?side-72:108);}
 String bearingText(){
  return tr("Азимут","Азимут","Bearing")+"  "+(bearing.degrees<0?"−":bearing.degrees+"°");
 }
 void plotBearing(){
  float x=mx(bearing.x),y=my(bearing.z),tx=mx(X[run.next]),ty=my(Z[run.next]);
  float length=Vector2.dst(x,y,tx,ty);
  if(length>1){
   float dx=(tx-x)/length,dy=(ty-y)/length;
   s.setColor(white);s.rectLine(x,y,tx,ty,5);
   s.setColor(blue);s.rectLine(x,y,tx,ty,2.8f);
   if(length>24){
    float a=MathUtils.atan2(dx,dy),k=length-Math.min(length*.35f,side*.023f+7);
    pointer(white,x+k*dx,y+k*dy,a,10);
    pointer(blue,x+k*dx,y+k*dy,a,8);
   }
  }
  s.setColor(white);s.circle(x,y,7,24);
  s.setColor(blue);s.circle(x,y,5,24);
  s.setColor(white);s.circle(x,y,1.8f,12);
 }
 void map(){
  rect(paper,left,bottom,side,side);
  FloatArray l=hill.lines;
  for(int i=0;i<l.size;i+=5){
   boolean index=l.get(i+4)%25==0;
   s.setColor(index?bold:mud);
   s.rectLine(mx(l.get(i)),my(l.get(i+1)),mx(l.get(i+2)),my(l.get(i+3)),index?1.65f:.83f);
  }
  if(marks){
   FloatArray m=hill.ticks;
   s.setColor(bold);
   for(int i=0;i<m.size;i+=4){
    float x=m.get(i),z=m.get(i+1);
    s.rectLine(mx(x),my(z),mx(x+m.get(i+2)),my(z+m.get(i+3)),1.55f);
   }
  }
  float r=side*.023f;
  for(int i=0;i<X.length;i++){
   Color col=i>0&&run.passed(i)?teal:course;
   float x=mx(X[i]),y=my(Z[i]);
   if(i>0){
    float px=mx(X[i-1]),py=my(Z[i-1]),t=r/Vector2.dst(x,y,px,py);
    s.setColor(course);s.rectLine(x+(px-x)*t,y+(py-y)*t,px+(x-px)*t,py+(y-py)*t,2);
    if(run.duplicate(i)&&i!=7||run.layout==Run.BUTTERFLY&&i==1)continue;
    ring(col,x,y,r,2.6f);
    if(i==X.length-1)ring(col,x,y,r*.72f,1.8f);
    if(run.passed(i)){s.setColor(col);s.circle(x,y,3);}
    s.setColor(paper);s.ellipse(x+r-2,y+r-4,run.number(i).length()>1?47:22,22);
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
  rect(dark,0,H-60,W,60);rect(dark,0,0,W,bar);
  for(int i=0;i<4;i++){
   boolean enabled=i==0?compass:i==1?marks:panel==i;
   rect(enabled?teal:nav,i*W/4+3,60,W/4-6,40);
   boolean active=(run.aids&(1<<i))!=0;
   rect(active?mint:nav,i*W/4+3,7,W/4-6,46);
  }
  float t=H-30;
  rect(white,13,t-12,24,24);s.setColor(orange);s.triangle(13,t-12,37,t-12,37,t+12);
  rect(glass,12,vy+vh-44,140,32);
  if(compass){
   float cx=vw-91,cy=vy+vh-28;
   rect(glass,vw-114,cy-21,105,42);
   ring(white,cx,cy,16,1.2f);
   for(int k=0;k<8;k++){
    float angle=k*MathUtils.PI/4-run.yaw;
    float a=MathUtils.sin(angle),b=MathUtils.cos(angle);
    s.setColor(white);s.rectLine(cx+13*a,cy+13*b,cx+16*a,cy+16*b,1);
   }
   float a=-MathUtils.sin(run.yaw),b=MathUtils.cos(run.yaw);
   for(int k=-1;k<=1;k+=2){
    s.setColor(k==1?orange:white);
    s.triangle(cx+14*k*a,cy+14*k*b,cx-4*b,cy+4*a,cx+4*b,cy-4*a);
   }
   s.setColor(white);s.circle(cx,cy,2);
  }
  float x=stick<0?stickX():ox,y=stick<0?stickY():oy;
  s.setColor(glass);s.circle(x,y,48,52);
  ring(white,x,y,44,1.3f);
  for(int i=0;i<4;i++)pointer(white,x+MathUtils.sin(i*MathUtils.HALF_PI)*34,y+MathUtils.cos(i*MathUtils.HALF_PI)*34,i*MathUtils.HALF_PI,6);
  s.setColor(mint);s.circle(x+turn*24,y+move*24,15,28);
  if(external()){rect(glass,vw-53,vy+vh-90,41,40);rect(glass,vw-53,vy+vh-135,41,40);}
  for(int i=1;i<X.length;i++)if(visible[i]){
   float w=run.number(i).length()>1?52:25;
   rect(run.passed(i)?teal:dark,tagX[i]-w/2,tagY[i]-11,w,22);
  }
  if(warning>0)rect(course,vw/2-128,vy+vh*.6f-23,256,46);
  else if(run.finished()||flash>0)rect(dark,vw/2-117,vy+vh*.6f-23,234,46);
  if(run.time==0)rect(glass,vw-216,vy+14,208,88);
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
  for(int i=1;i<X.length;i++)if(!run.duplicate(i)){
   String n=run.number(i);
   label(n,mx(X[i])+side*.023f+(n.length()>1?21:9),my(Z[i])+side*.023f+7,n.length()>1?14:17,run.passed(i)?teal:course);
   if(visible[i])label(n,tagX[i],tagY[i],15,white);
  }
  label(tr("С","Т","N"),left+20,bottom+side-15,14,ink);
  label(tr("100 м","100 м","100 m"),left+32,bottom+22,12,ink);
  label(tr("Сечение 5 м","Адым 5 м","Interval 5 m"),left+109,bottom+19,12,ink);
  label(run.finished()?tr("ФИНИШ","ФИНИШ","FINISH"):tr("ЦЕЛЬ   КП ","МАКСАТ   КП ","NEXT   CP ")+run.next,82,vy+vh-28,15,white);
  int deg=((Math.round(run.yaw*MathUtils.radiansToDegrees)%360)+360)%360;
  if(compass)label(deg+"°",vw-40,vy+vh-28,16,white);
  for(int i=0;i<4;i++){
   String name=i==0?tr("Компас","Компас","Compass"):i==1?tr("Штрихи","Штрихлар","Ticks"):i==2?tr("Итоги","Нәтиҗәләр","Results"):tr("Справка","Белешмә","Help");
   label((i<2?((i==0?compass:marks)?"+ ":"− "):"")+name,(i+.5f)*W/4,80,tall?12:16,white);
  }
  if(external()){label("+",vw-33,vy+vh-70,24,white);label("−",vw-33,vy+vh-115,24,white);}
  if(warning>0)label(tr("Чужой КП ","Ялгыш КП ","Wrong CP ")+run.number(run.wrong)+tr("   +30 с","   +30 с","   +30 s"),vw/2,vy+vh*.6f,16,white);
  else if(flash>0||run.finished())label(run.finished()?(run.canSubmit()?tr("Финиш · 700 очков","Финиш · 700 очко","Finish · 700 pts"):tr("Финиш · тренировка","Финиш · күнегү","Finish · training")):tr("КП ","КП ","CP ")+(run.next-1)+tr(" взят"," табылды"," reached"),vw/2,vy+vh*.6f,17,mint);
  if(run.time==0){
   label(run.layout==Run.BUTTERFLY?tr("Бабочка · центр 1/4/7","Күбәләк · үзәк 1/4/7","Butterfly · hub 1/4/7"):run.layout==Run.ZIGZAG?tr("Зигзаг","Зигзаг","Zigzag"):tr("Кольцо","Боҗра","Loop"),vw-112,vy+86,14,mint);
   label(tr("Стрелки или джойстик","Уклар яки джойстик","Arrows or joystick"),vw-112,vy+64,13,white);
   label(run.eligible()?tr("КП · 100 очков · радиус 10 м","КП · 100 очко · радиус 10 м","100 pts per CP · radius 10 m"):tr("Зачёт · 1, 2, 3 выкл. и заново","1, 2, 3 сүндереп яңадан башла","Scoring: 1, 2, 3 off, then restart"),vw-112,vy+28,11,white);
   label(tr("Обзор · потяните экран","Карау өчен экранны сөйрәгез","Drag to look around"),vw-112,vy+46,12,mint);
  }
 }
 float helpWidth(){return Math.min(514,Math.min(W-22,(H-274)/.86f));}
 void guide(float x,float y){
  float w=helpWidth(),edge=w*.43f;
  paint();
  rect(glass,0,104,W,H-164);
  rect(dark,x-w/2,y-edge-32,w,2*edge+100);
  rect(teal,x-w/2,y+edge+20,w,48);
  rect(nav,x-w/2,y-edge-32,w,50);
  s.end();batch.begin();
  label(tr("Как читать рельеф","Рельефны ничек укырга","Reading contours"),x-10,y+edge+44,18,white);
  label("×",x+w/2-22,y+edge+44,26,white);
  if(page==0){
   batch.draw(projection,x-w/2,y-edge+20,w,2*edge);
   label(tr("1/2   Как читать линии  >","1/2   Сызыкларны уку  >","1/2   Read the lines  >"),x,y-edge-7,16,mint);
  }else{
   label(tr("<   2/2   К рисунку","<   2/2   Рәсемгә","<   2/2   Diagram"),x,y-edge-7,16,mint);
   String[] rows={
    tr("Изогипса соединяет точки одной высоты.","Горизонталь бер үк биеклектәге","A contour connects points of equal height."),
    tr("Между линиями 5 м по высоте.","нокталарны тоташтыра. Адым 5 м.","The vertical interval is 5 m."),
    tr("Жирная линия через каждые 25 м.","Һәр 25 м саен сызык калынрак.","Bold contours occur every 25 m."),
    tr("Чем ближе линии, тем круче склон.","Сызыклар якынрак булса, битләү текәрәк.","Closer lines mean steeper slopes."),
    tr("Бергштрих указывает вниз по склону.","Штрих битләүнең түбән ягын күрсәтә.","Short ticks point downhill."),
    tr("Штрихи внутрь кольца означают яму,","Штрихлар эчкә караса, бу чокыр,","Ticks pointing inward mean a depression,"),
    tr("наружу означают холм.","тышка караса, калкулык.","outward ticks mean a hill."),
    tr("Оранжевый конец стрелки смотрит на север.","Кызгылт сары оч төньякны күрсәтә.","The orange needle points north."),
    tr("Коснитесь карты для азимута до КП.","КПга азимут өчен картага басыгыз.","Tap the map for a bearing to the next CP."),
    tr("Компас и штрихи разрешены в зачёте.","Компас һәм штрихлар исәпкә тәэсир итми.","Compass and ticks are allowed for scoring.")
   ,tr("Чужой КП в радиусе 10 м даёт +30 с.","Ялгыш КПга 10 м якынайсаң, +30 с.","Wrong CP within 10 m adds 30 seconds."),
    tr("В бабочке вернитесь в центр на 4 и 7.","Күбәләктә 4 һәм 7 өчен үзәккә кайт.","Butterfly: return to the hub for 4 and 7.")
   };
   for(int i=0;i<rows.length;i++)label(rows[i],x,y+20+(5-i)*Math.min(25,edge/7),Math.min(13,w/27),i==4||i==8?mint:white);

  }
  batch.end();
 }
 void dialog(){
  float x=W/2,y=(H+44)/2;
  if(panel==3){guide(x,y);return;}
  paint();
  rect(glass,0,104,W,H-164);rect(dark,x-177,y-166,354,332);
  rect(teal,x-177,y+114,354,52);
  rect(nav,x-165,y-155,330,43);
  if(panel==2&&history.size()>0)rect(confirm?course:teal,x-165,y-155,205,43);
  s.end();batch.begin();
  label("×",x+150,y+140,26,white);
  label(panel==3?tr("Как читать рельеф","Рельефны ничек укырга","Reading contours"):tr("Последние финиши","Соңгы нәтиҗәләр","Recent finishes"),x-8,y+140,19,white);
  {
   if(history.size()==0)label(tr("Пока нет финишей","Әлегә нәтиҗәләр юк","No finishes yet"),x,y+20,16,white);
   for(int i=0;i<5&&page*5+i<history.size();i++){
    int j=page*5+i,t=history.time(j),p=history.points(j);
    float top=y+89-i*31;
    label("#"+(history.size()-j),x-133,top,14,mint);
    label(pad(t/60)+":"+pad(t%60),x-57,top,16,white);
    label(p==0?tr("Тренировка","Күнегү","Training"):p+tr(" очков"," очко"," pts"),x+74,top,15,p==0?white:mint);
   }
   if(storageError)label(tr("Ошибка записи","Язу хатасы","Storage unavailable"),x,y-54,12,orange);
   if(history.size()>5)label("<       "+(page+1)+" / "+((history.size()+4)/5)+"       >",x,y-85,16,mint);
  }
  boolean clear=panel==2&&history.size()>0;
  if(clear)label(confirm?tr("Удалить всё?","Барысын бетерергә?","Delete all?"):tr("Очистить","Чистарту","Clear history"),x-62,y-133,15,white);
  label(tr("Закрыть","Ябу","Close"),clear?x+102:x,y-133,15,white);
  batch.end();
 }
 public void dispose(){projection.dispose();batch.dispose();font.dispose();hill.dispose();s.dispose();}
}
