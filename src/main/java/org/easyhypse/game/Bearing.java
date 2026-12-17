package org.easyhypse.game;

/** Map coordinates are east and south. The selected origin never uses the runner position. */
public final class Bearing {
 public boolean visible;
 public float x,z;
 public int degrees;
 public void select(Run r,float east,float south){
  visible=false;
  if(r.finished()||east<0||east>80||south<0||south>80)return;
  x=east;z=south;
  float dx=r.X[r.next]-x,north=z-r.Z[r.next];
  degrees=dx*dx+north*north<.0001f?-1:
   ((int)Math.round(Math.atan2(dx,north)*180/Math.PI)+360)%360;
  visible=true;
 }
 // Project from the midpoint between eyes through the dial in paper-local metres.
 // Both eyes use this same point. Reject distant alignments and centres off the map.
 public void project(Run r,float eyeX,float eyeY,float eyeZ,float cx,float cy,float cz,float width){
  visible=false;
  if(Math.abs(cz)>.16f||eyeZ-cz<.03f)return;
  float t=eyeZ/(eyeZ-cz);
  select(r,40+80*(eyeX+t*(cx-eyeX))/width,40-80*(eyeY+t*(cy-eyeY))/width);
 }
}
