package dev.tenrings;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.opengl.GL32C.*;
import static org.lwjgl.system.MemoryUtil.*;

/** Opt-in, test-build-only offline capture. Draw no HUD or desktop pixels. */
@Mod.EventBusSubscriber(modid=TenRings.ID,value=Dist.CLIENT)
public final class Lab {
    private static final String out=System.getProperty("tenrings.lab");
    private static final int W=1920,H=1080;
    private static final int[] SHOTS={15,82,83,93,101,111,118,131,157,184,216,232,248,271,285,310,312,332,346,378,401,410,425,441,459,473,521,560,613,670,671,688,697,708,755};
    private static int post;
    private static long tick;
    private static int count;
    private static float sum,worst;
    /** Real frame times against the film clock, for performance runs. */
    @SubscribeEvent public static void pace(TickEvent.RenderTickEvent e)throws Exception{
        if(e.phase!=TickEvent.Phase.END||!Boolean.getBoolean("tenrings.profile"))return;
        long now=System.nanoTime();float ms=(now-tick)*1e-6f;tick=now;
        sum+=ms;worst=Math.max(worst,ms);
        if(++count<20&&sum<500)return;
        var own=RingsClient.class.getDeclaredField("own");own.setAccessible(true);
        var width=RingsClient.class.getDeclaredField("sharp");width.setAccessible(true);
        Object show=own.get(null);float at=-1;
        if(show!=null){var f=show.getClass().getDeclaredField("frame");f.setAccessible(true);at=f.getFloat(show);}
        System.out.printf(java.util.Locale.ROOT,"TR_PACE %.0f %.1f %.1f %d%n",at,sum/count,worst,width.getInt(null));
        count=0;sum=worst=0;
    }
    private static final int START=Integer.getInteger("tenrings.captureStart",919);
    private static int target,buffer,frame,warmup;
    private static ByteBuffer raw;
    private static byte[] data;
    private static Process encoder;
    private static Stage stage;
    private static PlayerCast player;
    private static boolean done;
    // Optional live pass reads only the game framebuffer, at the actual
    // client clock. Keep the offline 1080p film independent of server TPS.
    // Stand somewhere else and watch the caster, exactly as a second player would.
    private static net.minecraft.world.entity.decoration.ArmorStand watcher;
    private static final String VIEWS=System.getProperty("tenrings.views");
    @SubscribeEvent public static void watch(net.minecraftforge.event.TickEvent.RenderTickEvent e){
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(VIEWS==null||mc.level==null||mc.player==null||e.phase!=net.minecraftforge.event.TickEvent.Phase.START)return;
        float clock=RingsClient.playback();
        if(clock<0&&watcher==null)return;
        if(watcher==null)watcher=new net.minecraft.world.entity.decoration.ArmorStand(mc.level,0,0,0);
        String pick=null;
        for(String s:VIEWS.split(";"))if(clock<0||Float.parseFloat(s.substring(0,s.indexOf(':')))<=clock)pick=s;
        String[] q=pick.substring(pick.indexOf(':')+1).split(",");
        double x=Double.parseDouble(q[0]),y=Double.parseDouble(q[1])-watcher.getEyeHeight(),z=Double.parseDouble(q[2]);
        watcher.setPos(x,y,z);watcher.xo=watcher.xOld=x;watcher.yo=watcher.yOld=y;watcher.zo=watcher.zOld=z;
        watcher.setYRot(Float.parseFloat(q[3]));watcher.setXRot(Float.parseFloat(q[4]));watcher.yRotO=watcher.getYRot();watcher.xRotO=watcher.getXRot();
        watcher.yHeadRot=watcher.yHeadRotO=watcher.getYRot();
        if(mc.getCameraEntity()!=watcher)mc.setCameraEntity(watcher);
        mc.options.hideGui=true;
    }
    private static void live(){
        float clock=RingsClient.playback();
        if(done||clock<START&&encoder==null)return;
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),pack=glGetInteger(GL_PACK_ALIGNMENT);
        try{
            var screen=net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
            int w=screen.width,h=screen.height;
            if(encoder==null){
                Path path=Path.of(out);Files.createDirectories(path);
                raw=memAlloc(w*h*3);data=new byte[w*h*3];
                encoder=new ProcessBuilder("ffmpeg","-v","error","-y","-f","rawvideo","-pix_fmt","rgb24",
                    "-s",w+"x"+h,"-r","30","-i","-","-vf","vflip,pad=ceil(iw/2)*2:ceil(ih/2)*2","-c:v","libx264","-threads","2",
                    "-crf","15","-preset","veryfast","-pix_fmt","yuv420p","-movflags","+faststart",
                    path.resolve("Ten-Rings-V16-World.mp4").toString()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            }
            int until=clock<0?frame+1:(int)clock-START+1;
            if(until>frame&&w*h*3==data.length){
                glBindFramebuffer(GL_READ_FRAMEBUFFER,glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING));
                glPixelStorei(GL_PACK_ALIGNMENT,1);
                glReadPixels(0,0,w,h,GL_RGB,GL_UNSIGNED_BYTE,raw);raw.get(0,data);
                while(frame<until){encoder.getOutputStream().write(data);frame++;}
            }
            if(clock<0&&++post>=Integer.getInteger("tenrings.after",84)){
                done=true;
                encoder.getOutputStream().close();
                if(encoder.waitFor()!=0)throw new IOException("live ffmpeg");
                Files.writeString(Path.of(out,"done"),""+frame);
            }
        }catch(Exception ex){done=true;ex.printStackTrace();}
        finally{
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);glPixelStorei(GL_PACK_ALIGNMENT,pack);
            if(done){if(raw!=null)memFree(raw);if(encoder!=null&&encoder.isAlive())encoder.destroy();}
        }
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void onFrame(RenderLevelStageEvent event){
        if(done||out==null||event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL||warmup++<24)return;
        if(Boolean.getBoolean("tenrings.live")){live();return;}
        int draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int rb=glGetInteger(GL_RENDERBUFFER_BINDING),pack=glGetInteger(GL_PACK_ALIGNMENT);
        int[] vp=new int[4];glGetIntegerv(GL_VIEWPORT,vp);
        try{
            Path path=Path.of(out);Files.createDirectories(path);
            boolean still=Boolean.getBoolean("tenrings.stills");
            if(stage==null){
                stage=new Stage();player=new PlayerCast();
                target=glGenFramebuffers();buffer=glGenRenderbuffers();
                glBindFramebuffer(GL_FRAMEBUFFER,target);glBindRenderbuffer(GL_RENDERBUFFER,buffer);
                glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,W,H);
                glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,buffer);
                if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IOException("lab framebuffer");
                data=new byte[W*H*3];raw=memAlloc(data.length);
                if(!still)encoder=new ProcessBuilder("ffmpeg","-v","error","-y","-f","rawvideo","-pix_fmt","rgb24",
                    "-s","1920x1080","-r","30","-i","-","-vf","vflip","-c:v","libx264","-threads","4","-crf","15",
                    "-preset","veryfast","-pix_fmt","yuv420p","-movflags","+faststart",path.resolve("Ten-Rings-V16.mp4").toString())
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            }
            glBindFramebuffer(GL_FRAMEBUFFER,target);glViewport(0,0,W,H);glPixelStorei(GL_PACK_ALIGNMENT,1);
            for(int k=0;k<3&&!done;k++){
                int f=still?SHOTS[frame]:frame;
                float motion=Orbit.playhead(f);
                player.cinema(stage,motion);
                stage.draw(motion,W,H,null,0,0,1);
                glReadPixels(0,0,W,H,GL_RGB,GL_UNSIGNED_BYTE,raw);raw.get(0,data);
                if(still){
                    BufferedImage image=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
                    int j=0;
                    for(int y=H-1;y>=0;y--)for(int x=0;x<W;x++)
                        image.setRGB(x,y,((data[j++]&255)<<16)|((data[j++]&255)<<8)|(data[j++]&255));
                    ImageIO.write(image,"png",path.resolve(f+".png").toFile());
                }else encoder.getOutputStream().write(data);
                frame++;
                if(frame%60==0)System.out.println("RINGS FRAME "+frame);
                if(frame==(still?SHOTS.length:Orbit.MOVIE)){
                    done=true;
                    if(encoder!=null){
                        encoder.getOutputStream().close();
                        if(encoder.waitFor()!=0)throw new IOException("ffmpeg");
                    }
                    Files.writeString(path.resolve("done"),""+frame);
                }
            }
        }catch(Exception ex){done=true;ex.printStackTrace();}
        finally{
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glBindRenderbuffer(GL_RENDERBUFFER,rb);glViewport(vp[0],vp[1],vp[2],vp[3]);glPixelStorei(GL_PACK_ALIGNMENT,pack);
            if(done){
                if(raw!=null)memFree(raw);
                if(stage!=null)stage.close();
                if(encoder!=null&&encoder.isAlive())encoder.destroy();
                glDeleteFramebuffers(target);glDeleteRenderbuffers(buffer);
            }
        }
    }
}
