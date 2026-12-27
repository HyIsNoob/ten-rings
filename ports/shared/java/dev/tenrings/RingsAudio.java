package dev.tenrings;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;

/** One mix per cast. The directed camera and the world view share its clock. */
public final class RingsAudio {
    // Edited film frames, not the interpolated shader clock. The last cue
    // cannot start on an observer until the server confirms the burst.
    private static final int[] START={0,348,463,769};
    private final TenRings.Cast cast;
    private int phase=-1;
    private Track current,tail;

    RingsAudio(TenRings.Cast cast){this.cast=cast;}

    void update(float frame,boolean self,boolean casting){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        int next=0;
        while(next+1<START.length&&frame>=START[next+1])next++;
        float level=Settings.volume;
        // Preserve the stereo sweep. Stereo buffers have no OpenAL distance rolloff.
        if(!self){
            double range=mc.player.position().distanceTo(cast.target());
            level*=(casting?.19f:.62f)*(1-Orbit.s(26,320,(float)range));
        }
        if(next==phase){
            if(current!=null)current.gain=level;
            return;
        }
        if(tail!=null)tail.halt();
        tail=current;
        // Adjacent chapters share 80 ms of ambience. A remote impact may
        // jump forward instead of crossfading, so kill any lingering strain.
        if(tail!=null&&(next==3||next!=phase+1))tail.halt();
        phase=next;
        current=new Track(next,frame-START[next],level);
        mc.getSoundManager().play(current);
    }

    /** The valley keeps sounding after the rings are home; the last track runs out on its own. */
    void leave(){
        if(phase!=START.length-1){close();return;}
        if(tail!=null)tail.halt();
        current=tail=null;
    }
    void close(){
        if(current!=null)current.halt();
        if(tail!=null)tail.halt();
        current=tail=null;
    }

    public static CompletableFuture<AudioStream> position(SoundInstance instance,CompletableFuture<AudioStream> input){
        return instance instanceof Track t?t.seek(input):input;
    }
    private static final class Track extends AbstractTickableSoundInstance {
        private final float skipFrames;
        float gain;

        Track(int phase,float skip,float level){
            super(TenRings.PHASES.get(phase).get(),SoundSource.PLAYERS,SoundInstance.createUnseededRandom());
            relative=true;
            attenuation=Attenuation.NONE;
            skipFrames=skip;
            volume=gain=level;
        }
        @Override public void tick(){volume=gain;}
        @Override public boolean canStartSilent(){return true;}
        void halt(){
            stop();
            Minecraft.getInstance().getSoundManager().stop(this);
        }

        CompletableFuture<AudioStream> seek(CompletableFuture<AudioStream> stream){
            // Preserve the attack of on-time cues. Players entering range
            // mid-cast start inside the correct chapter on a decoder thread.
            if(skipFrames<4.5f)return stream;
            return stream.thenApplyAsync(input->{
                var format=input.getFormat();
                int bytes=(int)(format.getFrameRate()*format.getFrameSize()*skipFrames/30);
                try{
                    while(bytes>0){
                        int read=input.read(Math.min(bytes,65536)).remaining();
                        if(read==0)break;
                        bytes-=read;
                    }
                    return input;
                }catch(IOException ex){
                    try{input.close();}catch(IOException suppressed){ex.addSuppressed(suppressed);}
                    throw new CompletionException(ex);
                }
            });
        }
    }
}
