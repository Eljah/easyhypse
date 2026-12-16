package org.easyhypse.client;
import com.badlogic.gdx.backends.gwt.*;
import org.easyhypse.game.Course;
public class Web extends GwtApplication {
 public GwtApplicationConfiguration getConfig(){
  GwtApplicationConfiguration c=new GwtApplicationConfiguration(true);
  c.padHorizontal=c.padVertical=0; c.disableAudio=true; c.antialiasing=true; return c;
 }
 public Course createApplicationListener(){return new Course();}
}
