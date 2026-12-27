package dev.tenrings;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.renderpearl.api.textures.GpuTexture;
import static org.lwjgl.opengl.GL33C.*;
import static org.lwjgl.opengl.ARBClipControl.*;

/** Adapt the RenderPearl target to the shared HDR renderer. */
final class Surface implements AutoCloseable {
    private final boolean clipControl=org.lwjgl.opengl.GL.getCapabilities().glClipControl!=0;
    private final int unpack=glGetInteger(GL_UNPACK_ROW_LENGTH);
    private final int rows=glGetInteger(GL_UNPACK_IMAGE_HEIGHT);
    private final int dst,src,origin,range;
    private final int[] viewport=new int[4],samplers=new int[4];
    private static int fbo;
    final int color,depth;
    static int texture(GpuTexture tex){return ((GlTexture)tex).glId();}
    Surface(RenderTarget target){
        color=texture(target.getColorTexture());
        depth=texture(target.getDepthTexture());
        glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
        glPixelStorei(GL_UNPACK_IMAGE_HEIGHT,0);
        dst=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        src=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        glGetIntegerv(GL_VIEWPORT,viewport);
        origin=clipControl?glGetInteger(GL_CLIP_ORIGIN):0;
        range=clipControl?glGetInteger(GL_CLIP_DEPTH_MODE):0;
        if(clipControl)glClipControl(org.lwjgl.opengl.GL33C.GL_LOWER_LEFT,GL_NEGATIVE_ONE_TO_ONE);
        for(int i=0;i<4;i++){
            samplers[i]=glGetIntegeri(GL_SAMPLER_BINDING,i);
            glBindSampler(i,0);
        }
        if(fbo==0)fbo=glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,color,0);
        glViewport(0,0,target.width,target.height);
    }
    @Override public void close(){
        glPixelStorei(GL_UNPACK_ROW_LENGTH,unpack);
        glPixelStorei(GL_UNPACK_IMAGE_HEIGHT,rows);
        if(clipControl)glClipControl(origin,range);
        for(int i=0;i<4;i++)glBindSampler(i,samplers[i]);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,dst);
        glBindFramebuffer(GL_READ_FRAMEBUFFER,src);
        glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
    }

    static void dispose(){if(fbo!=0){glDeleteFramebuffers(fbo);fbo=0;}}
}
