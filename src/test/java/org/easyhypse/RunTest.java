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
    for(int j=0;j<i;j++)if(r.physical(j)!=r.physical(i))assertTrue(Math.hypot(x-r.X[j],z-r.Z[j])>6);
   }
  }
 }
 @Test public void localResults(){
  org.easyhypse.game.History history=new org.easyhypse.game.History();
  Run r=new Run(15);
  history.finish(r);assertEquals(0,history.size());
  for(int i=0;i<25;i++){
   r.aids=i%2;r.reset();r.next=8;r.time=100+i;history.finish(r);
  }
  String stored=history.encode();
  history.clear();assertEquals("",history.encode());
  history.load("error|bad:100|"+stored);
  assertEquals(20,history.size());assertEquals(124,history.time(0));assertEquals(105,history.time(19));
  assertEquals(700,history.points(0));assertEquals(0,history.points(1));
 }
 @Test public void butterflyAndPenalty(){
  Run r=new Run(12);r.toggle(Run.POSITION);r.reset();
  assertEquals(Run.BUTTERFLY,r.layout);
  r.x=r.X[2];r.z=r.Z[2];r.step(.01f,0,1);r.step(.01f,0,1);
  assertEquals(1,r.penalties);assertEquals(30.02f,r.time,.001f);assertEquals(1,r.next);
  r.x=r.X[0];r.z=r.Z[0];r.step(.01f,0,1);
  r.x=r.X[2];r.z=r.Z[2];r.step(.01f,0,1);
  assertEquals(2,r.penalties);
  for(int i=1;i<=7;i++){
   r.x=r.X[i];r.z=r.Z[i];r.step(.01f,0,1);r.step(.01f,0,1);
   assertEquals(i+1,r.next);assertEquals(2,r.penalties);
  }
  assertTrue(r.canSubmit());r.reset();assertEquals(0,r.penalties);
  assertEquals(Run.ZIGZAG,r.layout);
 }
 private static void visit(Run r,int i){
  r.x=r.X[i];r.z=r.Z[i];r.step(.1f,0,1);
 }
 @Test public void revisitingLastPunchIsFreeOnEveryCourse(){
  Run r=new Run(42);r.aids=0;
  for(int course=0;course<3;course++){
   r.reset();
   for(int i=1;i<7;i++){
    visit(r,i);
    for(int repeat=0;repeat<2;repeat++){
     visit(r,0);
     float time=r.time;
     visit(r,i);
     assertEquals(time+.1f,r.time,.001f);
     assertEquals(0,r.penalties);
     assertEquals(i+1,r.next);
     assertEquals(i*100,r.points());
    }
   }
   visit(r,7);assertTrue(r.canSubmit());assertEquals(0,r.penalties);
  }
 }
 @Test public void exemptionMovesToMostRecentPunch(){
  Run r=new Run(42);
  visit(r,1);visit(r,2);visit(r,1);
  assertEquals(1,r.penalties);assertEquals(30.3f,r.time,.001f);
  visit(r,2);assertEquals(1,r.penalties);assertEquals(3,r.next);
 }
}
