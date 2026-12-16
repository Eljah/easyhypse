import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.io.*;
import java.util.zip.*;
import javax.imageio.ImageIO;
class Assets {
 public static void main(String[] args)throws Exception{
  Path out=Files.createDirectories(Path.of("assets"));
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
}
