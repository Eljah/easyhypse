package org.easyhypse.desktop;
import com.badlogic.gdx.backends.lwjgl3.*;
import org.easyhypse.game.Course;
public class Desktop {
 public static void main(String[] args){
  Lwjgl3ApplicationConfiguration c=new Lwjgl3ApplicationConfiguration();
  c.setTitle("Easyhypse · Верхний Услон");
  c.setWindowedMode(1200,720);
  c.setBackBufferConfig(8,8,8,8,24,0,4);
  c.useVsync(true);
  c.disableAudio(true);
  new Lwjgl3Application(new Course(),c);
 }
}
