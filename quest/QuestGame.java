package org.easyhypse.quest;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.*;
import org.easyhypse.game.Immersive;

/** Keep all OpenXR and GL work on the libGDX rendering thread. */
public final class QuestGame extends AndroidApplication {
 static {System.loadLibrary("openxr_loader");System.loadLibrary("easyxr");}
 private native void setup();
 private native int waitFrame(float[] frame);
 private native void acquire(int eye);
 private native void release(int eye);
 private native void submit();
 private native void shutdown();
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);
  AndroidApplicationConfiguration c=new AndroidApplicationConfiguration();
  c.disableAudio=true;c.useAccelerometer=c.useCompass=false;
  c.useImmersiveMode=true;c.useGL30=true;c.depth=24;
  initialize(new Immersive(){
   boolean ready;
   @Override protected void exitVR(){QuestGame.this.finish();}
   @Override public void render(){
    if(!ready){setup();recenter();ready=true;}
    int status=waitFrame(frameData);
    if(status<0){finish();return;}
    if(status==0)return;
    beginFrame();
    for(int i=0;i<2;i++){acquire(i);eye(i);release(i);}
    submit();
   }
   @Override public void pause(){super.pause();if(ready){shutdown();ready=false;}}
   @Override public void dispose(){pause();super.dispose();}
  },c);
 }
}
