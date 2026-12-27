package dev.tenrings;

import java.util.Random;

/** The wound left by ten hoops: a stepped crater in a sunken basin of broken slabs, ten
 * branching rifts and the crust they heave up. Client and server build it from the same seed. Distances are in blocks. */
final class Footprint {
    static final int REACH=110, DEPTH=60, RADIUS=150, COUNT=10, LIFT=21, BASIN=90;
    static final double CRATER=41;
    private static final double SAG=40;
    private static final double STEP=Math.PI*2/COUNT;
    private final double yaw, sin, cos, phase;
    private final int salt;
    private final Arm[] arms=new Arm[COUNT];
    private record Fork(double at,double angle,double length,double width){}
    private record Arm(double length,double width,double depth,double bend,double phase,double shear,Fork[] forks){
        double drift(double r){
            return bend*r+smooth(r/32)*(3.1*Math.sin(r*.071+phase)+1.5*Math.cos(.19*r+shear)+.6*Math.sin(.43*r+phase+shear));
        }
    }
    // Clients rebuild the same wound for the aftermath, without a larger packet.
    static long seed(long id){return id*0x9E3779B97F4A7C15L^0x7E217;}
    Footprint(double yaw,long seed){
        this.yaw=yaw;
        sin=Math.sin(yaw);
        cos=Math.cos(yaw);
        Random random=new Random(seed);
        phase=random.nextDouble()*6.28;
        salt=random.nextInt();
        for(int i=0;i<COUNT;i++){
            double slope=Math.cos((i+.5)*STEP);
            // Shorten the two rearward cracks to leave a safe approach.
            double length=slope<-.8?82+random.nextDouble()*5:126+random.nextDouble()*(RADIUS-127);
            Fork[] forks=new Fork[3];
            for(int k=0;k<3;k++){
                int side=(k+i)%2==0?1:-1;
                forks[k]=new Fork(length*(.44+.17*k+.06*random.nextDouble()),side*(.42+.3*random.nextDouble()),
                        length*(.30-.06*k)*(.8+.4*random.nextDouble()),3.7-.4*k+random.nextDouble());
            }
            arms[i]=new Arm(length,8.4+2.6*random.nextDouble(),21+8*random.nextDouble(),
                    random.nextDouble()*.1-.05,random.nextDouble()*6.28,random.nextDouble()*6.28,forks);
        }
    }
    private static double smooth(double v){
        v=Math.min(1,Math.max(0,v));
        return v*v*(3-2*v);
    }
    double hash(int x,int z){
        int h=x*374761393+z*668265263+salt;
        h=(h^h>>>13)*1274126177;
        return ((h^h>>>16)&0xffff)/65536.;
    }
    /** How far the land between the rifts has sagged, or 0 outside the ragged cliff. The
     * cliff stands nearer behind, towards the caster. */
    private double basin(int x,int z,double edge,double rim,double grit){
        if(rim>=edge+5.5)return 0;
        // Irregular slabs: the nearest of one jittered point per 14 block cell.
        double u=(x+1.3*grit)/14,v=(z+2*Math.sin(x*.29+phase))/14,near=9,next=9,du=0,dv=0;
        int iu=(int)Math.floor(u),iv=(int)Math.floor(v),si=0,sj=0;
        for(int i=iu-1;i<=iu+1;i++)for(int j=iv-1;j<=iv+1;j++){
            double a=u-i-.15-.7*hash(i,j),b=v-j-.15-.7*hash(i+51,j-77),d=a*a+b*b;
            if(d<near){next=near;near=d;du=a;dv=b;si=i;sj=j;}
            else next=Math.min(next,d);
        }
        edge+=11*hash(si-19,sj+23)-5.5;
        if(rim>=edge)return 0;
        double q=Math.min(1,(edge-rim)/(edge-CRATER));
        double floor=7+(SAG-7)*Math.pow(q,.42),bench=Math.round(floor/7)*7;
        floor+=(bench-floor)*.6;
        // Every slab settles and tilts on its own; a few hang far above their neighbours.
        double slab=(hash(si+7,sj-13)-.5)*9-(hash(si-41,sj+5)>.8?10:0)
                +14*((hash(si+17,sj+71)-.5)*du+(hash(si-71,sj-17)-.5)*dv);
        double crack=Math.sqrt(next)-Math.sqrt(near)<.1?3:0;
        return Math.max(6,floor+slab*(.25+.75*Math.min(1,q*2.5))+crack);
    }
    // The furthest column in a 6 x 6 patch is < 4 blocks from its centre.
    boolean nearPatch(double x,double z){
        return x*x+z*z<=(RADIUS+4)*(RADIUS+4)&&z*cos-x*sin>=-94;
    }
    // The squeezed hoops drive the ground down in six failures, each sooner, wider and deeper
    // than the last. Then the burst (pass BURST) tears the whole surface and FULL caves it in.
    static final int[] TICKS={332,372,408,440,468,492}, REACHES={40,58,76,92,106,118};
    private static final int[] LIMITS={6,7,8,10,14,19}, HEAVES={2,4,6,8,10,12};
    static final int BURST=6, FULL=7, SKIM=31;
    /** How much of a column is gone after a pass. */
    static int sunk(int depth,double r,int pass){
        if(pass<0||depth<=0)return 0;
        if(pass>=FULL)return depth;
        if(pass==BURST)return Math.max(Math.min(depth,SKIM),sunk(depth,r,BURST-1));
        return r<=REACHES[pass]?Math.min(depth,LIMITS[pass]):0;
    }
    /** The pass that levers a slab up. Low ones tilt under the load, the tall ones wait for the burst. */
    static int raised(int lift,double r){
        for(int i=0;i<BURST;i++)if(lift<=HEAVES[i]&&r<=REACHES[i])return i;
        return BURST;
    }
    /** Radius of the broken ground while the load grows. */
    static float front(float tick){
        float at=0;
        for(int i=0;i<BURST;i++)at+=(REACHES[i]-(i==0?0:REACHES[i-1]))*Orbit.s(TICKS[i],TICKS[i]+11,tick);
        return at;
    }
    int depth(int x,int z){return Math.max(0,shape(x,z));}
    /** Positive: blocks to remove. Negative: blocks the crust is pushed up. */
    int shape(int x,int z){
        if(x==0&&z==0)return DEPTH;
        double r2=x*x+z*z;
        if(r2>RADIUS*RADIUS||z*cos-x*sin< -90)return 0;
        double r=Math.sqrt(r2);
        double sector=(Math.atan2(x,z)+yaw)/STEP;
        int index=(int)Math.floor(sector);
        // Correlated broad shelves plus individual chipped edge blocks.
        double grit=Math.sin(x*.73+z*.41+phase)*Math.cos(z*.67-x*.13)
                +.49*Math.sin(x*1.93-z*2.74+phase);
        double rim=r+Math.min(1,r*.06)*(grit*1.3+3.1*Math.sin(5*x/(r+1)+phase)*Math.cos(4*z/(r+1)-phase)+1.6*Math.sin(z*.21+x*.17+phase));
        double bowl=DEPTH*Math.pow(Math.max(0,1-rim/CRATER),1.12);
        // Broken benches. The wall reads as layers of rock instead of a smooth cone.
        double bench=Math.round(bowl/7)*7;
        bowl=bowl<2?bowl:bowl+(bench-bowl)*.72;
        // How far round to the caster's side, 0..1. The basin is narrower there.
        double rear=smooth((x*sin-z*cos)/r),edge=BASIN-10*rear;
        double sag=basin(x,z,edge,rim,grit);
        // The crater keeps its own depth below the sagged floor.
        double cut=bowl+sag*(1-bowl/DEPTH), rift=0, shoulder=0;
        for(int k=-1;k<=1;k++){
            Arm arm=arms[Math.floorMod(index+k,COUNT)];
            double a=(sector-index-k-.5)*STEP;
            double along=r*Math.cos(a),cross=r*Math.sin(a);
            if(along<=0)continue;
            double t=along/arm.length;
            if(t<1){
                double dx=cross-arm.drift(along),flank=dx<0?-1:1;
                double width=arm.width*(1-.62*t*t)+1.5*Math.sin(.18*along+arm.phase+flank*arm.shear)
                        +.9*Math.cos(.37*along+arm.shear)+grit;
                width=Math.max(2.6,width)*(1-.62*smooth((t-.82)/.18));
                double inside=1-Math.abs(dx)/width;
                double deep=arm.depth*(1-.74*t*t)+2.6*Math.sin(along*.13+arm.shear);
                // Near-vertical upper walls with a ragged floor below them.
                if(inside>0)rift=Math.max(rift,deep*Math.min(1,.34+1.02*Math.pow(inside,.8)));
                else shoulder=Math.max(shoulder,(1-t*.72)*(1-(Math.abs(dx)-width)/8));
            }
            for(Fork fork:arm.forks){
                double fx=along-fork.at,fy=cross-arm.drift(fork.at);
                double u=fx*Math.cos(fork.angle)+fy*Math.sin(fork.angle),v=fy*Math.cos(fork.angle)-fx*Math.sin(fork.angle);
                if(u<0||u>fork.length)continue;
                double q=u/fork.length,dx=v-1.7*Math.sin(u*.27+fork.at)-.7*Math.cos(u*.61);
                double width=fork.width*(1-.68*q)+grit*.5,inside=1-Math.abs(dx)/Math.max(1.1,width);
                if(inside>0)rift=Math.max(rift,(16-11*q)*Math.min(1,.4+inside));
                else shoulder=Math.max(shoulder,.42*(1-q)*(1-(Math.abs(dx)-width)/3.5));
            }
        }
        // Inside the basin a rift still cuts below the slabs beside it.
        cut=Math.max(rift,sag>0?cut+(.75+.45*rear)*rift*smooth((r-18)/26):cut);
        // Two broken ring faults join the rifts where the crust slumped inwards.
        double around=Math.atan2(x,z)*3+phase;
        for(int k=0;k<2;k++){
            double at=61+31*k+4*Math.sin(around)+2.2*Math.sin(2.7*around+k)+1.6*Math.sin(x*.31-z*.23);
            double gap=Math.sin(around*(1.9+k)+k*2.1)+.35;
            if(gap>0)cut=Math.max(cut,(10-3*k)*Math.min(1,gap*2)*Math.max(0,1-Math.abs(r-at)/(2.7-.5*k+.8*grit)));
        }
        if(cut>=.8){
            double erosion=grit*1.65*smooth(r/7);
            return Math.min(DEPTH,Math.max(1,(int)Math.round(cut+erosion)));
        }
        // Slabs of crust levered up along every edge. Three-block facets share one height.
        double lip=rim<edge-5.5?0:1.9*Math.max(0,1-Math.max(0,rim-edge)/19);
        double heave=Math.max(shoulder,lip);
        int cx=Math.floorDiv(x+(int)(2*Math.sin(z*.4)),3),cz=Math.floorDiv(z,3);
        double slab=hash(cx,cz);
        if(heave>.06){
            double h=heave*(slab>.52?3.5+19*(slab-.52):slab*3.4)*(1-.35*smooth(r/RADIUS));
            // Every facet leans back from the edge that levered it.
            double lean=.5+.5*hash(cx+31,cz)*(Math.floorMod(x+(int)(2*Math.sin(z*.4)),3)+Math.floorMod(z,3))/2;
            return -(int)Math.min(LIFT,Math.round(h*lean+grit*.7*heave));
        }
        // Boulders thrown clear of the crater.
        int bx=Math.floorDiv(x,11),bz=Math.floorDiv(z,11);
        double pick=hash(bx+977,bz-331);
        if(pick<.2*(1-r/RADIUS)+.03){
            double size=1.3+13*pick,ox=x-bx*11-3-5*hash(bx,bz+55),oz=z-bz*11-3-5*hash(bx+55,bz);
            double h=size*size-ox*ox-oz*oz;
            if(h>0)return -(int)Math.round(Math.sqrt(h)*1.35);
        }
        return 0;
    }
}
