import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
class Assets {
 public static void main(String[] args)throws Exception{
  Path out=Files.createDirectories(Path.of("assets"));
  projection(out);
  if(args.length>0)try(DataInputStream in=new DataInputStream(new GZIPInputStream(Files.newInputStream(Path.of(args[0]))))){
   if(in.readInt()!=0x574e4431||in.readInt()!=528||in.readInt()!=528||in.readInt()!=5||in.readDouble()!=135||in.readDouble()!=1800)throw new IOException("Expected Uslon 528 WND1 d135");
   in.skipNBytes(20);
   float[][] dem=new float[528][528];
   for(float[] row:dem)for(int i=0;i<528;i++)row[i]=in.readFloat();
   StringBuilder grid=new StringBuilder();
   for(int y=343;y>=183;y--)for(int x=188;x<=348;x++){
    double h=0;
    for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)h+=dem[y+i][x+j]*(4-Math.abs(i))*(4-Math.abs(j));
    grid.append((char)(0x400+Math.round(h/256*10)));
   }
   Files.writeString(out.resolve("uslon.txt"),grid);
  }
  for(int n:new int[]{192,512}){
   BufferedImage icon=new BufferedImage(n,n,BufferedImage.TYPE_INT_RGB);
   Graphics2D pen=icon.createGraphics();
   pen.setColor(new Color(0x122c31));pen.fillRect(0,0,n,n);
   int a=n/5,b=n-a;
   pen.setColor(Color.WHITE);pen.fillRect(a,a,b-a,b-a);
   pen.setColor(new Color(0xff5925));pen.fillPolygon(new int[]{a,b,b},new int[]{b,b,a},3);
   pen.dispose();ImageIO.write(icon,"png",Files.createDirectories(Path.of("target/site")).resolve("icon"+n+".png").toFile());
  }
  BufferedImage image=new BufferedImage(1024,1024,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g=image.createGraphics();
  g.setFont(new Font("SansSerif",Font.BOLD,36));
  g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  FontMetrics m=g.getFontMetrics();
  String abc="";
  for(char c=32;c<127;c++)abc+=c;
  for(char c='А';c<='я';c++)abc+=c;
  abc+="ёЁәӘөӨүҮҗҖңҢһҺ°·×−";
  StringBuilder b=new StringBuilder("info face=\"Sans\" size=36 padding=0,0,0,0 spacing=1,1\ncommon lineHeight=46 base=36 scaleW=1024 scaleH=1024 pages=1 packed=0\npage id=0 file=\"ui.png\"\nchars count="+abc.length()+"\n");
  for(int k=0;k<abc.length();k++){
   char c=abc.charAt(k);int x=k%18*56,y=k/18*52;
   g.drawString(""+c,x+3,y+38);
   b.append("char id="+(int)c+" x="+x+" y="+y+" width=54 height=50 xoffset=-3 yoffset=0 xadvance="+m.charWidth(c)+" page=0 chnl=15\n");
  }
  g.dispose();ImageIO.write(image,"png",out.resolve("ui.png").toFile());Files.writeString(out.resolve("ui.fnt"),b);
 }
 // Both panels use the same terrain and plan coordinates. Heights in metres.
 static double hill(double u,double v){
  double a=(u-.32)/.193,b=(v-.43)/.30,c=(u-.73)/.165,d=(v-.52)/.28;
  return 41*Math.exp(-a*a-b*b)+29*Math.exp(-c*c-d*d);
 }
 static int px(double u,double v){return (int)Math.round(131+800*u-104*v);}
 static int py(double u,double v,boolean map){
  return (int)Math.round((map?34:498)+260*v-(map?0:5*hill(u,v)));
 }
 static void projection(Path out)throws IOException{
  BufferedImage img=new BufferedImage(960,824,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=img.createGraphics();
  g.setColor(new Color(0xe5f4ef));g.fillRect(0,0,960,824);
  for(boolean map:new boolean[]{true,false}){
   for(int j=0;j<=1100;j++){
    double v=j/1100.;
    for(int i=0;i<=800;i++){
     double u=i/800.,h=hill(u,v);
     int x=px(u,v),y=py(u,v,map);
     double du=hill(u+.005,v)-hill(u-.005,v),dv=hill(u,v+.005)-hill(u,v-.005);
     double light=Math.max(-1,Math.min(1,(du+.6*dv)*.65));
     int color=map?0xfffbea:((int)(146+1.8*h+40*light)<<16)|((int)(193+.6*h+33*light)<<8)|(int)(116+.65*h+31*light);
     double delta=Math.abs(h-5*Math.round(h/5));
     if(h>3&&delta<Math.max(.08,Math.hypot(du,dv)*.39))color=map?0xa45926:0x754321;
     if(!map&&(i==0||j==1100||i==800)){
      g.setColor(new Color(0x936849));g.fillRect(x,y,2,540+(int)(260*v)-y);
     }
     for(int k=0;k<3;k++)img.setRGB(x,y+k,color);
    }
   }
  }
  g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  double[][] points={{.20,.61},{.74,.63},{.477,.75}};
  for(int i=0;i<points.length;i++){
   double u=points[i][0],v=points[i][1];
   int x=px(u,v),y=py(u,v,false),top=py(u,v,true);
   Color accent=new Color(i==2?0x006ea2:0xb21673);
   g.setColor(accent);g.setStroke(new BasicStroke(4,0,0,1,new float[]{10,9},0));
   g.drawLine(x,top+23,x,y-4);
   g.setStroke(new BasicStroke(7,1,1));
   if(i<2)g.drawOval(x-24,top-24,48,48);
   else g.fillPolygon(new int[]{x,x-22,x+22},new int[]{top-31,top+17,top+17},3);
   g.setColor(new Color(0x44202e21,true));g.fillOval(x-22,y-6,70,14);
   g.setColor(new Color(0x18333c));
   if(i<2){
    g.drawLine(x,y,x,y-76);
    g.setColor(Color.WHITE);g.fillRect(x-27,y-80,54,49);
    g.setColor(new Color(0xff5421));g.fillPolygon(new int[]{x-27,x+27,x+27},new int[]{y-31,y-80,y-31},3);
    g.setColor(new Color(0xbd3d1a));g.fillPolygon(new int[]{x+27,x+38,x+38,x+27},new int[]{y-80,y-72,y-35,y-31},4);
    g.setColor(new Color(0xfffbea));g.fillOval(x+24,top-46,39,40);g.setColor(accent);g.setFont(new Font("SansSerif",Font.BOLD,36));g.drawString(""+(i+1),x+31,top-13);
   }else{
    g.setStroke(new BasicStroke(12,1,1));g.drawLine(x,y-40,x-13,y-3);g.drawLine(x,y-40,x+14,y-4);
    g.drawLine(x-15,y-68,x-25,y-41);g.drawLine(x+15,y-68,x+25,y-44);
    g.setColor(accent);g.fillRoundRect(x-19,y-79,38,48,17,17);
    g.setColor(new Color(0xffca98));g.fillOval(x-14,y-103,28,29);
    g.setColor(new Color(0x16313d));g.fillArc(x-16,y-105,32,28,0,180);
   }
  }
  g.dispose();
  // Power-of-two texture for mipmaps on WebGL 1 and GLES 2.
  BufferedImage texture=new BufferedImage(1024,1024,BufferedImage.TYPE_INT_RGB);
  Graphics2D dest=texture.createGraphics();
  dest.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
  dest.drawImage(img,0,0,1024,1024,null);dest.dispose();
  ImageIO.write(texture,"png",out.resolve("projection.png").toFile());
 }
}
