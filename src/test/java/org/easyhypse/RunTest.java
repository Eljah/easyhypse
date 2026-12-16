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
    r.yaw=(float)Math.atan2(Run.X[r.next]-r.x,r.z-Run.Z[r.next]);
    r.step(.1f,1,0);
   }
   assertTrue(r.finished());
   assertEquals(i==0,r.canSubmit());
   assertEquals(i==0?700:0,r.points());
   r.reset();assertTrue(r.eligible());
  }
 }
 @Test public void noSkipping(){
  Run r=new Run();r.x=Run.X[2];r.z=Run.Z[2];r.step(.1f,1,0);
  assertEquals(1,r.next);
 }
}
