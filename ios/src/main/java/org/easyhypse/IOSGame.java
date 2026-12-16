package org.easyhypse;
import com.badlogic.gdx.backends.iosrobovm.*;
import org.robovm.apple.uikit.*;
import org.robovm.objc.autorelease.AutoreleasePool;
import org.easyhypse.game.Course;
public class IOSGame extends IOSApplication.Delegate {
 @Override protected IOSApplication createApplication(){
  return new IOSApplication(new Course(),new IOSApplicationConfiguration());
 }
 public static void main(String[] args){
  try(AutoreleasePool pool=new AutoreleasePool()){
   UIApplication.main(args,null,IOSGame.class);
  }
 }
}
