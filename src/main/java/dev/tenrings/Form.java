package dev.tenrings;

import org.joml.Matrix4f;
import static dev.tenrings.Orbit.*;


/** Joint pivots in block units, matching the player part origins used by PlayerModel. */
final class Form {
    // frame, waist yaw, lean, weight shift, foot spread, left sweep/elevation, right sweep/elevation, gaze
    private static final float[][] KEYS={
        {0,0,1,0,.08f,18,-76,-18,-76,0},
        {18,-33,14,-.08f,.30f,-31,-17,-95,6,9},
        {33,-57,24,-.13f,.52f,-38,5,-32,-39,12},
        {39,-25,13,-.06f,.39f,4,24,-13,5,26},
        {48,14,-15,.04f,.21f,31,69,-31,70,48},
        {61,24,-11,.09f,.35f,68,46,-38,59,42},
        {96,40,-8,.14f,.47f,92,7,-8,49,39},
        {146,-18,-6,-.08f,.41f,8,55,-100,-13,26},
        {193,-38,10,-.09f,.54f,-24,18,-93,5,21},
        {216,-49,7,-.04f,.56f,15,-40,14,57,27},
        {235,-53,6,.045f,.53f,12,-34,18,54,30},
        {249,-42,12,.083f,.61f,25,-24,21,35,21},
        {265,-15,20,-.04f,.67f,68,8,24,19,19},
        {281,8,11,-.115f,.61f,84,25,77,4,27},
        {298,-24,16,.047f,.65f,46,34,27,-17,19},
        {312,-49,17,.11f,.64f,-5,31,-8,-29,18},
        {325,-58,17,.097f,.65f,-17,33,-81,-18,12},
        {337,-20,18,.074f,.57f,-55,1,-57,7,-13},
        {349,-7,24,.01f,.65f,-41,-6,39,9,-18},
        {358,11,24,-.068f,.66f,11,-7,69,5,-17},
        {367,24,21,-.1f,.63f,83,0,74,1,-16},
        {376,12,13,-.03f,.57f,102,13,-46,12,6},
        {385,-12,-7,.042f,.50f,39,53,-68,46,52},
        {425,19,-6,.055f,.39f,52,56,-39,23,45},
        {446,4,-4,0,.41f,24,45,-19,39,45},
        {462,0,-6,0,.38f,21,52,-18,53,56},
        {479,-3,-5,0,.39f,29,58,-30,58,56},
        {490,-9,4,-.04f,.47f,36,29,-51,34,45},
        {497,46,15,-.12f,.72f,119,1,17,66,21},
        {502,52,12,-.14f,.69f,117,-8,51,71,24},
        {507,23,4,-.08f,.62f,112,8,55,39,27},
        {512,-12,8,.05f,.61f,58,51,-51,1,23},
        {516,-43,14,.113f,.68f,-61,52,-46,-19,24},
        {521,-65,21,.146f,.73f,-128,21,-28,-26,13},
        {525,-47,16,.089f,.66f,-86,14,-13,-9,19},
        {530,-23,7,.049f,.59f,12,16,1,12,27},
        {536,-11,-4,.016f,.54f,29,25,-14,39,43},
        {544,3,-10,0,.47f,32,57,-31,61,53},
        {568,4,-8,0,.54f,25,63,-33,61,48},
        {645,1,17,0,.67f,52,37,-52,37,32},
        {695,1,-10,0,.52f,39,61,-39,61,47},
        {1004,13,3,.075f,.61f,59,38,6,64,45},
        {1022,11,-4,.042f,.62f,65,44,14,54,44},
        {1058,2,7,-.08f,.67f,76,27,8,52,41},
        {1083,-8,13,-.09f,.69f,69,20,1,42,37},
        {1097,0,-6,0,.56f,48,54,-48,54,54},
        {1142,-17,21,-.09f,.71f,8,15,-29,18,25},
        {1159,4,-18,0,.33f,36,77,-36,77,61},
        {1191,6,-14,.02f,.44f,97,40,-97,40,38},
        {1215,-5,-9,0,.52f,79,43,-83,42,39},
        {1233,-21,5,-.095f,.67f,91,13,-63,26,24},
        {1246,-14,11,-.07f,.66f,61,8,-57,22,21},
        {1251,14,-9,.078f,.64f,54,39,-81,31,28},
        {1256,2,5,.05f,.68f,73,17,-58,11,21},
        {1262,-19,-5,-.07f,.68f,75,23,-67,34,17},
        {1268,4,10,.051f,.69f,39,13,-52,23,12},
        {1273,17,20,.09f,.73f,-26,11,28,19,2},
        {1278,9,21,.07f,.72f,-38,9,38,11,-8},
        {1285,-14,-3,-.04f,.56f,94,-13,-97,-9,4},
        {1294,-9,2,-.02f,.48f,65,-35,-56,-38,18},
        {1307,0,0,0,.32f,7,-67,-9,-69,29},
        {1350,0,0,0,.07f,7,-87,-7,-87,0}
    };
    static final float DEG=PI/180;
    final Matrix4f torso,head,leftArm,rightArm,leftLeg,rightLeg;
    final Matrix4f foreL,foreR,shinL,shinR;
    final float strain;
    private static final float[][] GUARD={
        {0,0,0},{31,63,56},{45,7,9},{56,4,6},{90,24,28},{182,28,51},
        {214,15,66},{235,17,62},{258,62,44},{273,84,29},{290,65,33},{303,18,48},
        {315,13,72},{330,24,50},{349,11,63},{360,7,56},{374,11,18},{385,9,9},
        {450,21,25},{480,12,19},{497,24,36},{502,33,44},{507,8,68},
        {512,12,31},{516,21,17},{521,72,9},{525,83,17},{530,39,8},{536,28,9},{544,10,9},
        {649,37,35},{688,15,19},{1110,16,17},{1141,57,53},{1159,4,5},{1236,25,19},{1251,34,22},{1263,28,40},{1277,57,41},{1285,16,19},{1318,0,0}
    };
    // Shared time derivatives on both sides of every key preserve momentum through a pose.
    private static float[] sample(float[][] keys,float f){
        int j=1;
        while(j<keys.length-1&&keys[j][0]<f)j++;
        float[] prev=keys[Math.max(0,j-2)],a=keys[j-1],b=keys[j],next=keys[Math.min(keys.length-1,j+1)];
        float dt=b[0]-a[0],u=Math.max(0,Math.min(1,(f-a[0])/dt));
        float[] out=new float[a.length];
        for(int i=1;i<a.length;i++){
            float m=(b[i]-prev[i])/(b[0]-prev[0]);
            float n=(next[i]-a[i])/(next[0]-a[0]);
            out[i]=mix(a[i],b[i],u*u*(3-2*u))+dt*u*(1-u)*((1-u)*m-u*n);
        }
        return out;
    }
    Form(float f){this(f,0,0);}
    /** The upper body keeps the form while a moving caster's feet follow the walk cycle. */
    Form(float f,float stride,float walk){
        float[] pose=sample(KEYS,f),waist=sample(KEYS,f+2.4f),guard=sample(GUARD,f-1.2f);
        strain=(impact(f)*.17f+.039f*load(f))*(1-s(BURST,FREE,f));
        float yaw=pose[1]*DEG,spread=waist[4]+strain;
        float step=s(236,267,f)-s(285,312,f);
        float coil=s(473,497,f)-s(539,565,f);
        float bank=coil*(.103f*sinf((f-504)*.211f)-.055f);
        float tremor=(s(991,1031,f)-s(1080,1099,f))*(sinf(f*.66f)+.43f*sinf(f*1.41f));
        float tilt=pose[2]*DEG+strain+.027f*tremor;
        float hip=.741f-.41f*spread*spread;
        float x=waist[3],z=.04f-.11f*s(199,232,f)+.11f*s(246,279,f)-.09f*s(294,319,f);
        float brace=s(8,35,f)*(1-s(1224,1296,f));
        float lunge=s(173,214,f)-s(326,354,f);
        float foot=.165f+.165f*brace+.092f*coil, lx=foot-.095f*step,lz=-.27f*lunge+.129f*step-.18f*coil;
        float rz=.191f*lunge+.17f*coil, rise=.099f*sinf(step*PI);
        float swing=.36f*sinf(stride),right0=walk*.13f*Math.max(0,-cosf(stride));
        lx=mix(lx,.13f,walk);lz=mix(lz,-swing,walk);foot=mix(foot,.13f,walk);rz=mix(rz,swing,walk);
        rise=mix(rise,.13f*Math.max(0,cosf(stride)),walk);lunge*=1-walk;hip=mix(hip,.735f,walk);
        hip=Math.min(hip,Math.min(maxHip(lx-x-.12f,lz-z)+rise,maxHip(.12f-foot-x,rz-z)+right0));
        Matrix4f[] left=leg(x,z,hip,1,lx,lz,rise,lunge);
        Matrix4f[] right=leg(x,z,hip,-1,-foot,rz,right0,lunge);
        leftLeg=left[0];shinL=left[1];rightLeg=right[0];shinR=right[1];
        torso=new Matrix4f().translate(x,hip,z).rotateY(yaw)
                .rotateX(-tilt).rotateZ(-pose[3]*.7f+bank).translate(0,.75f,0);
        float focus=s(180,215,f)-s(322,352,f);
        float gaze=mix(-.64f*sinf(yaw),Math.max(-1.11f,-.94f-yaw),focus);
        gaze=mix(gaze,-yaw*.77f,coil);
        head=new Matrix4f(torso).rotateY(gaze+.017f*tremor).rotateX(pose[9]*DEG*.78f+tilt-.032f*tremor);
        leftArm=limb(1,pose[5],pose[6]-.57f*guard[1],f);
        rightArm=limb(-1,pose[7],pose[8]-.57f*guard[2],f);
        foreL=lower(leftArm,.26f,guard[1]*DEG);
        foreR=lower(rightArm,.26f,guard[2]*DEG);
    }
    private static float maxHip(float dx,float dz){
        return (float)Math.sqrt(Math.max(0,.748f*.748f-dx*dx-dz*dz));
    }
    private Matrix4f[] leg(float x,float z,float hip,int side,float footX,float footZ,float lift,float lunge){
        float dx=footX-(x+.12f*side),dz=z-footZ,dy=hip-lift;
        float reach=(float)Math.hypot(dx,dy);
        float bend=(float)Math.acos(Math.min(1,Math.hypot(reach,dz)/.75));
        Matrix4f thigh=new Matrix4f().translate(x+.12f*side,hip,z)
                .rotate((side>0?.81f:.55f)*lunge,new org.joml.Vector3f(dx,-dy,-dz).normalize())
                .rotateZ((float)Math.atan2(dx,dy)).rotateX((float)Math.atan2(dz,reach)+bend);
        return new Matrix4f[]{thigh,lower(thigh,.375f,-2*bend)};
    }
    private static Matrix4f lower(Matrix4f origin,float pivot,float angle){
        return new Matrix4f(origin).translate(0,-pivot,0).rotateX(angle).translate(0,pivot,0);
    }
    private Matrix4f limb(int side,float az,float el,float f){
        float whip=(s(477,497,f)-s(537,559,f))*sinf((f-506)*.213f);
        return new Matrix4f(torso).translate(.3125f*side,-.125f+.074f*side*whip,-.069f*side*whip)
                .rotateY(-az*DEG).rotateX(PI*.5f+el*DEG-strain*(1.01f+.28f*sinf(.62f*f+side)));
    }
    Matrix4f arm(int side){return side>0?foreL:foreR;}
}
