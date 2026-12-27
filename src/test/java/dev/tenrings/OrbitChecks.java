package dev.tenrings;

import org.joml.Vector3f;

/** Deterministic geometry check, including continuous two-sided compression. */
public final class OrbitChecks {
    static void check(boolean ok,String desc,float f){
        if(!ok)throw new AssertionError(desc+" frame "+f);
    }
    public static void main(String[] args){
        float worst=0;
        int minVolume=Integer.MAX_VALUE,high=0;
        for(int k=0;k<72;k++){
            double yaw=k*Math.PI/36;
            Footprint cut=new Footprint(yaw,7193L*k);
            int volume=0,raised=0;
            int[] dug=new int[Footprint.FULL+1];
            check(cut.depth(0,0)==60,"crater centre",k);
            boolean[][] rays=new boolean[10][121];
            int inner=0,open=0;
            java.util.List<java.util.List<Integer>> arcs=new java.util.ArrayList<>();
            for(int i=0;i<10*16;i++)arcs.add(new java.util.ArrayList<>());
            for(int x=-152;x<=152;x++)for(int z=-152;z<=152;z++){
                int h=cut.shape(x,z);
                check(h>=-Footprint.LIFT&&h<=60,"depth",k);
                double r=Math.hypot(x,z),forward=z*Math.cos(yaw)-x*Math.sin(yaw);
                if(r<80&&forward>=-90){inner++;if(h>0)open++;}
                if(r>=55&&r<71&&forward>=-60)arcs.get(Math.floorMod((int)Math.floor((Math.atan2(x,z)+yaw)*5/Math.PI),10)*16+(int)r-55).add(Math.max(0,h));
                if(h==0)continue;
                int radius=Footprint.RADIUS;
                check(cut.nearPatch(x-Math.floorMod(x+radius,6)+2.5,z-Math.floorMod(z+radius,6)+2.5),"patch clipped",k);
                check(r<=radius&&forward>=-90,"extent",k);
                if(h<0){raised-=h;continue;}
                volume+=h;
                for(int pass=0;pass<=Footprint.FULL;pass++){
                    int step=Footprint.sunk(h,r,pass)-Footprint.sunk(h,r,pass-1);
                    check(step>=0,"ground came back",pass);
                    dug[pass]+=step;
                }
                check(Footprint.sunk(h,r,Footprint.FULL)==h,"unfinished column",k);
                double az=(Math.atan2(x,z)+yaw)*5/Math.PI;
                if(r<121)rays[Math.floorMod((int)Math.floor(az),10)][(int)r]=true;
            }
            for(int spoke=0;spoke<10;spoke++)for(int r=16;r<=(spoke==4||spoke==5?74:110);r++)
                check(rays[spoke][r],"missing fracture "+spoke+" at "+r,k);
            check(volume<1080000&&volume>850000,"volume "+volume,k);
            check(open>=.9*inner,"intact ground inside the basin",k);
            // Each rift still cuts below the slabs beside it.
            for(int spoke=0;spoke<10;spoke++){
                double step=0;int n=0;
                for(var arc:arcs.subList(spoke*16,spoke*16+16)){
                    if(arc.isEmpty())continue;
                    java.util.Collections.sort(arc);
                    step+=arc.get(arc.size()-1)-arc.get(arc.size()/2);n++;
                }
                if(n>0)check(step/n>=6,"rift lost in the basin "+spoke+" "+step/n,k);
            }
            check(raised<24000&&raised>12000,"heaved crust "+raised,k);
            if(k==0)System.out.println("Blocks per pass "+java.util.Arrays.toString(dug));
            minVolume=Math.min(minVolume,volume);
            high=Math.max(high,volume);
        }
        System.out.println("Ten separate fissures across 72 seeds and angles, block count "+minVolume+".."+high);
        check(Orbit.load(Orbit.BURST+8)<.4f,"weak initial impulse",Orbit.BURST);
        for(int i=0;i<Orbit.MOVIE;i++)
            check(Orbit.playhead(i+1)>Orbit.playhead(i),"timeline",i);
        check(Orbit.playhead(83)==36 && Orbit.playhead(118)==71 && Orbit.playhead(463)==539
                && Orbit.playhead(769)==Orbit.BURST && Orbit.playhead(Orbit.MOVIE)==Orbit.FRAMES,"edit",0);
        for(int j=0;j<10;j++){
            var anchor=Orbit.ring(j,Orbit.SPREAD);
            float start=Orbit.seconds(Orbit.SPREAD);
            check(Orbit.roll(j,Orbit.playhead((start+.54f)*30))<1 &&
                    Orbit.roll(j,Orbit.playhead((start+.58f)*30))>1,"first revolution",j);
            check(Orbit.ring(j,Orbit.playhead(210)).radius()<11,"early inflation",j);
            // Full size is held for the whole visible hinge, and is gone before the feet meet water.
            for(int out=311;out<410;out++)
                check(Math.abs(Orbit.ring(j,Orbit.playhead(out)).radius()-39)<.0001,"growth during tilt",out);
            for(int out=463;out<=600;out++)
                check(Math.abs(Orbit.ring(j,Orbit.playhead(out)).radius()-26)<.0001,"oversize at sea",out);
            check(anchor.center().distance(Orbit.ring((j+1)%10,Orbit.SPREAD).center())>52,"horizontal overlap",j);
            float tilt=Orbit.ring(j,Orbit.playhead(390)).v().y;
            check(tilt>.66f&&tilt<.88f,"mid-turn inclination",j);
            for(int i=155;i<=330;i++){
                var r=Orbit.ring(j,Orbit.playhead(i));
                float x=r.center().x,z=r.center().z+43,x0=anchor.center().x,z0=anchor.center().z+43;
                check(Math.abs(x*z0-z*x0)<.02*Math.hypot(x,z)&&x*x0+z*z0>0,"screen orbit before 11s",i);
                check(r.v().y>=-.0001&&r.v().y<.1305,"more than the early lean",i);
                check(r.radius()>=Orbit.ring(j,Orbit.playhead(i-1)).radius(),"shrink",i);
            }
            // Test the visible angular velocity on the exported timeline.
            // Screen frame 410 is the cut from the hinge to the player.
            float prevRate=3f;
            for(int out=330;out<497;out++){
                float a=Orbit.playhead(out), b=Orbit.playhead(out+1);
                float rate=30*(Orbit.roll(j,b)-Orbit.roll(j,a));
                if(out<410)check(Math.abs(rate-2.93f)<.001f,"spin faded before cut",out);
                else check(rate>=-.001f && rate<=prevRate+.001f,"uneven brake",out);
                if(out==463)check(rate>.65f,"frozen at water cut",out);
                prevRate=rate;
            }
            check(Orbit.roll(j,628)==Orbit.roll(j,1149),"metal moving under compression",628);
            for(int out=410;out<769;out++){
                float f=Orbit.playhead(out);
                check(Orbit.current(j,Orbit.playhead(out+1))>Orbit.current(j,f),"energy stopped",out);
            }
            check(Orbit.angle(j,Orbit.playhead(333))<Orbit.angle(j,Orbit.playhead(330)),"11s cue",331);
        }
        for(int out=155;out<454;out++){
            float f=Orbit.playhead(out);
            var r=Orbit.ring(0,f);
            if(out>=348&&out<410)check(Math.abs(r.center().y-Orbit.centerY(628)-22)<.0001,"hinge lifted",out);
            if(out<=216)check(Math.abs(r.v().y)<.00001,"early plane not horizontal",out);
        }
        float speed=0;
        for(int i=330;i<496;i++){
            float next=Orbit.angle(0,Orbit.playhead(i))-Orbit.angle(0,Orbit.playhead(i+1));
            if(i<432)check(next>=speed-.00001,"early braking",i);
            if(i>433)check(next<=speed+.00001,"accelerating in water",i);
            speed=next;
        }
        check(Orbit.angle(0,539)-Orbit.angle(0,628)>.31f,"missing water drift",539);
        check(Orbit.ring(0,Orbit.playhead(397)).v().y<.93f,"finished tilt at cut",397);
        for(int i=216;i<331;i++){
            var cam=Orbit.camera(i,16f/9);
            float x=cam.vp().transformProject(new Vector3f(0,1,0)).x;
            check(Math.abs(x+.546f)<.015,"caster screen position",i);
            check(cam.eye().x>Orbit.camera(i+.1f,16f/9).eye().x,"camera must truck left",i);
        }
        check(Orbit.camera(216,16f/9).eye().distance(Orbit.camera(330,16f/9).eye())>3,"static shot",216);
        check(Orbit.angle(0,Orbit.playhead(348))-Orbit.angle(0,Orbit.playhead(409))>1.04f,"insufficient visible rotation",397);
        for(int shot:new int[]{366,463}){
            int end=shot==366?388:494;
            float f=Orbit.playhead(shot),g=Orbit.playhead(end);
            int nearest=0;
            var cam=Orbit.camera(f,16f/9);
            for(int id=1;id<10;id++)
                if(Orbit.ring(id,f).center().distance(cam.eye())<Orbit.ring(nearest,f).center().distance(cam.eye()))nearest=id;
            float from=cam.vp().transformProject(Orbit.ring(nearest,f).center()).x;
            float to=Orbit.camera(g,16f/9).vp().transformProject(Orbit.ring(nearest,g).center()).x;
            System.out.printf("Screen X %d to %d / hoop %d: %.3f to %.3f%n",shot,end,nearest,from,to);
            // With no dolly the nearest hoop crosses 9.6% of frame width in 22 frames.
            check(to<from-(shot==366?.18f:.23f),"not travelling left",shot);
        }
        for(int i=348;i<410;i++){
            var f=Orbit.playhead(i);
            var eye=Orbit.camera(f,16f/9).eye();
            check(!Orbit.actorShot(f)&&eye.distance(0,1.62f,0)>30,"first-person cut",i);
            for(float aspect:new float[]{16f/9,4f/3,21f/9}){
                var fixed=Orbit.camera(385,aspect);
                for(float delta:new float[]{0,.5f,.99f}){
                    var c=Orbit.camera(Orbit.playhead(i+delta),aspect);
                    check(fixed.eye().equals(c.eye())&&fixed.vp().equals(c.vp()),"hinge camera drift",i);
                }
            }
        }
        check(Orbit.angle(0,Orbit.playhead(330))-Orbit.angle(0,Orbit.playhead(360))<.12,"turn starts too fast",360);
        float last=Float.MAX_VALUE;
        for(int out=498;out<769;out++){
            float rate=Orbit.load(Orbit.playhead(out+1))-Orbit.load(Orbit.playhead(out));
            check(rate>0&&rate<=last+.00001,"worlds jolted",out);
            last=rate;
        }
        for(int i=0;i<Orbit.FRAMES*2;i++){
            float f=i*.5f;
            float step=Orbit.angle(0,f+.5f)-Orbit.angle(0,f);
            if(f+.5f<=Orbit.GROUP||f>=Orbit.LOCK)check(step==0,"orbit drift",f);
            // Smooth acceleration, then braking through the splash until upper contact.
            else check(step<=0&&-step<1.26f*(Orbit.seconds(f+.5f)-Orbit.seconds(f)),"group speed",f);
            Orbit.Camera camera=Orbit.camera(f,16f/9);
            check(camera.eye().isFinite()&&camera.vp().isFinite(),"camera",f);
            check(camera.eye().distance(0,Orbit.ceiling(f)+1152,-43)>1152,"eye inside upper planet",f);
            check(camera.eye().distance(0,Orbit.baseY(f)-1280,-43)>1280,"eye inside lower planet",f);
            var first=Orbit.ring(0,f);
            var center=Orbit.v(0,first.center().y,Orbit.flightZ(f));
            if(f>=79&&f<216){
                float minDistance=Float.POSITIVE_INFINITY;
                for(int n=0;n<10;n++){
                    var point=Orbit.spark(n,f);
                    for(int k=n+1;k<10;k++)minDistance=Math.min(minDistance,point.distance(Orbit.spark(k,f)));
                }
                if(f>=125)check(minDistance>5,"two emitters merged",f);
            }
            if(f>=125&&f<=216)check(first.center().distance(center)>33,"spread",f);
            var form=new Form(f);
            if(f>=216&&f<331 || f>=497&&f<539){
                // Include the outer skin layer. Check the full turn, especially
                // the weight transfer toward screen left in the snowy wide shot.
                for(int corner=0;corner<8;corner++){
                    Vector3f hat=Orbit.v((corner&1)==0?-.282f:.282f,
                            (corner&2)==0?-.032f:.532f,(corner&4)==0?-.282f:.282f);
                    var ndc=camera.vp().transformProject(form.head.transformPosition(hat));
                    check(Math.abs(ndc.x)<.94f&&Math.abs(ndc.y)<.97f,"camera cropped head "+ndc,f);
                }
            }
            for(var part:new org.joml.Matrix4f[]{form.leftArm,form.rightArm,form.leftLeg,form.rightLeg,form.foreL,form.foreR,form.shinL,form.shinR,form.head,form.torso})
                check(part.isFinite()&&Math.abs(part.determinant()-1)<.001,"invalid player joint",f);
            for(boolean left:new boolean[]{false,true}){
                var arm=left?form.leftArm:form.rightArm;
                var leg=left?form.leftLeg:form.rightLeg;
                var fore=left?form.foreL:form.foreR;
                var shin=left?form.shinL:form.shinR;
                check(arm.transformPosition(Orbit.v(0,-.26f,0)).distance(
                        fore.transformPosition(Orbit.v(0,-.26f,0)))<.0001,"elbow gap",f);
                check(leg.transformPosition(Orbit.v(0,-.375f,0)).distance(
                        shin.transformPosition(Orbit.v(0,-.375f,0)))<.0001,"knee gap",f);
            }
            for(int j=0;j<10;j++){
                Orbit.Ring r=Orbit.ring(j,f);
                if(j==0&&f>=79&&f<539){
                    for(int sign:new int[]{1,-1}){
                        float planet=sign==1?1152:1280;
                        for(int a=0;a<360;a++){
                            float phi=Orbit.TAU*a/360;
                            Vector3f p=new Vector3f(r.center()).fma(Orbit.cosf(phi)*r.radius(),r.u())
                                    .fma(Orbit.sinf(phi)*r.vertical(),r.v());
                            float d=p.distance(0,sign==1?Orbit.ceiling(f)+planet:Orbit.baseY(f)-planet,-43);
                            check(d>=planet+Orbit.gauge(r.radius())-.001,"premature contact "+sign,f);
                        }
                    }
                }
                if(f>=497&&f<539){
                    // The descending hoop must clear both the hero and the low front lens.
                    for(Vector3f target:new Vector3f[]{camera.eye(),Orbit.v(0,1.35f,0)}){
                        Vector3f p=new Vector3f(target).sub(r.center());
                        float along=p.dot(r.u()),up=p.dot(r.v());
                        double inPlane=Math.hypot(along,up);
                        double offset=p.dot(new Vector3f(r.u()).cross(r.v()));
                        double gap=Math.hypot(inPlane-r.radius(),offset)-Orbit.gauge(r.radius());
                        check(gap>1.25,"lens or caster clipped by hoop "+j+" at "+gap,f);
                    }
                }
                if(f>=56&&f<=79)check(Orbit.spark(j,f).distance(first.center())<.0001,"spark escaped",f);
                if(f>79&&f<=125){
                    float separation=r.center().distance(center);
                    check(separation>Orbit.ring(j,f-.5f).center().distance(center),"fan folded inward",f);
                }
                if(f>=Orbit.SPREAD+1&&f<=211)
                    check(Math.abs(Orbit.spark(j,f).distance(r.center())-r.radius())<.001,"light detached",f);
                if(f>=56&&f<79)check(r.center().distance(first.center())<.0001,"split before summit",f);
                if(f>=79&&f<=Orbit.FREE){
                    float phase=Orbit.TAU*j/10;
                    var expected=new Vector3f(first.center()).sub(center).rotateY(phase).add(center);
                    check(r.center().distance(expected)<.001,"uneven spacing",f);
                    check(Math.abs(first.radius()-r.radius())<.001,"unequal growth",f);
                    check(new Vector3f(first.u()).rotateY(phase).distance(r.u())<.001,"turn",f);
                    check(new Vector3f(first.v()).rotateY(phase).distance(r.v())<.001,"tilt",f);
                }
                if(f>=Orbit.SPREAD&&f<=216)
                    check(r.center().distance(Orbit.ring(j,Orbit.SPREAD).center())<.0001,"early drift",f);
                float spin=Orbit.roll(j,f+.5f)-Orbit.roll(j,f);
                if(f<Orbit.SPREAD||f>=Orbit.LOCK)check(spin==0,"alloy moving",f);
                else check(spin>=0,"spin reversed",f);
                if(f>=Orbit.LOCK&&f<=Orbit.FREE){
                    var at=Orbit.ring(j,Orbit.LOCK);
                    check(Math.hypot(at.center().x-r.center().x,at.center().z-r.center().z)<.0001,"sliding footing",f);
                    check(r.u().distance(at.u())<.0001&&r.v().distance(at.v())<.0001,"locked axes",f);
                    check(Orbit.current(j,f+.5f)>Orbit.current(j,f),"stalled current",f);
                }
                if(f>=Orbit.HOME){
                    int side=j<5?1:-1;
                    var wrist=form.arm(side).transformPosition(Orbit.v(.056f*side,-.556f+.102f*(j%5),0));
                    wrist.y+=Orbit.ledge(f);
                    check(wrist.distance(r.center())<.001&&Math.abs(r.radius()-.224f)<.001,"lost band",f);
                }
                check(r.center().isFinite()&&r.u().isFinite()&&r.v().isFinite(),"finite hoop",f);
                check(Math.abs(r.u().dot(r.v()))<.001&&Math.abs(r.v().length()-1)<.001
                        &&Math.abs(r.u().length()-1)<.001,"orthonormal axes",f);
                if(f>=Orbit.landing(j)&&f<=Orbit.FREE){
                    float q=Orbit.tangent(r.radius(),r.vertical(),1280);
                    float low=r.center().y-r.vertical()*(float)Math.sqrt(1-q*q);
                    float checkY=Orbit.bed(f)+Orbit.gauge(r.radius())*(Orbit.bed(f)-Orbit.baseY(f)+1280)/1280;
                    check(Math.abs(low-checkY)<.002,"water contact",f);
                    if(f>=625&&f<Orbit.BURST)check(Orbit.sea(f)-low>1.5,"floating foot",f);
                }
                if(f>=628&&f<Orbit.BURST){
                    check(Orbit.baseY(f+.5f)>Orbit.baseY(f),"lower planet stalled",f);
                    check(Orbit.ceiling(f+.5f)<Orbit.ceiling(f),"upper planet stalled",f);
                    check(r.vertical()>2*Orbit.gauge(r.radius()),"collapsed hoop",f);
                }
                if(f>=Orbit.BURST){
                    check(Orbit.baseY(f+.5f)<Orbit.baseY(f),"lower recoil",f);
                    check(Orbit.ceiling(f+.5f)>Orbit.ceiling(f),"upper recoil",f);
                }
                if(f>=628&&f<=Orbit.FREE){
                    for(int sign:new int[]{1,-1}){
                        float planet=sign==1?1152:1280;
                        float x=Orbit.tangent(r.radius(),r.vertical(),planet);
                        Vector3f p=new Vector3f(r.center()).fma(-x*r.radius(),r.u())
                                .fma(sign*(float)Math.sqrt(1-x*x)*r.vertical(),r.v());
                        float d=p.distance(0,sign==1?Orbit.ceiling(f)+planet:Orbit.baseY(f)-planet,-43);
                        worst=Math.max(worst,Math.abs(d-planet-Orbit.gauge(r.radius())));
                        check(worst<.001,"world contact "+worst,f);
                    }
                }
            }
        }
        check(Orbit.ceiling(1145)-Orbit.baseY(1145)<11,"final compression",1145);
        check(Orbit.ceiling(1409)-Orbit.baseY(1409)>145,"worlds not separated",1349);
        for(int f:new int[]{0,628,740,904,1012,1152,1184,1409})
            System.out.printf("frame %d / lower %.2f upper %.2f gap %.2f hoop %.2f x %.2f%n",
                    f,Orbit.baseY(f),Orbit.ceiling(f),Orbit.ceiling(f)-Orbit.baseY(f),2*Orbit.width(f),2*Orbit.height(f));
        System.out.println("PASS / "+(Orbit.FRAMES*20)+" hoop samples, max contact error "+worst);
    }
}

