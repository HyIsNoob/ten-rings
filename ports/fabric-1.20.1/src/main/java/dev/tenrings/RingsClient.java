package dev.tenrings;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import java.util.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.CloudStatus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import static org.lwjgl.opengl.GL32C.*;

public final class RingsClient {
    static final KeyMapping VIEW=new KeyMapping("key.tenrings.view",GLFW.GLFW_KEY_V,"key.categories.gameplay");
    private static final class Show {
        final TenRings.Cast cast;
        final RingsAudio audio;
        final Scar scar;
        float frame;
        boolean hit,pressed;
        Show(TenRings.Cast packet){
            cast=packet;
            Vec3 at=packet.target();
            scar=packet.preview()?null:new Scar(at.x,at.y,at.z,packet.yaw(),packet.id());
            audio=new RingsAudio(packet);
            hit=packet.burst();
            frame=hit?Math.max(769,packet.age()*1.5f):Math.min(768,packet.age()*1.5f);
        }
    }
    private static final Map<UUID,Show> shows=new LinkedHashMap<>();
    // The wound outlives the cast that made it.
    private static final ArrayDeque<Scar> scars=new ArrayDeque<>();
    private static void open(Show show){
        if(show.scar==null)return;
        show.scar.press(show.frame);
        if(show.hit&&!show.scar.burst){show.scar.burst=true;show.scar.age=Math.max(0,(show.frame-769)/30);}
        if(scars.contains(show.scar))return;
        scars.addLast(show.scar);
        if(scars.size()>3)scars.removeFirst().close();
    }
    private static ClientLevel world;
    private static Show own;
    private static boolean cinema, left;
    private static int sharp=1920;
    private static float pace=1/60f;
    private static long lastFrame;
    private static Matrix4f view;
    static float playback(){
        if(own!=null)return own.frame;
        return shows.isEmpty()?-1:shows.values().iterator().next().frame;
    }
    // Sample the terrain before vanilla clouds write their own depth.
    // Never change the user's graphics options or the world's weather.
    private static int opaqueDepth, depthWidth, depthHeight, frameDepth;
    private static void beforeClouds(Minecraft mc){
        var target=mc.getMainRenderTarget();
        frameDepth=target.getDepthTextureId();
        if(cinema||mc.options.getCloudsType()==CloudStatus.OFF||target.width<1||target.height<1)return;
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int bound=glGetInteger(GL_TEXTURE_BINDING_2D);
        try{
            if(opaqueDepth==0)opaqueDepth=glGenTextures();
            glBindFramebuffer(GL_READ_FRAMEBUFFER,target.frameBufferId);
            glBindTexture(GL_TEXTURE_2D,opaqueDepth);
            if(depthWidth!=target.width||depthHeight!=target.height){
                depthWidth=target.width;depthHeight=target.height;
                glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,depthWidth,depthHeight,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,0L);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            }
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,depthWidth,depthHeight);
            frameDepth=opaqueDepth;
        }finally{
            glBindTexture(GL_TEXTURE_2D,bound);
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
        }
    }
    private static Stage renderer;
    private static final PlayerCast PLAYER=new PlayerCast();
    static void receive(TenRings.Cast cast){
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null)return;
        if(world!=mc.level)clear();
        boolean self=mc.player.getUUID().equals(cast.owner());
        Show old=shows.get(cast.owner());
        if(cast.age()<0){
            if(old!=null&&old.cast.id()==cast.id())remove(old);
            return;
        }
        if(!self&&(cast.preview()||!Settings.nearby))return;
        if(old!=null&&old.cast.id()==cast.id()){
            if(cast.burst()&&!old.hit){old.hit=true;old.frame=769;open(old);}
            return;
        }
        world=mc.level;
        if(old!=null)remove(old);
        if(shows.isEmpty())lastFrame=0;
        Show show=new Show(cast);
        shows.put(cast.owner(),show);
        if(show.hit)open(show);
        if(self){sharp=1920;pace=1/60f;own=show;left=false;cinema=Settings.film;}
    }
    public static boolean hideHud(){return cinema&&Minecraft.getInstance().screen==null;}
    public static boolean press(int key,int scan,int action){
        var mc=Minecraft.getInstance();
        if(!cinema||own==null||action!=GLFW.GLFW_PRESS||mc.screen!=null)return false;
        if(key==GLFW.GLFW_KEY_ESCAPE){leave();return true;}
        if(!own.pressed&&mc.options.keyShift.matches(key,scan))dismiss();
        return false;
    }
    private static void clear(){
        for(Show show:shows.values())show.audio.close();
        for(Scar scar:scars)scar.close();
        scars.clear();shows.clear();world=null;own=null;view=null;releaseHud();
    }
    private static void remove(Show show){
        show.audio.leave();
        shows.remove(show.cast.owner(),show);
        if(own==show){own=null;releaseHud();}
    }
    private static final ArrayDeque<AdvancementToast> waiting=new ArrayDeque<>();
    public static boolean defer(AdvancementToast toast){
        if(!cinema)return false;
        waiting.addLast(toast);
        return true;
    }
    private static void releaseHud(){
        cinema=false;
        var mc=Minecraft.getInstance();
        if(mc.level==null)waiting.clear();
        while(!waiting.isEmpty())mc.getToasts().addToast(waiting.removeFirst());
    }
    /** Leave the film but not the cast: the rings play on around a player who can walk again. */
    private static void leave(){
        left=true;releaseHud();
    }
    /** The caster stops dancing after leaving the film. Others see it end once the caster walks off. */
    private static boolean dancing(Show show,AbstractClientPlayer actor){
        return show==own?!left:actor.position().distanceToSqr(show.cast.source())<4;
    }
    private static void dismiss(){
        if(own!=null){TenRings.dismiss(own.cast.id());remove(own);}
    }
    static void tick(){
        var mc=Minecraft.getInstance();
        if(world!=mc.level||mc.player==null)clear();
        if(mc.player!=null&&mc.level!=null){
            if(!mc.player.isAlive()&&own!=null)remove(own);
            while(VIEW.consumeClick()){
                if(mc.screen!=null)continue;
                boolean film=own!=null?!cinema:!Settings.film;
                Settings.film=film;
                Settings.save();
                if(own!=null){if(film){cinema=true;left=false;}else releaseHud();}
                mc.player.displayClientMessage(Component.translatable(film?"tenrings.movie":"tenrings.world"),true);
            }
        }
        if(shows.isEmpty()&&scars.isEmpty()&&opaqueDepth!=0){
            glDeleteTextures(opaqueDepth);
            opaqueDepth=depthWidth=depthHeight=frameDepth=0;
        }
        if(mc.level==null&&renderer!=null){renderer.close();renderer=null;}
    }
    public static boolean holding(ItemStack item){
        // The bands have left the wrists, so the hand has nothing to show until they return.
        return own!=null&&own.frame>98&&Orbit.playhead(own.frame)<1268&&item.getItem() instanceof TenRings.RingsItem;
    }
    public static boolean caster(AbstractClientPlayer player,PlayerRenderer model,PoseStack pose,MultiBufferSource buffers,int light,float part){
        if(cinema)return false;
        Show show=shows.get(player.getUUID());
        return show!=null&&dancing(show,player)&&player.level()==world&&PLAYER.world(player,model,show.cast,Orbit.playhead(show.frame),pose,buffers,light,part);
    }
    static String armor(AbstractClientPlayer player,ItemStack item,String path,EquipmentSlot slot,String type){return path;}
    /** The film covers the screen. Look at the empty sky behind it, so the game neither
     * draws nor rebuilds the land. Look back early enough to have the crater ready. */
    public static boolean away(){return cinema&&own!=null&&own.frame>16&&own.frame<860;}
    /** The blow travels through the ground: pitch, yaw and roll. Follows the vanilla distortion setting. */
    public static float[] shake(Vec3 eye){
        Minecraft mc=Minecraft.getInstance();
        if(cinema||shows.isEmpty()&&scars.isEmpty())return null;
        float power=0,clock=System.nanoTime()/1_000_000%1_000_000/1000f;
        for(Scar scar:scars)if(scar.burst){
            float far=(float)eye.distanceTo(new Vec3(scar.x,scar.y,scar.z));
            power+=(2.3f*(float)Math.exp(-scar.age*.62f)+.55f*(float)Math.exp(-scar.age*.22f))*(1-Orbit.s(60,300,far));
        }
        for(Show show:shows.values()){
            float f=Orbit.playhead(show.frame),far=(float)eye.distanceTo(show.cast.target());
            float land=f<Orbit.LOCK?0:(float)Math.exp(-(f-Orbit.LOCK)*.05f);
            if(!show.cast.preview())for(int tick:Footprint.TICKS)if(show.frame>=tick*1.5f)land+=.75f*(float)Math.exp(-(show.frame-tick*1.5f)*.09f);
            if(f<Orbit.BURST)power+=(.9f*land+.16f*Orbit.s(727,1130,f))*(1-Orbit.s(60,300,far));
        }
        power*=mc.options.screenEffectScale().get().floatValue();
        if(power<.004f||mc.isPaused())return null;
        return new float[]{power*(float)(Math.sin(clock*47)*.6+Math.sin(clock*81+1)*.4),
                power*.7f*(float)(Math.sin(clock*39+2)*.6+Math.sin(clock*73)*.4),power*.8f*(float)Math.sin(clock*33+4)};
    }
    private static Orbit.Camera body(Show show,Vec3 feet){
        float yaw=Orbit.PI-show.cast.yaw()*Orbit.PI/180,scale=.9375f;
        Vector3f eye=Orbit.v((float)-feet.x,(float)-feet.y,(float)-feet.z).rotateY(-yaw).div(scale);
        return new Orbit.Camera(eye,new Matrix4f(view).rotateY(yaw).scale(scale).translate(-eye.x,-eye.y,-eye.z));
    }
    private static Orbit.Camera camera(Show show,float f,WorldRenderContext e){
        var cast=show.cast;
        var actor=world.getPlayerByUUID(cast.owner());
        Vec3 player=actor!=null?actor.getPosition(e.tickDelta()):cast.source();
        float open=Orbit.s(54,79,f)*(1-Orbit.s(1207,1250,f));
        float scale=Orbit.mix(.9375f,1.55f,open);
        float yaw=Orbit.PI-cast.yaw()*Orbit.PI/180;
        // Transform the camera, never the player's position. The lower edge
        // of a loaded ring stays on the server-selected contact plane.
        Vec3 target=cast.target().add(43*scale*Math.sin(yaw),-Orbit.bed(f)*scale,43*scale*Math.cos(yaw));
        if(f>Orbit.FREE)player=player.add(0,-Orbit.ledge(f)*scale,0);
        Vec3 delta=e.camera().getPosition().subtract(player.lerp(target,open));
        Vector3f eye=Orbit.v((float)delta.x,(float)delta.y,(float)delta.z).rotateY(-yaw).div(scale);
        Matrix4f vp=new Matrix4f(view).rotateY(yaw).scale(scale).translate(-eye.x,-eye.y,-eye.z);
        return new Orbit.Camera(eye,vp);
    }
    static void depth(WorldRenderContext e){
        var mc=Minecraft.getInstance();
        if(shows.isEmpty()&&scars.isEmpty()||world!=mc.level)return;
        beforeClouds(mc);
        view=new Matrix4f(e.projectionMatrix()).mul(e.matrixStack().last().pose());
    }
    static void render(WorldRenderContext e){
        var mc=Minecraft.getInstance();
        if(shows.isEmpty()&&scars.isEmpty()||world!=mc.level)return;
        // Let the score and the action advance together across short rendering stalls.
        long now=System.nanoTime();
        float dt=lastFrame==0||mc.isPaused()?0:Math.min(30f,(now-lastFrame)*3e-8f);
        long before=lastFrame==0?now:lastFrame;
        lastFrame=now;
        var screen=mc.getMainRenderTarget();
        if(screen.width<1||screen.height<1)return;
        try{
            for(var it=scars.iterator();it.hasNext();){
                Scar scar=it.next();
                if(!scar.burst&&shows.values().stream().anyMatch(s->s.scar==scar))continue;
                // Hold back the cooling while the film covers it, so it is still burning on return.
                if((scar.age+=dt/30*(cinema?.35f:1))>=Scar.LIFE){scar.close();it.remove();}
            }
            boolean cold=renderer==null;
            if(cold)renderer=new Stage();
            for(Show show:List.copyOf(shows.values())){
                show.frame+=dt;
                if(show==own){
                    if(show.frame>=Orbit.MOVIE){dismiss();continue;}
                    if(!show.pressed&&show.frame>=498){TenRings.impact(show.cast.id());show.pressed=true;}
                    if(!show.hit&&show.frame>=769){TenRings.impact(show.cast.id());show.hit=true;open(show);}
                }else{
                    if(!show.hit)show.frame=Math.min(768.9f,show.frame);
                    if(show.frame>=Orbit.MOVIE){remove(show);continue;}
                }
                if(!show.hit&&show.frame>=498)open(show);

            }
            // Slower cards get a smaller film instead of a stuttering one.
            float spent=(now-before)*1e-9f;
            if(cinema&&own!=null&&own.frame>30&&spent<.5f&&!mc.isPaused()){
                pace+=(spent-pace)*.08f;
                if(pace>1/28f&&sharp>1280){sharp-=320;pace=1/40f;}
            }
            int width=Math.min(screen.width,sharp);
            int height=Math.max(1,Math.round(width*(float)screen.height/screen.width));
            if(cinema&&own!=null){
                float frame=Orbit.playhead(own.frame);
                float alpha=Orbit.s(0,9,frame)*(1-Orbit.s(Orbit.MOVIE-27,Orbit.MOVIE,own.frame));
                PLAYER.cinema(renderer,frame);
                renderer.draw(frame,width,height,null,0,0,alpha);
            }else if(view!=null){
                Vec3 at=e.camera().getPosition();
                renderer.daylight=mc.level.getSkyDarken(e.tickDelta());
                for(Scar scar:scars)if(at.distanceToSqr(scar.x,scar.y,scar.z)<420*420)
                    renderer.draw(scar,width,height,scar.camera(at.x,at.y,at.z,view),screen.getColorTextureId(),frameDepth);
                for(Show show:shows.values()){
                    float f=Orbit.playhead(show.frame);
                    if(f<4||f>=1320)continue;
                    float opacity=Orbit.s(4,16,f)*(1-Orbit.s(1282,1320,f));
                    Orbit.Camera cam=camera(show,f,e);
                    var actor=world.getPlayerByUUID(show.cast.owner());
                    // Seen from inside the caster's own eyes, ribbons would only cover the view.
                    renderer.body=!(actor instanceof AbstractClientPlayer dancer)||!dancing(show,dancer)||actor==mc.getCameraEntity()&&mc.options.getCameraType().isFirstPerson()?null:body(show,actor.getPosition(e.tickDelta()).subtract(at));
                    renderer.draw(f,width,height,cam,screen.getColorTextureId(),frameDepth,opacity);
                    renderer.body=null;
                }
            }
            // The first HDR draw may compile several shaders. Start sound
            // and the next frame's stopwatch only after that work completes.
            if(cold)lastFrame=System.nanoTime();
            if(!mc.isPaused())for(Show show:shows.values())show.audio.update(show.frame,show==own,own!=null);
        }catch(Exception ex){
            dismiss();clear();
            if(renderer!=null){renderer.close();renderer=null;}
            LogUtils.getLogger().error("Ten Rings effect stopped",ex);
        }finally{view=null;}
    }
}
