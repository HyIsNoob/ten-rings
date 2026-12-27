#version 150
// Expanding wave front with an oblate band of incandescent plasma in the orbital plane.
in vec2 uv;
out vec4 color;
uniform vec3 eye;
uniform float frame,baseY,ceiling;
uniform mat4 vp,inverseVP;
uniform sampler2D fields;
const vec3 blue=vec3(.089,.46,1.);
const vec3 amber=vec3(1.,.31,.041);
float sat(float x){return clamp(x,0.,1.);}
void main(){
    vec4 w=inverseVP*vec4(uv*2.-1.,.4,1.);
    vec3 d=normalize(w.xyz/w.w-eye);
    vec3 c=vec3(0.,9.,-43.);
    vec3 o=eye-c;
    float near=-dot(o,d);
    if(near<0.)discard;
    float charge=smoothstep(1102.,1152.,frame);
    float t=max(0.,(frame-1152.)/30.);
    float blast=smoothstep(0.,.11,t);
    float radius=6.+228.*log(1.+t*2.4);
    vec3 q=o+d*near;
    float r=length(q);
    float along=sqrt(max(0.,radius*radius-r*r));
    float travel=max(.1,near-along);
    vec3 p=o+d*travel;
    vec4 proj=vp*vec4(eye+travel*d,1.);
    gl_FragDepth=clamp(.5+.5*proj.z/proj.w,0.,1.);
    vec3 n=p/max(radius,r);
    vec4 cloud=texture(fields,n.xy*.44+n.z*.21+vec2(.03,-.06)*t);
    vec4 noise=texture(fields,n.zy*1.17+cloud.rg*.26+.033*t);
    float fleck=sat(.67*cloud.g+.55*noise.b+.31*noise.r);
    float ridge=abs(r-radius+(fleck-.69)*(2.+radius*.038));
    float rim=exp(-ridge/(1.4+.018*radius));
    float veil=exp(-ridge/(5.+.078*radius));
    float band=exp(-abs(p.y+(cloud.b-.5)*radius*.072)/(1.9+.047*radius));
    float inside=1.-smoothstep(radius,radius+7.,r);
    float fade=exp(-t*1.24)*blast*smoothstep(1.,89.,travel);
    vec3 point=p+c;
    float clearance=min(distance(point,vec3(0.,ceiling+1152.,-43.))-1152.,
                        distance(point,vec3(0.,baseY-1280.,-43.))-1280.);
    float edge=smoothstep(0.,9.+radius*.046,clearance);
    vec3 fire=mix(amber,blue,smoothstep(.01,.85,t+.28*cloud.r));
    vec3 light=(rim*1.77+veil*.47)*fire*pow(fleck,3.)*fade;
    light+=inside*band*fire*(.33+3.2*fleck*fleck)*fade;
    light+=inside*blue*.28*pow(fleck,4.)*fade;
    light*=edge;
    float angle=atan(q.y,q.x);
    float rays=pow(sat(.58+.37*sin(15.*angle+sin(angle*7.))+.2*sin(71.*angle)),7.);
    light+=mix(amber,blue,blast*.54)*rays*charge*exp(-t*3.3-r/61.)*edge*(.45+blast*3.6);
    float source=exp(-r/(3.8+charge*2.+min(20.,27.*t)));
    light+=mix(amber,vec3(.65,.87,1.),blast)*source*edge*charge*(1.1+blast*10.)*exp(-t*2.4);
    light+=amber*edge*charge*exp(-abs(q.y)*.54-abs(q.x)*.013-t*2.9)*(.71+2.*blast);
    // A broken, incandescent shell expands behind the faster pressure front.
    float shell=abs(r-(4.+92.*log(1.+1.13*t))+(noise.b-.5)*7.);
    float plasma=exp(-shell/(1.24+3.7*t))*blast*exp(-1.39*t);
    float fragments=pow(sat(.34+noise.b*.53+cloud.g*.42),4.);
    light+=edge*plasma*mix(amber,vec3(.019,1.,.68),noise.g)*(1.43+fragments*7.7);
    light+=edge*inside*band*amber*fragments*fade*.73;
    // A second, slower shock curls along the opening gap, backlit at the limb.
    float fan=abs(q.y-q.x*.13)-(.035+.041*cloud.b)*abs(q.x);
    float fracture=exp(-abs(fan)/(1.7+.048*r))*exp(-r/150.);
    float spread=smoothstep(.04,.16,t)*exp(-t*1.95);
    light+=edge*spread*(vec3(1.,.45,.1)*fracture*5.+vec3(.065,.67,1.)*
            pow(sat(.54+.46*sin(angle*51.+2.6*noise.r)),13.)*exp(-r/90.)*3.);
    light*=1.-.87*smoothstep(1140.,1151.,frame)*(1.-smoothstep(1152.,1157.,frame));
    color=vec4(clamp(light,0.,30.),0.);
}
