package dev.tenrings;

import org.lwjgl.opengl.GL;
import java.nio.ByteBuffer;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL32C.*;
import static org.lwjgl.system.MemoryUtil.*;

public class Preview {
    public static void main(String[] args)throws Exception{
        int w=Integer.parseInt(args[0]),h=w*9/16;
        if(!glfwInit())throw new IllegalStateException();
        glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,2);
        glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_CORE_PROFILE);
        long window=glfwCreateWindow(w,h,"Ten Rings QA",0,0);
        if(window==0)throw new IllegalStateException();
        glfwMakeContextCurrent(window);GL.createCapabilities();
        System.out.println(glGetString(GL_RENDERER));
        glPixelStorei(GL_PACK_ALIGNMENT,1);
        // A hidden desktop surface may be obscured or clipped by the OS. Read only our FBO.
        int output=glGenFramebuffers(),surface=glGenRenderbuffers();
        glBindFramebuffer(GL_FRAMEBUFFER,output);
        glBindRenderbuffer(GL_RENDERBUFFER,surface);
        glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,w,h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,surface);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IOException("preview target");
        glViewport(0,0,w,h);
        ByteBuffer pixels=memAlloc(w*h*3);
        byte[] data=new byte[w*h*3];
        if(args[1].equals("movie"))throw new IllegalArgumentException("Full player captures require the Forge lab build. See README.md.");
        String[] shots=args[1].split(",");
        try(Stage stage=new Stage()){
            if(args[1].equals("bench")){
                for(int f:new int[]{190,543,705,830,1020}){
                    for(int j=0;j<6;j++)stage.draw(f+j,w,h,null,0,0,1);
                    glFinish();
                    long start=System.nanoTime();
                    for(int j=0;j<32;j++)stage.draw(f+j,w,h,null,0,0,1);
                    glFinish();
                    System.out.printf("frame %d  %.1f ms%n",f,(System.nanoTime()-start)/32000000.);
                }
                return;
            }
            for(int k=0;k<shots.length;k++){
                int f=Integer.parseInt(shots[k]);
                stage.draw(f,w,h,null,0,0,1);
                glReadPixels(0,0,w,h,GL_RGB,GL_UNSIGNED_BYTE,pixels);
                pixels.get(0,data);
                int err=glGetError();if(err!=0)throw new IOException("GL error "+err+" frame "+f);
                {
                    BufferedImage img=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
                    int j=0;
                    for(int y=h-1;y>=0;y--)for(int x=0;x<w;x++)
                        img.setRGB(x,y,((data[j++]&255)<<16)|((data[j++]&255)<<8)|(data[j++]&255));
                    ImageIO.write(img,"png",new File("work/stills/"+f+".png"));
                }
            }
        }finally{glDeleteFramebuffers(output);glDeleteRenderbuffers(surface);memFree(pixels);glfwDestroyWindow(window);glfwTerminate();}

    }
}
