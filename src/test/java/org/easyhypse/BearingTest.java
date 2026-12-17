package org.easyhypse;

import org.easyhypse.game.Bearing;
import org.easyhypse.game.Run;
import org.junit.Test;
import static org.junit.Assert.*;

public class BearingTest {
 private final Run r=new Run(42);
 private final Bearing b=new Bearing();

 @Test public void clockwiseFromNorth(){
  r.X[1]=r.Z[1]=40;
  for(int angle=0;angle<360;angle++){
   double a=Math.toRadians(angle);
   b.select(r,40-15*(float)Math.sin(a),40+15*(float)Math.cos(a));
   assertTrue(b.visible);assertEquals(angle,b.degrees);
  }
  b.select(r,40,40);assertEquals(-1,b.degrees);
  b.select(r,40.01f,60);assertEquals(0,b.degrees);
 }
 @Test public void bothEyesUseOneVisualIntersection(){
  b.project(r,0,0,.50f,.0576f,.0288f,.10f,.288f);
  assertTrue(b.visible);assertEquals(60,b.x,.001f);assertEquals(30,b.z,.001f);
  b.project(r,0,0,.5f,0,0,.21f,.288f);assertFalse(b.visible);
  b.project(r,0,0,.5f,.20f,0,0,.288f);assertFalse(b.visible);
  b.project(r,0,0,.5f,0,0,0,.288f);
  assertTrue(b.visible);assertEquals(40,b.x,.001f);assertEquals(40,b.z,.001f);
 }
 @Test public void nextControlAndScoring(){
  r.aids=0;r.reset();assertEquals(Run.BUTTERFLY,r.layout);
  for(int i=1;i<=7;i++){
   b.select(r,r.X[i]-1,r.Z[i]);
   assertEquals(90,b.degrees);assertEquals(i,r.next);assertTrue(r.eligible());
   r.x=r.X[i];r.z=r.Z[i];r.step(.01f,0,1);
  }
  b.select(r,0,0);assertFalse(b.visible);assertEquals(700,r.points());assertTrue(r.canSubmit());
 }
}
