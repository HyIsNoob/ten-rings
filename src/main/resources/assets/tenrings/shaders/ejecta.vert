#version 150
uniform mat4 vp;
uniform vec3 eye,contacts;
uniform float omega,frame,ceiling,baseY,impact,strain;
uniform int kind;
uniform vec3 catchPoint;
uniform float catchAge;
out vec2 local;
out vec4 state;
out float distanceFade;
float hash(float p){
    vec3 q=fract(vec3(p)*vec3(.1031,.103,.0973));
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
void main(){
    const float TAU=6.2831853;
    int id=kind==7?gl_InstanceID:gl_VertexID/6;
    vec2 quad[6]=vec2[6](vec2(-1,-1),vec2(-1,1),vec2(1,1),vec2(-1,-1),vec2(1,1),vec2(1,-1));
    local=quad[gl_VertexID%6];
    float seed=float(id+kind*763);
    float t=frame/30.;
    float a=hash(seed+3.),b=hash(seed+52.),c=hash(seed+156.),e=hash(seed+4.);
    float side=(id%20>=10)?1.:-1.;
    float age=fract(a+t*(.24+b*.19));
    if(kind==1)age=fract(a+t*(.75+.38*e));
    float lag=kind==1?age*.54:age*1.84;
    float az=contacts.z+TAU*.1*float(id%10)-lag*omega;
    vec3 axis=vec3(sin(az),0.,cos(az));
    vec3 tangent=vec3(axis.z,0.,-axis.x);
    vec3 up=vec3(0.,-side,0.);
    float reach=side>0.?contacts.y:contacts.x;
    float altitude=side>0.?ceiling:baseY;
    float radius=side>0.?1152.:1280.;
    float curvature=radius-sqrt(radius*radius-reach*reach);
    vec3 pole=vec3(0.,altitude+side*curvature,-43.)+reach*axis;
    vec3 pos=pole;
    float w=1.,h=1.;
    vec3 vel=up;
    float alpha=smoothstep(617.,638.,frame);
    if(kind==9){
        float dt=catchAge/30.;
        float phi=TAU*c;
        float speed=1.+5.*b;
        vel=vec3(cos(phi),sin(phi),1.34*(e-.5))*speed;
        pos=catchPoint+vel*(dt/(1.+dt*1.75))-vec3(0.,dt*dt*2.8,0.);
        vel.y-=5.6*dt;
        w=.005+.011*a;h=w*(1.+speed*1.7*exp(-dt*4.));
        alpha=exp(-dt*4.)*(1.-smoothstep(.41,.79,dt));
    }else if(kind>=6){
        float phi=TAU*c;
        vec3 dir=axis*cos(phi)+tangent*sin(phi);
        float dt=(frame-539.)/30.;
        float seedAge=fract(a+dt*(.41+.26*b));
        float elapsed=seedAge/(.41+.26*b);
        float rise=1.-exp(-dt*.96);
        float vigour=.62+impact*.87+.32*exp(-dt*.6);
        float speed=(6.8+10.6*e)*vigour;
        float dist=elapsed*(2.2+6.2*hash(seed+64.));
        float above=elapsed*(speed-6.42*elapsed);
        vec3 base=vec3(0.,baseY-curvature,-43.)+axis*contacts.x;
        pos=base+dir*(1.45+dist)+vec3(0.,above,0.);
        vel=dir*6.+vec3(0.,speed-12.84*elapsed,0.);
        age=seedAge;
        alpha=smoothstep(0.,.5,dt-elapsed*.41)*(1.-smoothstep(.67,1.,seedAge));
        alpha*=1.-smoothstep(910.,1018.,frame);
        if(kind==7){
            int face=gl_VertexID/6;
            vec3 n=vec3(0.);n[face/2]=face%2==0?1.:-1.;
            vec3 u=n.y==0.?normalize(cross(vec3(0.,1.,0.),n)):vec3(1.,0.,0.);
            vec3 v=cross(n,u);
            float spin=phi+elapsed*(2.+e*6.);
            vec3 ax=normalize(vec3(b,.7,c-.44));
            vec3 q=n+u*local.x+v*local.y;
            q*=vec3(.62+b,.47+c,.81);
            float scale=(.014+.124*pow(hash(seed+66.),4.))*alpha*smoothstep(3.,12.,distance(eye,pos));
            q=q*cos(spin)+cross(ax,q)*sin(spin)+ax*dot(ax,q)*(1.-cos(spin));
            n=n*cos(spin)+cross(ax,n)*sin(spin)+ax*dot(ax,n)*(1.-cos(spin));
            float key=max(.0,dot(n,normalize(vec3(.7,.52,-.91))));
            float hot=max(.0,dot(n,-dir));
            gl_Position=vp*vec4(pos+q*scale,1.);
            state=vec4(key,hot,b,alpha);
            distanceFade=smoothstep(1.,5.,distance(eye,pos));return;
        }
        if(kind==6){
            vec3 wind=dir*(2.+7.*seedAge+2.*b)+vec3(0.,.15+seedAge*(2.+6.*e),0.);
            pos=base+wind+axis*2.4;
            w=.68+seedAge*(2.8+2.*b);h=w*(.81+.31*c);
            vel=vec3(.1,.88,.2);
            alpha=sin(seedAge*3.14159)*smoothstep(0.,.72,dt)*.61*(1.-smoothstep(772.,969.,frame));
        }else{
            w=.008+.012*e;h=w*(3.+4.*b);
            alpha*=.73;
        }
    }else if(kind==5){
        float dt=max(0.,(frame-1152.)/30.-.24*e);
        float pitch=(a-.5)*(id%4==0?1.4:.31);
        float phi=b*TAU;
        vec3 ray=normalize(vec3(cos(phi),pitch,sin(phi)));
        float speed=41.+171.*c*c;
        pos=vec3(0.,9.,-43.)+ray*(4.+speed*log(1.+1.68*dt));
        vel=ray;
        w=.086+.22*e;
        h=w*(1.+26.*exp(-dt*1.24)*c);
        alpha=smoothstep(0.,.07,dt)*exp(-dt*.73)*(1.-smoothstep(1.4,5.5,dt));
    }else if(kind==0){
        // Turbulent plumes driven sideways by the moving contact patch.
        float wave=age*4.7+c*6.28;
        pos+=axis*(age*(9.+16.*e)+sin(wave)*1.9)
            +tangent*((c-.5)*(4.+age*21.)+cos(wave)*1.5)
            +up*(age*(3.+5.*b)+sin(wave)*1.8);
        w=2.6+age*(4.+6.6*b);
        h=w*(.65+.37*c);
        alpha*=smoothstep(0.,.08,age)*(1.-smoothstep(.46,1.,age));
    }else if(kind==1){
        // Ballistic sparks. Gravity points back towards the emitting world.
        vec3 u=(axis*(.25+1.35*c)+tangent*(b-.5)*2.)*11.;
        float speed=3.+c*11.;
        pos+=u*age+up*(age*speed-age*age*10.+.42);
        vel=u+up*(speed-20.*age);
        w=.008+.052*e*e;
        h=w*(4.+13.*b+impact*18.);
        alpha*=1.-smoothstep(.24,.97,age);
    }else if(kind==2){
        // Ash in the lower sky, rising on the updraft around the caster.
        float ang=c*TAU+t*(b*.29+.03);
        float r=3.+47.*e*e;
        pos=vec3(cos(ang)*r,age*(4.+20.*e),sin(ang)*r-7.);
        vel=vec3(-sin(ang)*r*.3,5.,cos(ang)*r*.3);
        w=.004+.016*b;
        h=w*(1.+c*4.);
        alpha=smoothstep(31.,55.,frame)*sin(age*3.141593);
    }else if(kind==4){
        float wave=clamp((frame-300.)/112.,0.,1.);
        float ang=c*TAU+wave*(2.+e*.7);
        float r=.25+.69*b+wave*wave*(.81+1.89*e)+.18*sin(ang*5.);
        pos=vec3(cos(ang)*r,.12+age*(.45+.33*b),sin(ang)*r);
        vel=vec3(-sin(ang),.13,cos(ang));
        w=.23+.29*b;h=w*1.52;
        // Keep the leading edge of the snow sheet below the knees
        // until the overhead cut, where the full vortex is visible.
        float lift=smoothstep(.4,2.8,eye.y);
        pos.y*=mix(.59,1.,lift);
        alpha=sin(age*3.14159)*sin(wave*3.14159)*mix(.18,.88,lift);
    }else{
        // Dark rocky cloud banks and embers close to the casting platform.
        float ang=c*TAU+.235*t;
        float r=.95+8.*b+age*age*3.;
        float low=smoothstep(1.,5.,r);
        pos=vec3(cos(ang)*r,.02-.51*low+age*(.23+1.27*e*low),sin(ang)*r);
        w=(.65+2.5*b)*(1.+age*.65);h=w*(.32+.42*low);
        vel=mix(up,vec3(cos(ang),0.,sin(ang)),smoothstep(2.,3.5,eye.y));
        alpha=sin(age*3.14159)*(.26+.69*smoothstep(190.,300.,frame))*(.24+.68*low);
        alpha*=1.-smoothstep(7.,14.,length(eye));
    }
    if(kind<2&&side<0.)alpha*=.07;
    if(kind==2)alpha*=1.-.81*smoothstep(336.,414.,frame);
    vec3 look=normalize(eye-pos);
    vec3 x=normalize(cross(look,vel));
    vec3 y=cross(x,look);
    float dist=distance(eye,pos);
    distanceFade=smoothstep(.8,3.5,dist)*(1.-smoothstep(132.,260.,dist));
    if(kind==5)distanceFade=smoothstep(9.,62.,dist);
    vec3 vertex=pos+w*x*local.x+h*y*local.y;
    gl_Position=vp*vec4(vertex,1.);
    state=vec4(age,b,c,alpha);
}
