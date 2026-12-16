// WebXR owns frame timing while the headset is presenting. Java owns the game.
(() => {
 const button=document.getElementById("enterXR"), note=document.getElementById("xrNote");
 const xr=navigator.xr;
 let supported=false, driver=null, session=null;
 window.easyExitVR=()=>{if(session)session.end().catch(error);};
 function ready(){button.hidden=!(supported&&driver);}
 if(xr)xr.isSessionSupported("immersive-vr").then(v=>{supported=v;ready()}).catch(()=>{});
 window.easyXR=(gl,data,begin,eye,reset)=>{
  driver={gl,data,begin,eye,reset};ready();
 };
 function error(e){
  console.error("Easyhypse XR",e);
  note.textContent=({ru:"Не удалось открыть VR",tt:"VR ачылмады",en:"Could not open VR"}[document.documentElement.lang])+" · "+e.name;
  note.hidden=false;
  setTimeout(()=>note.hidden=true,8000);
 }
 function pose(out,n,t){
  const p=t.position,q=t.orientation;
  out[n]=p.x;out[n+1]=p.y;out[n+2]=p.z;
  out[n+3]=q.x;out[n+4]=q.y;out[n+5]=q.z;out[n+6]=q.w;
 }
 button.onclick=async()=>{
  if(session||!driver)return;
  const {gl,data:a,begin,eye,reset}=driver;
  let s;
  try{
   s=await xr.requestSession("immersive-vr");
   session=s;button.hidden=true;
   s.addEventListener("end",()=>{
    session=null;gl.bindFramebuffer(gl.FRAMEBUFFER,null);
    gl.viewport(0,0,gl.drawingBufferWidth,gl.drawingBufferHeight);
    reset(false);ready();
   });
   await gl.makeXRCompatible();
   const layer=new XRWebGLLayer(s,gl,{alpha:false,depth:true,antialias:false,framebufferScaleFactor:.82});
   s.updateRenderState({baseLayer:layer,depthNear:.035,depthFar:4800});
   const space=await s.requestReferenceSpace("local");
   let last=0;
   space.addEventListener("reset",()=>reset(true));
   reset(true);
   function render(t,frame){
    if(session!==s)return;
    try{
     const h=frame.getViewerPose(space);
     if(h&&h.views.length===2){
      a[18]=last?(t-last)/1000:0;last=t;
      a[0]=a[1]=a[2]=a[19]=0;
      a[3]=s.visibilityState==="visible"?0:4;
      for(const src of s.inputSources){
       if(!src.gripSpace||src.handedness==="none")continue;
       const left=src.handedness==="left", grip=frame.getPose(src.gripSpace,space);
       if(grip){pose(a,left?4:11,grip.transform);a[3]|=left?1:2;}
       const pad=src.gamepad;
       if(!pad||s.visibilityState!=="visible")continue;
       const hit=i=>pad.buttons[i]?.pressed;
       if(left){a[0]=-(pad.axes[3]||0);a[19]=pad.axes[2]||0;}
       else a[1]=pad.axes[2]||0;
       if(hit(4))a[2]|=left?4:1;
       if(hit(5))a[2]|=left?8:2;
       if(hit(1))a[2]|=left?32:16;
       if(hit(3))a[2]|=left?64:256;
       if(hit(0))a[2]|=left?512:128;
      }
      h.views.forEach((v,i)=>{
       const n=20+23*i;pose(a,n,v.transform);
       for(let j=0;j<16;j++)a[n+7+j]=v.projectionMatrix[j];
      });
      begin();
      gl.bindFramebuffer(gl.FRAMEBUFFER,layer.framebuffer);
      gl.disable(gl.SCISSOR_TEST);gl.depthMask(true);
      gl.clearColor(.56,.79,.94,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
      h.views.forEach((v,i)=>{
       const r=layer.getViewport(v);
       gl.viewport(r.x,r.y,r.width,r.height);eye(i);
      });
      gl.bindFramebuffer(gl.FRAMEBUFFER,null);
     }
     s.requestAnimationFrame(render);
    }catch(e){error(e);s.end();}
   }
   s.requestAnimationFrame(render);
  }catch(e){error(e);if(s)await s.end().catch(()=>{});else ready();}
 };

})();
