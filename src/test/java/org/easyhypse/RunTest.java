package org.easyhypse;
import org.easyhypse.game.Run;
import org.junit.Test;
import static org.junit.Assert.*;
public class RunTest {
 @Test public void scoring(){
  for(int i=0;i<4;i++){
   Run r=new Run();r.toggle(Run.POSITION);r.reset();
   assertFalse(r.canSubmit());
   r.step(.1f,1,0);
   if(i!=0){r.toggle(1<<(i-1));r.toggle(1<<(i-1));}
   for(int k=0;k<6000&&!r.finished();k++){
    r.yaw=(float)Math.atan2(r.X[r.next]-r.x,r.z-r.Z[r.next]);
    r.step(.1f,1,0);
   }
   assertTrue(r.finished());
   assertEquals(i==0,r.canSubmit());
   assertEquals(i==0?700:0,r.points());
   r.reset();assertTrue(r.eligible());
  }
 }
 @Test public void noSkipping(){
  Run r=new Run();r.x=r.X[2];r.z=r.Z[2];r.step(.1f,1,0);
  assertEquals(1,r.next);
 }
 @Test public void courses() throws Exception {
  String grid=java.nio.file.Files.readString(java.nio.file.Path.of("assets/uslon.txt"));
  Run r=new Run(42);
  for(int n=0;n<1000;n++){
   int e=r.east,s=r.south;
   r.reset();
   assertTrue(Math.abs(e-r.east)+Math.abs(s-r.south)>=12);
   for(int i=0;i<8;i++){
    int x=r.X[i],z=r.Z[i];
    assertTrue(x>=8&&x<=72&&z>=8&&z<=72);
    assertTrue(grid.charAt((40+r.south+z)*161+40+r.east+x)-1024>460);
    for(int j=0;j<i;j++)assertTrue(Math.hypot(x-r.X[j],z-r.Z[j])>6);
   }
  }
 }
}
