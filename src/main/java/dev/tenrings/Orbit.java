package dev.tenrings;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Choreography in 30 fps reference time. Local forward is -Z, player feet at origin. */
final class Orbit {
    static final int FRAMES=1410, MOVIE=1027, BURST=1152, FREE=1184;
    // Source shot boundaries after removing [83,203) and the title at 889.
    // Preserve the physics clock for the shaders and the complete original recoil.
    private static final int[] EDIT={0,83,118,216,311,348,410,463,534,671,698,769,MOVIE};
    private static final int[] MOTION={0,36,71,216,331,385,497,539,727,1018,1085,BURST,FRAMES};
    static float playhead(float output){
        int i=1;
        while(i<EDIT.length-1&&output>=EDIT[i])i++;
        return mix(MOTION[i-1],MOTION[i],(output-EDIT[i-1])/(EDIT[i]-EDIT[i-1]));
    }
    static final float PI=(float)Math.PI, TAU=2*PI;
    static float mix(float a,float b,float k){return a+(b-a)*k;}
    static float s(float a,float b,float t){
        float u=max(0,min(1,(t-a)/(b-a)));
        return u*u*(3-2*u);
    }
    static float sinf(float a){return (float)sin(a);}
    static float cosf(float a){return (float)cos(a);}
    static Vector3f v(float x,float y,float z){return new Vector3f(x,y,z);}
    static Vector3f radial(float a){return v(sinf(a),0,cosf(a));}
    // Use screen time for angular speed and closing speed across camera cuts.
    static float seconds(float f){
        int j=1;
        while(j<MOTION.length-1&&f>=MOTION[j])j++;
        return mix(EDIT[j-1],EDIT[j],(f-MOTION[j-1])/(MOTION[j]-MOTION[j-1]))/30;
    }
    static float load(float f){
        if(f<=628)return 0;
        if(f>BURST){float k=min(1,(f-BURST)/(FREE-BURST));// Hold in silhouette for two frames, then snap past half travel in six.
            float x=max(0,(k-.0625f)/.9375f);
            return (1-k)*(.09f+.91f*(float)exp(-5.1f*x));}
        float u=(seconds(f)-seconds(628))/(seconds(BURST)-seconds(628));
        return u*(1.57f-.57f*u);
    }
    static float slam(float f){
        float dt=seconds(f)-seconds(LOCK);
        return dt<0?0:(float)(exp(-dt*7.4)*(.74+.26*cos(dt*29)));
    }
    static float impact(float f){
        if(f<621||f>FREE)return 0;
        return (s(621,643,f)-s(645,801,f))*.38f+.21f*load(f)+.58f*slam(f);
    }
    static final int SPREAD=125, UPRIGHT=531, LOCK=628, HOME=1282, LANDSCAPE=1305;
    static final float GROUP=playhead(11*30);
    static int landing(int i){return 539;}
    static float sea(float f){
        // Water piles up above the support bed as the band cuts into it.
        return bed(f)+(2.65f*s(539,617,f)+.82f*load(f)*s(550,635,f))*(1-s(BURST,FREE,f));
    }
    static float bed(float f){
        float r=contact(f,1280);
        return baseY(f)-1280+(float)sqrt(1280*1280-r*r);
    }
    static float height(float f){return 26*(1-.842f*load(f));}
    // The support footprint is fixed. Compression shortens the luminous
    // vertical sections without pushing the ten feet outwards across the sea.
    static float width(float f){return 26;}
    static float gauge(float radius){return .031f+.029f*radius;}
    static float escape(float f){
        float t=max(0,f-FREE);
        return 114*(1-(float)exp(-t*.019));
    }
    static float baseY(float f){
        return -22+10*s(0,539,f)+12.2f*load(f)-12.7f*(f<=BURST?0:1-load(f))-.5f*escape(f);
    }
    // Tangency of a meridional ellipse and a sphere, solved in the radial plane.
    static float tangent(float a,float b,float r){
        r+=gauge(a);
        float x=0;
        for(int i=0;i<9;i++){
            float h=a+1.85f-a*x;
            float k=a*h/(b*(float)sqrt(r*r-h*h));
            x=k/(float)sqrt(1+k*k);
        }
        return x;
    }
    static float support(float f,float r){
        float a=width(f),b=height(f),x=tangent(a,b,r),h=a+1.85f-a*x;
        float outer=r+gauge(a);
        return (float)(b*sqrt(1-x*x)+sqrt(outer*outer-h*h)-r);
    }
    static float centerY(float f){return baseY(f)+support(f,1280)+.5f*escape(f);}
    private static float saturate(float u){return min(1,max(0,u));}
    static float ceiling(float f){return centerY(f)+support(f,1152)+.5f*escape(f)+4.8f*(1-s(0,501,f))+9.7f*(1-(float)pow(saturate((f-472)/156f),2))+grand(f,30,22);}
    static float contact(float f,float r){float a=width(f);return (a+1.85f-a*tangent(a,height(f),r))*r/(r+gauge(a));}
    record Ring(Vector3f center,Vector3f u,Vector3f v,float radius,float vertical,float launch){}
    // Position, solid-body spin and the current in the grooves have independent clocks.
    static float angle(int i,float f){
        // Integrate angular speed on the screen clock. The lower edge skims
        // water on the brake leg. The upper contact arrests residual motion.
        float end=seconds(LOCK)-11, rise=3.43f, brake=end-rise;
        float t=max(0,min(end,seconds(f)-11)), coast=.11f;
        // Ramp over the entire wide shot, then brake as the feet meet water.
        // The unwrapped phase decreases. This preserves the same ten starting
        // positions and contact meridians without rotating before the hinge.
        float travel=rampDistance(t,rise)-(1-coast)*rampDistance(max(0,t-rise),brake);
        float whole=.5f*(rise+brake*(1+coast));
        float sweep=7*TAU/10-.884f;
        return (i+.5f)*TAU/10+sweep*(1-travel/whole);
    }
    // The near foot for the reverse sweep is the neighbour left of the axis.
    static float waterAngle(float f){return angle(0,f)-TAU/10;}
    // Integral of smoothstep velocity. Spin builds before the diameter opens up.
    private static float rampDistance(float t,float duration){
        float x=saturate(t/duration);
        return duration*x*x*x*(1-.5f*x)+max(0,t-duration);
    }
    static float roll(int i,float f){
        float t=max(0,seconds(min(f,LOCK))-seconds(SPREAD));
        float ramp=.155f, first=2.04f, cruise=2.93f;
        // Keep local spin at cruise throughout the wide shot. Delaying the
        // symmetric brake by 8/cruise seconds adds exactly four turns, so
        // the contact meridian is unchanged. Brake begins just after the cut.
        float brakeAt=seconds(GROUP)+8f/cruise;
        float coast=brakeAt-seconds(SPREAD), stop=seconds(LOCK)-brakeAt;
        float travel=min(t,coast), y=saturate((t-coast)/stop);
        float distance=first*rampDistance(travel,ramp)
                +(cruise-first)*rampDistance(max(0,travel-.29f),1.25f);
        return (float)(distance+(double)cruise*stop*y*(1-(double)y*y*(1-.5*y)));
    }
    static float current(int i,float f){
        // Circulation persists as the metal stops. Ramp it in over the
        // last quarter second of braking so the wake does not jerk at lock.
        float dt=f-LOCK;
        float flow=dt>=9?dt:rampDistance(max(0,dt+9),18);
        return roll(i,f)+flow*.0054f+.077f*load(min(f,BURST))+.74f*s(BURST,FREE,f);
    }
    // The formation keeps its full spacing through the locked tripod shot, as in the film.
    // Most of the closing travel plays behind the caster and ends on the sea.
    private static float gather(float clock){
        return s(13.3f,seconds(539)-.04f,clock);
    }
    // The hoops keep swelling and climbing in front of the caster, and reach full
    // size for the hinge. The extra is given back out of sight, before the water.
    private static float grand(float f,float near,float hinge){
        return (near*s(216,331,f)+hinge*s(331,385,f))*(1-s(497,512,f));
    }
    static boolean actorShot(float f){
        return (f>=36&&f<71)||(f>=216&&f<385)||(f>=497&&f<539)||(f>=1018&&f<1085)||(f>FREE&&f<LANDSCAPE);
    }
    static float flightZ(float f){return -.9f-42.1f*s(54,79,f);}
    // The caster rides the surface of the departing lower world.
    static float ledge(float f){return baseY(f)-1280+(float)sqrt(1280*1280-43*43)+.47f;}
    static Ring ring(int i,float f){
        int side=i<5?1:-1;
        float t=s(46,56,f), flight=s(54,79,f), fan=s(79,125,f);
        // Two spatial beats. The ring reaches full diameter before the hinge.
        float bloom=.18f*s(125,166,f)+.82f*s(166,305,f);
        float clock=seconds(f);
        float lock=s(11,seconds(UPRIGHT),clock);
        float turn=.88f*lock+.12f*s(11,seconds(430),clock);
        float a=angle(i,f);
        Vector3f dir=radial(a);
        // One master trajectory, replicated by ten exact 36 degree rotations.
        float radius=.224f+.24f*fan+25.536f*bloom;
        radius+=lock*(width(f)-26);
        radius*=1-.89f*(s(46,54,f)-s(SPREAD,138,f));
        radius+=grand(f,13,0);
        float elevation=mix(2.82f,centerY(628),flight)+grand(f,9,13);
        // Keep centres fixed. Bring the rims closer together by opening
        // the middle of the growth curve sooner in the side shot.
        float distance=90f*fan+grand(f,12,0);
        // A pure hinge, no vertical excursion before the load takes up.
        Vector3f p=v(0,f<628?elevation:centerY(f),flightZ(f))
                .fma(mix(distance,radius+1.85f,gather(clock)),dir);
        // The discs lean up to the right as they swell, then the 11 s hinge takes over.
        float tilt=mix(.13f*s(222,331,f)*(1-s(385,497,f)),PI*.5f,turn);
        float twist=(-.17f+.19f*s(GROUP,444,f))*(1-turn);
        Vector3f u=radial(a+twist);
        Vector3f w=radial(a+twist-PI*.5f).mul(cosf(tilt)).add(0,sinf(tilt),0);
        if(t<1){
            Matrix4f arm=new Form(min(f,46)).arm(side);
            Vector3f wrist=arm.transformPosition(v(.056f*side,-.556f+.102f*(i%5),0));
            p=wrist.lerp(p,t);
            Vector3f baseU=arm.transformDirection(v(1,0,0));
            Vector3f baseV=arm.transformDirection(v(0,0,1));
            org.joml.Quaternionf start=new org.joml.Quaternionf().setFromNormalized(
                    new org.joml.Matrix3f(baseU,baseV,new Vector3f(baseU).cross(baseV)));
            org.joml.Quaternionf end=new org.joml.Quaternionf().setFromNormalized(
                    new org.joml.Matrix3f(u,w,new Vector3f(u).cross(w)));
            start.slerp(end,t);
            u=start.transform(v(1,0,0));w=start.transform(v(0,1,0));
        }
        if(f>FREE){
            // A single wide shot. The ten paths peel into a shallow fan,
            // then converge on the moving snow ledge in a staggered wave.
            int lane=4-i%5;
            float hit=1251+lane*5, release=1186+lane*1.6f;
            float gather=s(release,1221+lane*.6f,f);
            float rush=s(1211+lane*3,hit,f);
            Matrix4f fore=new Form(f).arm(side);
            Vector3f wrist=fore.transformPosition(v(.056f*side,-.556f+.102f*(i%5),0)).add(0,ledge(f),0);
            float phi=(i+.5f)*TAU/10;
            Vector3f path=v(57*sinf(phi),centerY(f)+25*cosf(phi),-39-11*cosf(phi));
            p=v(0,centerY(f),-43).fma(27.85f,dir).lerp(path,gather);
            p.lerp(wrist,rush);
            float wave=sinf(PI*rush);
            p.add(side*wave*(5+lane*1.7f),wave*(3+lane*1.25f),wave*6);
            radius=mix(26,5.25f+.28f*lane,gather);
            radius=mix(radius,.224f,s(1219+lane*3,hit-1,f));
            Vector3f x=fore.transformDirection(v(1,0,0)),z=fore.transformDirection(v(0,0,1));
            org.joml.Quaternionf rotor=new org.joml.Quaternionf().setFromNormalized(
                    new org.joml.Matrix3f(u,w,new Vector3f(u).cross(w)));
            rotor.slerp(new org.joml.Quaternionf().rotationXYZ((.16f+.09f*lane)*side,side*(.21f-.09f*lane),phi),
                    s(release,1228,f));
            rotor.slerp(new org.joml.Quaternionf().setFromNormalized(
                    new org.joml.Matrix3f(x,z,new Vector3f(x).cross(z))),s(hit-17,hit-1,f));
            u=rotor.transform(v(1,0,0));w=rotor.transform(v(0,1,0));
        }
        return new Ring(p,u,w,radius,radius+lock*(height(f)-width(f)),t);
    }
    // One light leaves each forearm band. After the fan opens the same
    // point draws the growing circumference, then becomes the moving hot spot.
    static Vector3f spark(int i,float f){
        Ring r=ring(i,f);
        // The ring radius already accounts for expansion out of the seed.
        // Only bridge the subpixel seed while there is no visible arc.
        float phase=TAU*roll(i,f),extent=s(SPREAD,SPREAD+1,f);
        return r.center().fma(cosf(phase)*extent*r.radius(),r.u())
                .fma(sinf(phase)*extent*r.vertical(),r.v());
    }
    record Camera(Vector3f eye, Matrix4f vp){}
    static Camera camera(float f,float aspect){
        Vector3f eye,look;
        float roll=0, lens=58;
        if(f<36){
            eye=v(-43+f*.92f,14,851+f*2.84f);look=v(-52+f*.43f,15,-43);
            roll=-.338f+.001f*f;lens=41;
        }else if(f<71){
            float k=s(48,72,f);
            eye=v(-1.19f-k*1.4f,.98f-k*.43f,1.91f+3.94f*k);
            look=v(.12f,1.37f+2.78f*k,-.25f-5.3f*k);
            float up=s(48,55,f),rise=s(54,71,f);
            Vector3f focus=v(0,mix(2.82f,centerY(628),s(54,79,f)),flightZ(f)).sub(eye);
            focus.rotateX(.026f-.182f*rise).add(eye);
            look.lerp(focus,up);
            lens=53+5*k;roll=.07f*(1-k);
        }else if(f<216){
            float k=(f-71)/145;
            eye=v(0,-14.8f+.8f*k,108-3*k);
            look=v(0,25-1.5f*k,-43);lens=46;
            roll=0;
        }else if(f<331){
            float k=(f-216)/115;
            // Truck left on a constant-radius arc. Counter-pan to keep the
            // caster's root on the same screen column despite the parallax.
            float az=1.303f-.542f*(.72f*k+.28f*s(0,1,k));
            eye=v(0,.46f+.04f*k,0).fma(7.78f,radial(az));
            look=v(eye.x,1.24f,eye.z).fma(-7.78f,radial(az-.191f));
            lens=22.5f;
        }else if(f<385){
            float a=(f-331)*.006f;
            eye=v(-.77f+2.38f*a,4.22f-.62f*a,-2.04f);look=v(0,1.12f,-.15f);lens=37;
        }else if(f<497){
            // Locked tripod for the entire hinge. Only the formation sweeps past.
            eye=v(-16.4f,-11.95f,105);
            look=v(-1.5f,61f,-43);
            lens=59.2f;roll=.043f;
        }else if(f<539){
            float k=(f-497)/42;
            eye=v(-1.23f+1.86f*k,.13f+.04f*k,-3.49f+.48f*k);
            look=v(0,1.13f,.08f);lens=44;roll=.021f-.032f*k;
        }else if(f<727){
            // Near the outer shoulder of the first ring. Track toward its
            // contact patch as the first load arrives without orbiting the sea.
            float k=s(539,727,f);
            eye=v(-7.7f-2.26f*k,sea(f)+3.03f-1.4f*k,16.5f-8.4f*k);
            look=v(-2.75f-4.27f*k,sea(f)+12.4f-4.6f*k,-36+6*k);
            lens=47+4*k;roll=.012f*(1-k);
        }else if(f<1018){
            // Look into the narrowing sky from the water. The feet stay below frame.
            float k=(seconds(f)-seconds(727))/(seconds(1018)-seconds(727));
            eye=v(-7.8f+2*k,sea(f)+1.32f,-43).fma(43-6*k,radial(.062f));
            look=v(-5.8f,sea(f)+23-7*k,-43);
            lens=45-5*k;
        }else if(f<1085){
            float k=(f-1018)/67;
            eye=v(.36f-.48f*k,2.79f,-1.62f+.29f*k);
            look=v(.045f,1.41f,-.19f);lens=40;roll=.161f-.09f*k;
        }else if(f<1156){
            float k=s(1085,1156,f);
            eye=v(23-18*k,12-1.4f*k,249+48*k);
            look=v(-32,7.5f,-43);lens=32+1*k;roll=.184f+.024f*k;
        }else{
            // A continuous pull back. Keep both horizons in view through
            // the recall, and let the final drift settle without a cut.
            float out=1-(float)exp(-(f-1156)*.014);
            float drift=s(1180,FRAMES,f);
            float kickback=s(BURST,BURST+9,f)-s(BURST+9,1220,f);
            eye=v(91-125*out+35*drift,9+8*out-9*drift,165+191*out+33*drift+58*kickback);
            look=v(27*drift,9-6*drift,-43);
            lens=37+6*out-4*drift+9*kickback;roll=.179f-.082f*out-.106f*drift;
        }
        float kick=(float)(.028*exp(-abs(f-49)*.2)+.014*impact(f)+.00136*load(f)+.011*exp(-abs(f-540)*.115));
        if(f>=LOCK&&f<727){
            float shock=slam(f);
            float elapsed=seconds(f)-seconds(LOCK);
            look.y+=shock*(3.4f*cosf(44*elapsed)-1.5f);
            roll+=.024f*shock*sinf(39*elapsed);
            lens+=2.7f*shock;
            kick+=.018f*shock;
        }
        if(f>BURST)kick+=.045f*(float)exp(-abs(f-BURST-5)*.109);
        kick+=.0009f*load(f)*load(f);
        if(f>=385&&f<497)kick=0;
        look.y+=kick*(sinf(f*.86f)-.42f*cosf(f*1.37f))*look.distance(eye);
        look.x+=kick*.52f*cosf(f*1.01f)*look.distance(eye);
        Matrix4f vp=new Matrix4f().perspective((float)toRadians(lens),aspect,.035f,1300)
                .rotateZ(roll).lookAt(eye,look,v(0,1,0));
        return new Camera(eye,vp);
    }
}
