package org.easyhypse.game;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.FloatArray;
import java.util.Random;
import static org.easyhypse.game.Run.M;

final class Hill {
 final float[][] h=new float[161][161];
 final FloatArray lines=new FloatArray();
 private final FloatArray vertices=new FloatArray();
 private Mesh mesh;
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
  String v="attribute vec3 a_position; attribute vec3 a_color; uniform mat4 vp; varying vec3 tint; varying vec3 pos; void main(){pos=a_position;tint=a_color;gl_Position=vp*vec4(pos,1.);}";
  String f="#ifdef GL_ES\nprecision highp float;\n#endif\nvarying vec3 pos; varying vec3 tint; uniform vec3 eye; uniform float show; void main(){"+
    "float d=length(eye-pos);vec3 c=tint;"+
    "vec2 q=pos.xz;float ripple=sin(q.x*.51+sin(q.y*.32))*sin(q.y*.38+q.x*.21);"+
    "float grass=fract(sin(dot(floor(q*vec2(11.,5.)),vec2(12.9898,78.233)))*43758.545);"+
    "c+=vec3(.105,.09,.038)*((grass-.5)*(1.-smoothstep(3.,65.,d))+ripple*.45*(1.-smoothstep(15.,180.,d)));"+
    "if(pos.y<46.)c+=.046*sin(q.y*1.5+sin(q.x*.7));float b=abs(fract(pos.y/5.+.5)-.5);"+
    "if(show>0. && pos.y>46.) c=mix(c,vec3(.55,.23,.04),1.-smoothstep(.012,.025+min(.07,d*.00009),b));"+
    "float fog=1.-exp(-.00079*d);gl_FragColor=vec4(mix(c,vec3(.81,.89,.88),fog),1.);}";
  shader=new ShaderProgram(v,f);
  if(!shader.isCompiled())throw new IllegalStateException(shader.getLog());
 }
 private Mesh make(FloatArray a){
  return new Mesh(true,a.size/6,0,new VertexAttribute(VertexAttributes.Usage.Position,3,"a_position"),new VertexAttribute(VertexAttributes.Usage.ColorUnpacked,3,"a_color")).setVertices(a.items,0,a.size);
 }
 void draw(PerspectiveCamera cam,boolean show){
  shader.bind();shader.setUniformMatrix("vp",cam.combined);shader.setUniformf("eye",cam.position);
  shader.setUniformf("show",show?1:0);mesh.render(shader,GL20.GL_TRIANGLES);
 }
 void dispose(){mesh.dispose();shader.dispose();}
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
  lines.clear();
  for(int z=0;z<80;z++)for(int x=0;x<80;x++)contour(run.east+x,run.south+z);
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
