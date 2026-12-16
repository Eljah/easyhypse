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
  Course game=Boolean.getBoolean("easyhypse.smoke")?new Course(){
   int frames;
   @Override public void render(){
    super.render();
    if(++frames==12){
     int error=com.badlogic.gdx.Gdx.gl.glGetError();
     if(error!=0)throw new IllegalStateException("OpenGL error "+error);
     System.out.println("Rendered 12 frames");
     com.badlogic.gdx.Gdx.app.exit();
    }
   }
  }:new Course();
  new Lwjgl3Application(game,c);
 }
}
