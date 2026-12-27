package dev.tenrings;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.opengl.GL32C.*;
import static dev.tenrings.Orbit.*;

/** Offscreen HDR scene. Never samples the target currently being drawn into. */
final class Stage implements AutoCloseable {
    private int skin,actorVao,actorVbo,skinTexture,count;
    private float[] mesh;
    void actor(int texture,float[] data,int vertices){skinTexture=texture;mesh=data;count=vertices;}
    private int groundLight,worldGlow,wound,smoulder,kata;
    // World view only. The caster's own frame, and the light level around it.
    Orbit.Camera body;
    float daylight=1;
    private Scar scar;
    private int sky,ring,block,finish,vao,fields,hdr,fbo,depth,width,height;
    private int spindrift,blast,seaProgram,spray,ejecta,weather,air,scatter,bankFbo,banks;
    private final Map<Integer,Map<String,Integer>> uniforms=new HashMap<>();
    private int current;
    private final float[] matrix=new float[16];
    private static InputStream asset(String path) throws IOException {
        InputStream in=Stage.class.getResourceAsStream("/assets/tenrings/"+path);
        if(in==null)throw new IOException(path);
        return in;
    }
    private static int shader(int type,String name) throws IOException {
        try(var in=asset("shaders/"+name)){
            int id=glCreateShader(type);
            glShaderSource(id,new String(in.readAllBytes(),StandardCharsets.UTF_8));
            glCompileShader(id);
            if(glGetShaderi(id,GL_COMPILE_STATUS)==0){
                String log=glGetShaderInfoLog(id);
                glDeleteShader(id);
                throw new IOException(name+" "+log);
            }
            return id;
        }
    }
    private static int program(String vertex,String fragment) throws IOException {
        int v=shader(GL_VERTEX_SHADER,vertex+".vert"),p=0;
        try{
            p=shader(GL_FRAGMENT_SHADER,fragment+".frag");
            int id=glCreateProgram();
            glAttachShader(id,v);glAttachShader(id,p);glLinkProgram(id);
            if(glGetProgrami(id,GL_LINK_STATUS)==0){
                String log=glGetProgramInfoLog(id);
                glDeleteProgram(id);
                throw new IOException(log);
            }
            return id;
        }finally{glDeleteShader(v);glDeleteShader(p);}
    }
    private void init() throws IOException {
        skin=program("player","player");
        actorVao=glGenVertexArrays();actorVbo=glGenBuffers();
        sky=program("screen","cosmos");
        groundLight=program("screen","ground");
        worldGlow=program("screen","world");
        wound=program("screen","scar");
        smoulder=program("screen","smoulder");
        kata=program("kata","kata");

        blast=program("screen","nova");
        seaProgram=program("screen","ocean");
        spray=program("spray","spray");
        ring=program("rings","rings");
        block=program("block","block");
        finish=program("screen","finish");
        air=program("screen","atmosphere");
        spindrift=program("screen","spindrift");
        ejecta=program("ejecta","ejecta");
        scatter=program("screen","scatter");
        vao=glGenVertexArrays();
        // Font and atlas uploads leave their own row layout behind.
        glPixelStorei(GL_UNPACK_ALIGNMENT,4);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
        glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
        fields=glGenTextures();bind(0,fields);
        try(var in=asset("textures/strata.rgba")){
            int w=2048,h=2048;
            ByteBuffer pixels=MemoryUtil.memAlloc(w*h*4);
            try{
                byte[] chunk=new byte[65536];
                for(int n;(n=in.read(chunk))!=-1;)pixels.put(chunk,0,n);
                if(pixels.hasRemaining())throw new IOException("Incomplete strata field");
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels.flip());
            }finally{MemoryUtil.memFree(pixels);}
        }
        glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        weather=glGenTextures();
        glBindTexture(GL_TEXTURE_3D,weather);
        try(var in=asset("textures/weather.rgba")){
            ByteBuffer pixels=MemoryUtil.memAlloc(128*128*128*4);
            try{
                byte[] chunk=new byte[65536];
                for(int n;(n=in.read(chunk))!=-1;)pixels.put(chunk,0,n);
                if(pixels.hasRemaining())throw new IOException("Incomplete weather volume");
                glTexImage3D(GL_TEXTURE_3D,0,GL_RGBA8,128,128,128,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels.flip());
            }finally{MemoryUtil.memFree(pixels);}
        }
        glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_NEAREST);
        glGenerateMipmap(GL_TEXTURE_3D);
        glTexParameteri(GL_TEXTURE_3D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        fbo=glGenFramebuffers();depth=glGenTextures();hdr=glGenTextures();
        bankFbo=glGenFramebuffers();banks=glGenTextures();
    }
    private void size(int w,int h){
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        if(w==width&&h==height)return;
        width=w;height=h;
        bind(0,hdr);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA16F,w,h,0,GL_RGBA,GL_FLOAT,0L);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,hdr,0);
        bind(0,depth);
        glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,w,h,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,0L);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("HDR depth target");
        glBindFramebuffer(GL_FRAMEBUFFER,bankFbo);
        bind(0,banks);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA16F,(w+1)/2,(h+1)/2,0,GL_RGBA,GL_FLOAT,0L);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,banks,0);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Ten Rings target incomplete");
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
    }
    private static void bind(int unit,int tex){glActiveTexture(GL_TEXTURE0+unit);glBindTexture(GL_TEXTURE_2D,tex);}
    private int loc(String name){
        return uniforms.computeIfAbsent(current,id->new HashMap<>()).computeIfAbsent(name,key->glGetUniformLocation(current,key));
    }
    private void set(String name,float x){glUniform1f(loc(name),x);}
    private void unit(String name,int x){glUniform1i(loc(name),x);}
    private void set(String name,Vector3f v){glUniform3f(loc(name),v.x,v.y,v.z);}
    private void set(String name,Matrix4f m){glUniformMatrix4fv(loc(name),false,m.get(matrix));}
    private void use(int p,float f,Orbit.Camera cam){
        current=p;glUseProgram(p);
        set("frame",f);set("vp",cam.vp());set("eye",cam.eye());unit("fields",0);
        if(scar!=null){unit("wound",3);set("age",scar.age);set("clock",scar.age+scar.load);
            float freed=scar.burst?Orbit.s(0,.5f,scar.age):0;
            set("front",Orbit.mix(scar.front,170,freed));set("force",Orbit.mix(.62f+.09f*scar.load,1,freed));set("daylight",daylight);}
    }
    private void pressure(float f){
        set("seaLevel",sea(f));
        // Distance along the radial axis from the support point to the
        // outboard waterline of the submerged ellipse.
        float ratio=Math.max(0,Math.min(1,(centerY(f)-sea(f))/height(f)));
        set("waterline",27.85f+width(f)*(float)Math.sqrt(1-ratio*ratio)-contact(f,1280));
        set("ceiling",ceiling(f));set("baseY",baseY(f));
        set("contacts",v(contact(f,1280),contact(f,1152),f>=539&&f<727?waterAngle(f):angle(0,f)));
        set("omega",f>=LOCK?0:(angle(0,f)-angle(0,f-1))/(seconds(f)-seconds(f-1)));
        set("strain",load(f));set("impact",impact(f));
    }
    // The half-size atmosphere buffer also holds the planar reflection until the ocean resolves.
    private void ocean(float f,Orbit.Camera cam,boolean cinema){
        glBindFramebuffer(GL_FRAMEBUFFER,bankFbo);
        glViewport(0,0,(width+1)/2,(height+1)/2);
        glDisable(GL_DEPTH_TEST);glDepthMask(false);
        glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,0});
        Matrix4f mirror=new Matrix4f().translate(0,2*sea(f),0).scale(1,-1,1);
        Orbit.Camera reflection=new Orbit.Camera(mirror.transformPosition(new Vector3f(cam.eye())),
                new Matrix4f(cam.vp()).mul(mirror));
        use(ring,f,reflection);pressure(f);hoops(f,true);
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glViewport(0,0,width,height);
        glDepthMask(true);glEnable(GL_DEPTH_TEST);glDisable(GL_BLEND);
        use(seaProgram,f,cam);pressure(f);
        bind(1,banks);unit("reflection",1);unit("cinema",cinema?1:0);
        set("inverseVP",new Matrix4f(cam.vp()).invert());
        glDrawArrays(GL_TRIANGLES,0,3);
    }
    private void breakers(float f,Orbit.Camera cam){
        if(f<539||f>Orbit.FREE||cam.eye().length()>240)return;
        use(spray,f,cam);pressure(f);
        float[] past=new float[33*3];
        for(int i=0;i<33;i++){
            float born=f-2*i;
            past[3*i]=waterAngle(born);
            past[3*i+1]=contact(born,1280);
            past[3*i+2]=.49f+.33f*load(born)+1.53f*impact(born);
        }
        glUniform3fv(loc("past[0]"),past);
        glEnable(GL_DEPTH_TEST);glDepthMask(false);glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        unit("droplets",0);
        glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,130,10*8*7);
        unit("droplets",2);
        glDrawArrays(GL_TRIANGLES,0,6*1860);
        if(f<727){
            unit("droplets",3);
            glDrawArrays(GL_TRIANGLES,0,6*512);
        }
        unit("droplets",1);
        glDrawArrays(GL_TRIANGLES,0,6*(f<727?34560:17280));
    }
    private void volume(int shader,float f,Orbit.Camera cam){
        glBindFramebuffer(GL_FRAMEBUFFER,bankFbo);
        // The close shots fill the screen with soft vapour. A third of the size carries it.
        int part=shader!=smoulder&&f>=539&&f<1018?3:2;
        int w=(width+1)/part,h=(height+1)/part;
        glViewport(0,0,w,h);
        glDisable(GL_DEPTH_TEST);glDepthMask(false);glDisable(GL_BLEND);
        bind(1,depth);glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_3D,weather);
        use(shader,f,cam);pressure(f);
        set("inverseVP",new Matrix4f(cam.vp()).invert());
        unit("weather",0);unit("solid",1);
        glDrawArrays(GL_TRIANGLES,0,3);
        glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glViewport(0,0,width,height);
        glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        bind(0,banks);use(scatter,f,cam);unit("banks",0);
        glUniform2f(loc("part"),w/(float)((width+1)/2),h/(float)((height+1)/2));
        glDrawArrays(GL_TRIANGLES,0,3);
    }
    private void sparks(float f,Orbit.Camera cam){
        if(f<48||f>=170)return;
        glEnable(GL_DEPTH_TEST);glDepthMask(false);glBlendFunc(GL_ONE,GL_ONE);
        bind(0,fields);use(ring,f,cam);unit("layer",3);
        int count=f>=54&&f<80?1:10;
        for(int i=0;i<count;i++){
            set("center",Orbit.spark(i,f));set("idx",(float)i);
            glDrawArrays(GL_TRIANGLES,0,6);
        }
    }
    private void particles(float f,Orbit.Camera cam){
        if(f>=1100){
            glEnable(GL_DEPTH_TEST);glDepthMask(false);glEnable(GL_BLEND);
            glBlendFunc(GL_ONE,GL_ONE);
            bind(0,fields);
            use(blast,f,cam);pressure(f);
            set("inverseVP",new Matrix4f(cam.vp()).invert());
            glDrawArrays(GL_TRIANGLES,0,3);
            use(ejecta,f,cam);pressure(f);
            unit("kind",5);glDrawArrays(GL_TRIANGLES,0,6*8200);
        }
        if(f<31||cam.eye().length()>260||f>Orbit.FREE)return;
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
        bind(0,fields);use(ejecta,f,cam);pressure(f);
        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);

        if(f>=539&&f<1018){
            unit("kind",6);glDrawArrays(GL_TRIANGLES,0,6*368);
            glDepthMask(true);
            unit("kind",7);glDrawArraysInstanced(GL_TRIANGLES,0,36,980);
            glDepthMask(false);
        }
        if(f>299&&f<412&&cam.eye().length()<15){
            unit("kind",4);glDrawArrays(GL_TRIANGLES,0,6*170);
        }
        if(actorShot(f)&&cam.eye().length()<14){unit("kind",3);glDrawArrays(GL_TRIANGLES,0,6*212);}
        glBlendFunc(GL_ONE,GL_ONE);
        if(f>=539&&f<1018){unit("kind",8);glDrawArrays(GL_TRIANGLES,0,6*2300);}
        if(f>617){unit("kind",1);glDrawArrays(GL_TRIANGLES,0,6*6800);}
        unit("kind",2);glDrawArrays(GL_TRIANGLES,0,6*1900);
    }
    private void box(Matrix4f m,float x,float y,float z,float w,float h,float d,Vector3f rgb){
        set("model",new Matrix4f(m).translate(x,y,z).scale(w,h,d));
        set("albedo",rgb);
        glDrawArrays(GL_TRIANGLES,0,36);
    }
    private void caster(float f){
        Vector3f dark=v(.024f,.029f,.059f);
        Matrix4f base=new Matrix4f();
        // Basalt outcrop. Chips along the edge catch the light of the moving hoops.
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
            if(x*x+z*z>28)continue;
            float h=(x*x+z*z<4)?0:-.44f+.4f*sinf(31*x+73*z);
            box(base,x,h-1.57f,z,1,3,1,dark);
              box(base,x,h-.07f,z,1,.14f,1,v(.71f,.79f,.91f));
        }
        if(f>=497&&f<539){
            // Snow catches on small ledges. Keep the central saddle below the knees.
            for(int j=-8;j<=8;j++){
                float z=-1.29f+.14f*cosf(j*1.37f);
                float top=.09f+.031f*sinf(j*5.f)+.014f*Math.abs(j);
                float x=j*.32f;
                box(base,x,top-.49f,z,.326f,.98f,.54f,dark);
                box(base,x,top,z,.33f,.043f,.545f,v(.71f,.79f,.93f));
                for(int n=0;n<4;n++){
                    float phase=n*26.23f+j*74.21f;
                    float h=.016f+.031f*(1+cosf(phase));
                    box(base,x+.077f*(n-1.5f),top+.016f,z-.18f+.11f*sinf(phase),
                            .084f,h,.16f,v(.63f,.73f,.83f));
                }
            }
        }
        for(int i=0;i<148;i++){
            float d=1.25f+3.6f*(.5f+.5f*sinf(i*65.3f));
            float lift=s(39,62,f)-s(66,120,f)+.63f*s(194,282,f)+s(492,539,f);
            lift*=1-s(1149,1208,f);
            float y=-.16f+lift*(.1f+.86f*(1+cosf(i*58+f*.056f)));
            float a=i*2.4f+f*.009f;
            float w=.006f+.011f*(1+cosf(i*8));
            Matrix4f chip=new Matrix4f().translate(sinf(a)*d,y,cosf(a)*d)
                    .rotateY(a).rotateX(f*.058f+i);
            box(chip,0,0,0,w,.76f*w,w,i%13==0?v(1.1f,.24f,.02f):i%3==0?dark:v(.72f,.82f,.97f));
        }
    }
    private void actorPass(float f,Orbit.Camera cam){
        if(mesh==null||count==0)return;
        int old=glGetInteger(GL_ARRAY_BUFFER_BINDING);
        glBindVertexArray(actorVao);glBindBuffer(GL_ARRAY_BUFFER,actorVbo);
        glBufferData(GL_ARRAY_BUFFER,mesh,GL_STREAM_DRAW);
        attribute("point",3,0);attribute("norm",3,12);attribute("tex",2,24);
        use(skin,f,cam);
        Form form=new Form(f);
        for(int i=0;i<2;i++){
            int side=i==0?1:-1;
            Vector3f hand=form.arm(side).transformPosition(v(.05f*side,-.62f,0));
            if(f<216)hand.lerp(Orbit.spark(i*5,f),s(46,55,f));
            set(i==0?"leftFire":"rightFire",hand);
        }bind(1,skinTexture);unit("skinMap",1);
        glDrawArrays(GL_TRIANGLES,0,count);
        glBindBuffer(GL_ARRAY_BUFFER,old);glBindVertexArray(vao);
    }
    private void attribute(String name,int size,int offset){
        int attr=glGetAttribLocation(skin,name);
        glVertexAttribPointer(attr,size,GL_FLOAT,false,32,(long)offset);
        glEnableVertexAttribArray(attr);
    }
    private final float[] gestures=new float[25*3];
    private void wristTrails(float f){
        unit("layer",8);
        for(int side:new int[]{-1,1}){
            for(int j=0;j<=24;j++){
                // Start the hand trails on the first frame of the new shot.
                float sample=f>=497?Math.max(497,f-.58f*j):f-.58f*j;
                Vector3f p=new Form(sample).arm(side).transformPosition(v(side*.052f,-.684f,0));
                gestures[j*3]=p.x;gestures[j*3+1]=p.y;gestures[j*3+2]=p.z;
            }
            glUniform3fv(loc("trail[0]"),gestures);
            set("idx",side*1f);glDrawArrays(GL_TRIANGLE_STRIP,0,50);
        }
    }
    // Reconstruct the moving light's world path at reference-frame intervals.
    // This stays identical during scrubbing, missed ticks and offline capture.
    private final float[] history=new float[49*3];
    private void plume(int i,float f){
        float output=30*seconds(f), blend=s(338,385,f);
        float spacing=1-.65f*s(139,238,f);
        for(int j=0;j<=48;j++){
            // During the hinge the edit traverses 112 motion frames in
            // 62 output frames. Sample in playback time so the luminous
            // wake never shortens at the cut or spans multiple revolutions.
            float at=Math.max(79,f-j*spacing);
            if(f>=338 && f<539){
                float past=Orbit.playhead(output-j*.172f);
                at=mix(at,past,blend);
            }
            Vector3f p;
            if(f>FREE){
                Ring r=Orbit.ring(i,Math.max(FREE,f-j*.32f));
                p=r.center();
            }else p=Orbit.spark(i,at);
            history[j*3]=p.x;history[j*3+1]=p.y;history[j*3+2]=p.z;
        }
        glUniform3fv(loc("history[0]"),history);
    }
    private void hoops(float f,boolean reflection){
        unit("reflected",reflection?1:0);
        if(f>=LANDSCAPE||f<(body==null?36:4))return;
        Ring[] circles=new Ring[10];
        for(int i=0;i<10;i++)circles[i]=Orbit.ring(i,f);
        for(int pass=0;pass<=13;pass++){
            if(pass==13&&(f<560||f>=1152))continue;
            if(reflection&&pass!=1)continue;

            if(pass==12&&(f<365||f>=628))continue;
            if(pass>=10&&(f<171||f>1152))continue;
            if(pass==8||pass==9&&(f<161||f>1152))continue;
            if(pass==6&&(f<129||f>FREE))continue;
            if(pass==4&&(f<79||f>539)&&(f<1198||f>1297))continue;
            if(pass==7&&(f<166||f>1152))continue;
            if(pass==5&&f<360)continue;
            if(pass==1){glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE);glDepthMask(false);}
            unit("layer",pass);
            for(int i=0;i<10;i++){
                Ring r=circles[i];
                if(pass==3||(f>=54&&f<126&&pass!=4))continue;

                if(pass==2&&r.launch()<.35f)continue;

                set("roll",Orbit.roll(i,f));set("current",Orbit.current(i,f));set("center",r.center());set("U",r.u());set("V",r.v());
                set("gauge",gauge(r.radius()));set("rad",r.radius());set("vertical",r.vertical());set("idx",(float)i);set("launch",r.launch());
                if(pass==12){
                    // Six short exposures of the actual moving plane. No angular offsets.
                    for(int j=1;j<=6;j++){
                        float prev=Orbit.playhead(30*seconds(f)-j*(1.28f+.16f*sinf(i*31+j*2.64f)));
                        Ring old=Orbit.ring(i,prev);
                        set("center",old.center());set("U",old.u());set("V",old.v());
                        set("rad",old.radius());set("vertical",old.vertical());set("pastAge",j/6f);set("current",Orbit.current(i,prev));
                        glDrawArrays(GL_TRIANGLE_STRIP,0,578);
                    }
                    continue;
                }
                if(pass==4)plume(i,f);
                if(pass==4)glDrawArraysInstanced(GL_TRIANGLES,0,6,49);
                else if(pass==0)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,578,12);
                else if(pass==13)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,130,14);
                else if(pass==10)glDrawArrays(GL_TRIANGLES,0,6*218);
                else if(pass==11)glDrawArrays(GL_TRIANGLES,0,6*(f>=361&&f<539?5:4));
                else if(pass==9)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,578,5);
                else if(pass==7)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,130,3);
                else if(pass==5)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,578,2);
                else if(pass==6)glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,578,3);
                else if(pass==2)glDrawArrays(GL_TRIANGLES,0,6*540);
                else glDrawArrays(GL_TRIANGLE_STRIP,0,578);
            }
        }
    }
    private static void toggle(int flag,boolean on){if(on)glEnable(flag);else glDisable(flag);}
    /** Dust and smoke over the terrain the server has really opened. */
    void draw(Scar left,int w,int h,Orbit.Camera cam,int scene,int sceneDepth) throws IOException {
        scar=left;
        try{draw(0,w,h,cam,scene,sceneDepth,1);}
        finally{scar=null;}
    }
    private void aftermath(Orbit.Camera cam,int scene,int sceneDepth){
        glViewport(0,0,width,height);glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);glDepthMask(true);glDepthFunc(GL_ALWAYS);
        bind(0,fields);bind(1,scene);bind(2,sceneDepth);
        use(wound,0,cam);
        unit("scene",1);unit("depthMap",2);
        glDrawArrays(GL_TRIANGLES,0,3);
        glDepthFunc(GL_LEQUAL);
        volume(smoulder,0,cam);
    }
    // Everything that follows the caster instead of the formation.
    private void presence(float f){
        glEnable(GL_DEPTH_TEST);glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE);
        bind(0,fields);use(kata,f,body);
        unit("kind",0);glDrawArrays(GL_TRIANGLES,0,6);
        unit("kind",1);glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,114,11);
        unit("kind",2);glDrawArrays(GL_TRIANGLES,0,6*190);
        if(f>16&&f<1320){use(ring,f,body);set("clearance",0);wristTrails(f);}
    }
    // Both modes render into an independent HDR buffer. A world pass copies
    // the original depth before drawing geometry, preserving terrain occlusion.
    void draw(float f,int w,int h,Orbit.Camera world,int scene,int sceneDepth,float alpha) throws IOException {
        boolean cinema=world==null;
        // View bobbing moves the lens but not the reported camera position. Rays
        // must start at the lens, or everything marched through swings with each step.
        Orbit.Camera cam=cinema?Orbit.camera(f,(float)w/h):new Orbit.Camera(world.vp().perspectiveOrigin(new Vector3f()),world.vp());
        int target=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int rb=glGetInteger(GL_RENDERBUFFER_BINDING),program=glGetInteger(GL_CURRENT_PROGRAM);
        int oldVao=glGetInteger(GL_VERTEX_ARRAY_BINDING),active=glGetInteger(GL_ACTIVE_TEXTURE);
        int src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB);
        int sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA);
        int eq=glGetInteger(GL_BLEND_EQUATION_RGB),eqA=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        int func=glGetInteger(GL_DEPTH_FUNC);
        boolean mask=glGetBoolean(GL_DEPTH_WRITEMASK),blend=glIsEnabled(GL_BLEND),test=glIsEnabled(GL_DEPTH_TEST);
        boolean cull=glIsEnabled(GL_CULL_FACE),scissor=glIsEnabled(GL_SCISSOR_TEST);
        int[] viewport=new int[4],tex=new int[4];glGetIntegerv(GL_VIEWPORT,viewport);
        for(int i=0;i<4;i++){glActiveTexture(GL_TEXTURE0+i);tex[i]=glGetInteger(GL_TEXTURE_BINDING_2D);}
        glActiveTexture(GL_TEXTURE0);
        int oldVolume=glGetInteger(GL_TEXTURE_BINDING_3D);
        try{
            if(sky==0)init();
            glBindVertexArray(vao);
            glDisable(GL_CULL_FACE);glDisable(GL_SCISSOR_TEST);
            glBlendEquation(GL_FUNC_ADD);
            if(scar!=null){
                bind(3,scar.texture());size(w,h);
                aftermath(cam,scene,sceneDepth);
            }else{
                size(w,h);
                glViewport(0,0,w,h);glDisable(GL_BLEND);
                glEnable(GL_DEPTH_TEST);glDepthMask(true);glDepthFunc(GL_ALWAYS);
                bind(0,fields);bind(1,scene);bind(2,sceneDepth);
                use(cinema?sky:groundLight,f,cam);set("inverseVP",new Matrix4f(cam.vp()).invert());
                unit("hero",body==null?0:1);if(body!=null)set("inverseBody",new Matrix4f(body.vp()).invert());pressure(f);
                // The piled-up waterline is local to the supports. The reverse
                // close-up is on a dry outcrop outside that basin.
                boolean onLedge=cinema&&((f>=1018&&f<1085)||(f>=1221&&f<LANDSCAPE));
                boolean water=cinema&&!onLedge&&cam.eye().distance(0,0,-43)<155 && cam.eye().y>sea(f)+.32f;
                unit("ocean",water?1:0);
                unit("cinema",cinema?1:0);unit("scene",1);unit("depthMap",2);
                glDrawArrays(GL_TRIANGLES,0,3);
                glDepthFunc(GL_LEQUAL);
                if(water)ocean(f,cam,cinema);
                if(cinema&&actorShot(f)){
                    Orbit.Camera pose=cam;
                    if(f>FREE){
                        float y=ledge(f);
                        pose=new Orbit.Camera(new Vector3f(cam.eye()).sub(0,y,0),new Matrix4f(cam.vp()).translate(0,y,0));
                    }
                    if(f>FREE){
                        glEnable(GL_BLEND);
                        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
                    }
                    use(block,f,pose);caster(f);actorPass(f,pose);
                    if(f>FREE)glDisable(GL_BLEND);
                }
                // Composite the half-resolution cloud bank before drawing the opaque
                // foreground. A filtered neighbour cannot bleed across a metal edge.
                if(cinema&&f>=125){
                    volume(air,f,cam);
                    glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
                    bind(0,fields);
                    if(f>617&&f<=FREE&&cam.eye().length()<260){
                        use(ejecta,f,cam);pressure(f);
                        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
                        unit("kind",0);glDrawArrays(GL_TRIANGLES,0,6*630);
                    }
                    glDisable(GL_BLEND);glDepthMask(true);
                }
                use(ring,f,cam);pressure(f);set("clearance",cinema?0:30);hoops(f,false);
                if(cinema&&actorShot(f)&&f>210&&f<FREE)wristTrails(f);
                if(cinema&&f>=539&&f<727){
                    volume(spindrift,f,cam);
                    bind(0,fields);
                }
                if(cinema&&!onLedge)breakers(f,cam);
                if(cinema&&f<125)volume(air,f,cam);
                particles(f,cam);
                sparks(f,cam);
                if(!cinema&&body!=null)presence(f);

            }
            glEnable(GL_BLEND);glDepthMask(false);
            glBindFramebuffer(GL_FRAMEBUFFER,target);glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            glDisable(GL_DEPTH_TEST);
            bind(0,hdr);glGenerateMipmap(GL_TEXTURE_2D);
            use(cinema?finish:worldGlow,f,cam);set("baseY",baseY(f));set("axisY",centerY(f));set("aspect",(float)w/h);set("impact",impact(f));unit("hdr",0);set("fade",alpha);unit("cinema",cinema?1:0);
            glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
            glDrawArrays(GL_TRIANGLES,0,3);
        }finally{
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glBindRenderbuffer(GL_RENDERBUFFER,rb);
            glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            glUseProgram(program);glBindVertexArray(oldVao);
            for(int i=0;i<4;i++)bind(i,tex[i]);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_3D,oldVolume);
            glActiveTexture(active);
            glBlendFuncSeparate(src,dst,sa,da);glBlendEquationSeparate(eq,eqA);
            glDepthFunc(func);glDepthMask(mask);
            toggle(GL_BLEND,blend);toggle(GL_DEPTH_TEST,test);toggle(GL_CULL_FACE,cull);toggle(GL_SCISSOR_TEST,scissor);
        }
    }
    public void close(){
        for(int id:new int[]{groundLight,worldGlow,wound,smoulder,kata,spindrift,skin,sky,finish,ring,block,air,scatter,ejecta,seaProgram,spray,blast})if(id!=0)glDeleteProgram(id);
        glDeleteFramebuffers(fbo);glDeleteTextures(hdr);glDeleteTextures(fields);
        glDeleteTextures(depth);glDeleteTextures(banks);glDeleteTextures(weather);
        glDeleteFramebuffers(bankFbo);glDeleteVertexArrays(vao);glDeleteVertexArrays(actorVao);glDeleteBuffers(actorVbo);
    }
}
