package org.easyhypse.client;
import com.badlogic.gdx.backends.gwt.*;
import org.easyhypse.game.Course;
import org.easyhypse.game.Immersive;
import com.badlogic.gdx.Gdx;
import com.google.gwt.webgl.client.WebGLRenderingContext;
public class Web extends GwtApplication {
 public GwtApplicationConfiguration getConfig(){
  GwtApplicationConfiguration c=new GwtApplicationConfiguration(true);
  c.padHorizontal=c.padVertical=0; c.disableAudio=true; c.antialiasing=true; return c;
 }
 private static native void sync(int n) /*-{ $wnd.localize(n); }-*/;
 private static native String read() /*-{
  try{
   var items=$doc.cookie.split(';');
   for(var i=0;i<items.length;i++){
    var v=items[i].trim();
    if(v.indexOf("easyResults=")===0)return decodeURIComponent(v.substring(12));
   }
  }catch(e){}
  return "";
 }-*/;
 private static native void write(String data) /*-{
  $doc.cookie="easyResults="+encodeURIComponent(data)+"; Path="+$wnd.location.pathname.slice(0,$wnd.location.pathname.lastIndexOf("/")+1)+"; SameSite=Lax; Max-Age="+(data?31536000:0)+($wnd.location.protocol==="https:"?"; Secure":"");
 }-*/;
 private static class BrowserGame extends Immersive {
  private boolean presenting;
  @Override public void create(){
   super.create();
   connect(((GwtGraphics)Gdx.graphics).getContext(),frameData);
  }
  @Override public void render(){if(!presenting)super.render();}
  @Override protected native void exitVR() /*-{ $wnd.setTimeout($wnd.easyExitVR,0); }-*/;
  private void toggle(boolean on){presenting=on;recenter();pause();}
  private native void connect(WebGLRenderingContext gl,float[] data) /*-{
   var game=this;
   if($wnd.easyXR)$wnd.easyXR(gl,data,
    $entry(function(){game.@org.easyhypse.game.Immersive::beginFrame()();}),
    $entry(function(i){game.@org.easyhypse.game.Immersive::eye(I)(i);}),
    $entry(function(on){game.@org.easyhypse.client.Web.BrowserGame::toggle(Z)(on);}));
  }-*/;

  protected String readHistory(){return read();}
  protected void writeHistory(String data){write(data);}
  protected void title(String area){super.title(area);sync(lang);}
 }
 public Course createApplicationListener(){return new BrowserGame();}
}
