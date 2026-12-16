package org.easyhypse.game;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.FloatArray;
import java.util.Random;
import static org.easyhypse.game.Run.M;

final class Hill {
 final float[][] h=new float[161][161];
 final FloatArray ticks=new FloatArray();
 final FloatArray lines=new FloatArray();
 private final FloatArray vertices=new FloatArray();
 private Mesh mesh,strokes,plain;
 private final Texture kazan;
 // WND1 centre (264,264) expressed in the coordinates used by Assets.java.
 private static final float WEST=36*M-10000,NORTH=39*M-14900,SPAN=30720;
 private ShaderProgram shader;
 Hill(){
  String raw=Gdx.files.internal("uslon.txt").readString("UTF-8");
  for(int z=0;z<161;z++)for(int x=0;x<161;x++)h[z][x]=(raw.charAt(z*161+x)-1024)*.1f;
  for(int z=-40;z<120;z++)for(int x=-40;x<120;x++){
   point(x,z);point(x+1,z);point(x,z+1);
   point(x+1,z);point(x+1,z+1);point(x,z+1);

  }
  Random r=new Random(415);
  for(int i=0;i<22000;i++){
   float x=r.nextFloat()*118-30,z=r.nextFloat()*103+11,y=height(x,z);
   if(y<50)continue;
   float w=.22f+r.nextFloat()*.43f;
   for(int j=-1;j<=1;j++){
    vertex(x*M-w*.35f,y-.09f,z*M,.37f,.48f,.18f);
    vertex(x*M+w*.35f,y-.09f,z*M,.39f,.52f,.21f);
    vertex(x*M+j*w,y+w*(1-Math.abs(j)*.4f),z*M+.1f,.87f,.84f,.41f);
   }
  }
  mesh=make(vertices);vertices.clear();
  kazan=new Texture(Gdx.files.internal("kazan.jpg"),true);
  kazan.setFilter(Texture.TextureFilter.MipMapLinearLinear,Texture.TextureFilter.Linear);
  for(int i:new int[]{0,1,2,1,3,2})
   vertex(WEST+(i%2)*SPAN,45,NORTH+(i/2)*SPAN,0,0,0);
  plain=make(vertices);vertices.clear();
  String v="attribute vec3 a_position; attribute vec3 a_color; uniform mat4 vp; uniform float background; varying vec3 tint; varying vec3 pos; void main(){pos=a_position;tint=a_color;gl_Position=vp*vec4(pos,1.);if(background>0.)gl_Position.z=.999*gl_Position.w;}";
  String f="#ifdef GL_ES\nprecision highp float;\n#endif\nvarying vec3 pos; varying vec3 tint; uniform vec3 eye; uniform float show,background;"+
    "uniform sampler2D photo;uniform vec2 origin;uniform float span;"+
    "void main(){"+
    "float d=length(eye-pos);vec3 c=tint;"+
    "vec2 q=pos.xz;float ripple=sin(q.x*.51+sin(q.y*.32))*sin(q.y*.38+q.x*.21);"+
    "float grass=fract(sin(dot(floor(q*vec2(11.,5.)),vec2(12.9898,78.233)))*43758.545);"+
    "c+=vec3(.105,.09,.038)*((grass-.5)*(1.-smoothstep(3.,65.,d))+ripple*.45*(1.-smoothstep(15.,180.,d)));"+
    "if(pos.y<46.)c+=.046*sin(q.y*1.5+sin(q.x*.7));float b=abs(fract(pos.y/5.+.5)-.5);"+
    "if(show>0. && pos.y>46.) c=mix(c,vec3(.55,.23,.04),1.-smoothstep(.012,.025+min(.07,d*.00009),b));"+
    "if(background>=0.){"+
    " vec2 uv=(q-origin)/span;"+
    " vec3 rgb=texture2D(photo,uv,-3.).rgb;"+
    " float water=1.-smoothstep(.09,.23,dot(rgb,vec3(.3,.55,.15)));"+
    " rgb=mix(rgb*1.15,vec3(.10,.39,.52)+rgb*.65,water*.86);"+
    " if(background>0.){"+
    "  float edge=min(min(uv.x,uv.y),min(1.-uv.x,1.-uv.y))*span;"+
    "  float haze=max(smoothstep(8500.,20500.,d),1.-smoothstep(0.,1600.,edge));"+
    "  rgb=mix(rgb,vec3(.64,.83,.93),haze);c=rgb;"+
    " }else if(pos.y<46.)c=mix(c,rgb,smoothstep(80.,580.,d));"+
    "}"+
    "float fog=background<0.?1.-exp(-.00079*d):1.-exp(-.000068*d);"+
    "gl_FragColor=vec4(mix(c,vec3(.76,.87,.92),fog),1.);}";
  shader=new ShaderProgram(v,f);
  if(!shader.isCompiled())throw new IllegalStateException(shader.getLog());
 }
 private Mesh make(FloatArray a){
  return new Mesh(true,a.size/6,0,new VertexAttribute(VertexAttributes.Usage.Position,3,"a_position"),new VertexAttribute(VertexAttributes.Usage.ColorUnpacked,3,"a_color")).setVertices(a.items,0,a.size);
 }
 void draw(PerspectiveCamera cam,boolean show,boolean marks){
  draw(cam,show,marks,true);
 }
 void draw(PerspectiveCamera cam,boolean show,boolean marks,boolean landscape){
  shader.bind();shader.setUniformMatrix("vp",cam.combined);shader.setUniformf("eye",cam.position);
  kazan.bind(0);shader.setUniformi("photo",0);
  shader.setUniformf("origin",WEST,NORTH);shader.setUniformf("span",SPAN);
  if(landscape){
   // Background pass keeps the headset's near/far planes and depth precision intact.
   shader.setUniformf("background",1f);shader.setUniformf("show",0f);
   Gdx.gl.glDepthMask(false);plain.render(shader,GL20.GL_TRIANGLES);Gdx.gl.glDepthMask(true);
  }
  shader.setUniformf("background",landscape?0f:-1f);
  shader.setUniformf("show",show?1:0);mesh.render(shader,GL20.GL_TRIANGLES);
  if(show&&marks&&strokes!=null){
   shader.setUniformf("show",0);strokes.render(shader,GL20.GL_TRIANGLES);
  }
 }
 void dispose(){plain.dispose();kazan.dispose();mesh.dispose();if(strokes!=null)strokes.dispose();shader.dispose();}
 float at(int x,int z){return h[Math.max(0,Math.min(160,z+40))][Math.max(0,Math.min(160,x+40))];}
 float height(float x,float z){
  int i=(int)Math.floor(x),j=(int)Math.floor(z);
  float a=x-i,b=z-j;
  if(a+b<=1)return (1-a-b)*at(i,j)+a*at(i+1,j)+b*at(i,j+1);
  return (a+b-1)*at(i+1,j+1)+(1-a)*at(i,j+1)+(1-b)*at(i+1,j);
 }
 void vertex(float x,float y,float z,float r,float g,float b){
  vertices.add(x,y,z);vertices.add(r,g,b);
 }
 void point(int x,int z){
  float y=at(x,z),dx=(at(x+1,z)-at(x-1,z))/(2*M),dz=(at(x,z+1)-at(x,z-1))/(2*M);
  float light=(float)((.87+.68*dx-.52*dz)/Math.sqrt(1+dx*dx+dz*dz));
  float t=(float)(.46+.22*Math.sin(x*.38+z*.32)+.16*Math.cos(z*.67-x*.27)+.12*Math.cos(x*2.5+z));
  if(y<46)vertex(x*M,y,z*M,.15f,.57f+t*.09f,.69f);
  else vertex(x*M,y,z*M,(.48f+.32f*t)*light,(.67f+.19f*t)*light,(.32f+.11f*t)*light);
 }
 // As in windmodel SRTMVisualizer9: march the four edges and interpolate crossings.
 // Use the centre height to disambiguate saddles. Store segments once in map units.
 void select(Run run){
  lines.clear();ticks.clear();
  for(int z=0;z<80;z++)for(int x=0;x<80;x++)contour(run.east+x,run.south+z);
  // Spread marks across the map. Project each midpoint onto the mesh contour,
  // then follow its downhill normal, rejecting crests and crowded slopes.
  boolean[][] occupied=new boolean[81][81];
  for(int i=0;i<lines.size;i+=5){
   float x=(lines.get(i)+lines.get(i+2))*.5f,z=(lines.get(i+1)+lines.get(i+3))*.5f;
   int a=Math.round(x-run.east),b=Math.round(z-run.south);
   if(a<2||a>78||b<2||b>78||occupied[a][b])continue;
   float dx=lines.get(i+3)-lines.get(i+1),dz=lines.get(i)-lines.get(i+2);
   float norm=(float)Math.sqrt(dx*dx+dz*dz);
   if(norm<.45f)continue;
   dx/=norm;dz/=norm;
   float slope=height(x-dx*.5f,z-dz*.5f)-height(x+dx*.5f,z+dz*.5f);
   if(Math.abs(slope)<.18f)continue;
   if(slope<0){dx=-dx;dz=-dz;slope=-slope;}
   float offset=(height(x,z)-lines.get(i+4))/slope;
   if(Math.abs(offset)>.17f)continue;
   x+=offset*dx;z+=offset*dz;
   float len=Math.min(1.15f,3.6f/slope);
   float drop=height(x,z)-height(x+len*dx,z+len*dz);
   if(drop<.15f||drop>4.5f||height(x+dx*.25f,z+dz*.25f)>=height(x,z))continue;
   ticks.add(x-run.east,z-run.south,dx*len,dz*len);
   for(int u=Math.max(0,a-6);u<=Math.min(80,a+6);u++)
    for(int v=Math.max(0,b-6);v<=Math.min(80,b+6);v++)
     if((u-a)*(u-a)+(v-b)*(v-b)<36)occupied[u][v]=true;
  }
  if(strokes!=null){strokes.dispose();strokes=null;}
  vertices.clear();
  for(int i=0;i<ticks.size;i+=4){
   float x=ticks.get(i)+run.east,z=ticks.get(i+1)+run.south;
   float a=ticks.get(i+2),b=ticks.get(i+3);
   for(int k=0;k<12;k++){
    for(int corner:new int[]{0,1,2,2,1,3}){
     float u=(k+corner/2)/12f,v=(corner%2==0?-.045f:.045f);
     float xx=x+u*a-v*b,zz=z+u*b+v*a;
     vertex(xx*M,height(xx,zz)+.085f,zz*M,.42f,.18f,.05f);
    }
   }
  }
  if(vertices.size>0)strokes=make(vertices);
  vertices.clear();
  for(int i=0;i<lines.size;i+=5)for(int j=0;j<4;j++)
   lines.items[i+j]-=(j%2==0?run.east:run.south);
 }
 void contour(int x,int z){
  float[] y={at(x,z),at(x+1,z),at(x+1,z+1),at(x,z+1)};
  int[] u={0,1,1,0},v={0,0,1,1};
  float[] p=new float[8];
  for(int level=50;level<=205;level+=5){
   int n=0;
   for(int i=0;i<4;i++){
    int j=(i+1)%4;
    if((y[i]<level)==(y[j]<level))continue;
    float t=(level-y[i])/(y[j]-y[i]);
    p[n++]=x+u[i]+t*(u[j]-u[i]);p[n++]=z+v[i]+t*(v[j]-v[i]);
   }
   int shift=n==8&&((y[0]<level)!=((y[0]+y[1]+y[2]+y[3])<4*level))?2:0;
   for(int i=0;i<n;i+=4){
    for(int j=0;j<4;j++)lines.add(p[(shift+i+j)%n]);
    lines.add(level);
   }
  }
 }
}
