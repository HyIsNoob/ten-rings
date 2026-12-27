package dev.tenrings;

import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.opengl.GL32C.*;

/** What the strike leaves behind: a map of the wound and the seconds since it opened. */
final class Scar implements AutoCloseable {
    static final float LIFE=46;
    static final int EDGE=Footprint.RADIUS+2, SIZE=2*EDGE+1;
    final double x,y,z;
    float age;
    /** Seconds of load, the radius it has broken, and whether the hoops have burst. */
    float load,front;
    boolean burst;
    void press(float frame){
        load=Math.max(0,(Math.min(frame,769)-498)/30);
        front=Footprint.front(Math.min(frame,769)/1.5f);
    }
    // Baked on a worker while the hoops are still turning.
    private final CompletableFuture<byte[]> pixels;
    private int map;
    Scar(double x,double y,double z,float yaw,long id){
        this.x=x;this.y=y;this.z=z;
        pixels=CompletableFuture.supplyAsync(()->bake(new Footprint(Math.toRadians(yaw),Footprint.seed(id))));
    }
    Orbit.Camera camera(double ex,double ey,double ez,org.joml.Matrix4f view){
        var eye=Orbit.v((float)(ex-x),(float)(ey-y),(float)(ez-z));
        return new Orbit.Camera(eye,new org.joml.Matrix4f(view).translate(-eye.x,-eye.y,-eye.z));
    }
    private static float[] blur(float[] in,int radius){
        float[] out=in;
        for(int axis=0;axis<2;axis++){
            float[] next=new float[in.length];
            int step=axis==0?1:SIZE,row=axis==0?SIZE:1;
            for(int j=0;j<SIZE;j++){
                float sum=0;
                for(int i=-radius;i<SIZE;i++){
                    if(i+radius<SIZE)sum+=out[j*row+(i+radius)*step];
                    if(i-radius-1>=0)sum-=out[j*row+(i-radius-1)*step];
                    if(i>=0)next[j*row+i*step]=sum/(2*radius+1);
                }
            }
            out=next;
        }
        return out;
    }
    // Red: depth. Green and alpha: narrow and wide heat halo. Blue: heaved crust.
    private static byte[] bake(Footprint shape){
        float[] deep=new float[SIZE*SIZE],open=new float[SIZE*SIZE],rise=new float[SIZE*SIZE];
        for(int j=0;j<SIZE;j++)for(int i=0;i<SIZE;i++){
            int s=shape.shape(i-EDGE,j-EDGE),k=j*SIZE+i;
            if(s>0){deep[k]=s/(float)Footprint.DEPTH;open[k]=Math.min(1,s/9f);}
            else rise[k]=-s/(float)Footprint.LIFT;
        }
        float[] near=blur(blur(open,1),1),wide=blur(blur(open,4),4);
        byte[] out=new byte[SIZE*SIZE*4];
        for(int k=0;k<out.length;k++){
            float v=(k%4==0?deep:k%4==1?near:k%4==2?rise:wide)[k/4];
            out[k]=(byte)Math.round(255*Math.max(0,Math.min(1,v)));
        }
        return out;
    }
    int texture(){
        if(map!=0)return map;
        ByteBuffer px=MemoryUtil.memAlloc(SIZE*SIZE*4).put(pixels.join());
        try{
            map=glGenTextures();
            glBindTexture(GL_TEXTURE_2D,map);
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,SIZE,SIZE,0,GL_RGBA,GL_UNSIGNED_BYTE,px.flip());
        }finally{MemoryUtil.memFree(px);}
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return map;
    }
    @Override public void close(){if(map!=0)glDeleteTextures(map);map=0;}
}
