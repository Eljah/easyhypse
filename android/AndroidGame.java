package org.easyhypse;
import android.os.Bundle;
import com.badlogic.gdx.backends.android.*;
import org.easyhypse.game.Course;
public final class AndroidGame extends AndroidApplication {
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);
  AndroidApplicationConfiguration config=new AndroidApplicationConfiguration();
  config.disableAudio=true;
  config.useAccelerometer=config.useCompass=false;
  config.useImmersiveMode=true;
  config.depth=24;
  initialize(new Course(),config);
 }
}
