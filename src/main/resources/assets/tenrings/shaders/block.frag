#version 150
in vec3 P,N,local;
uniform vec3 albedo,eye;
uniform sampler2D fields;
uniform float frame;
out vec4 color;
void main(){
    if(distance(P,eye)<1.08&&P.y>.01)discard;
    float lit=smoothstep(198.,535.,frame);
    vec3 key=mix(vec3(1.,.31,.074),vec3(.31,.61,1.),lit);
    vec3 sun=normalize(vec3(.53,.64,-1.));
    float lambert=max(0.,dot(N,sun));
    vec3 v=normalize(eye-P);
    float rim=pow(max(0.,1.-abs(dot(v,N))),4.);
    vec3 coord=floor(local*12.);
    float grain=texture(fields,coord.xy*.031+coord.z*.043).g;
    float fire=exp(-abs(frame-49.)*.14)+exp(-abs(frame-537.)*.114);
    vec3 c=albedo*(.17+grain*.18+key*(1.9*lambert+fire*3.));
    c+=key*rim*(.12+.59*lambert+.29*fire);
    c+=key*.085*lambert*grain;
    if(albedo.r>1.)c+=albedo;
    if(P.y<.015){
        vec2 uv=P.xz;
        vec3 bed=texture(fields,uv*.074).rgb;
        float r=length(uv);
        float line=abs(r-.83-.45*sin(atan(uv.y,uv.x)*4.)+(bed.g-.5)*.36);
        float split=pow(max(0.,1.-abs(bed.r-.53)*24.),2.);
        float shade=smoothstep(.12,.78,r);
        c*=.27+shade*(bed.r+bed.g*.45);
        c+=key*(split*.48*bed.b+.024)*(fire+.36+lit*.87)*smoothstep(.41,1.17,r);
        c+=key*exp(-line*24.)*fire*.4;
    }
    if(albedo.b>.76&&albedo.r<1.){
        vec2 tile=floor(P.xz*20.)/20.;
        vec3 drift=texture(fields,tile*.25).rgb;
        float frost=texture(fields,tile*.98+.32*drift.rg).r;
        float radius=length(P.xz);
        float foot=length(vec2(abs(P.x)-.37,P.z));
        float shadow=1.-.64*exp(-foot*5.)-.32*exp(-radius*radius*1.3);
        vec3 snow=mix(vec3(.25,.43,.69),vec3(1.,.94,.88),.14+.7*lambert);
        c=snow*(.18+drift.r*.44+frost*.24)*shadow;
        c*=.42+.58*max(N.y,0.);
        c+=vec3(.56,.83,1.)*pow(frost,7.);
        c+=key*fire*.28;
        if(frame>=497.&&frame<539.)c*=.57;
        if(frame>=331.&&frame<385.)c*=1.18;
    }
    if(frame>=497.&&frame<539.&&P.y<.32&&P.z<-.78){
        float edge=smoothstep(.025,.21,P.y);
        c*=mix(vec3(.26,.24,.19),vec3(.86,.81,.74),edge);
    }
    // Fade into the cloud layer once the returning bands reach the ledge.
    color=vec4(c,1.-smoothstep(1264.,1302.,frame));
}
