#version 150
in vec3 pos,n;
in vec2 skinUV;
uniform sampler2D skinMap;
uniform vec3 eye,leftFire,rightFire;
uniform float frame;
out vec4 color;
vec3 bounce(vec3 source,vec3 hue,vec3 albedo){
    vec3 d=source-pos;
    float cosI=max(.0,dot(n,normalize(d+vec3(.0001))));
    float power=(.19+cosI)/(.073+dot(d,d));
    return hue*power*(albedo*.46+.084);
}
void main(){
    vec4 raw=textureLod(skinMap,skinUV,0.);
    if(raw.a<.24)discard;
    vec3 base=pow(raw.rgb,vec3(2.15));
    float cold=smoothstep(245.,516.,frame);
    vec3 key=mix(vec3(1.,.46,.18),vec3(.21,.56,1.),cold);
    vec3 light=normalize(vec3(.57,.69,-.91));
    float lambert=max(0.,dot(n,light));
    float rim=pow(clamp(1.-abs(dot(n,normalize(eye-pos))),0.,1.),3.);
    float kick=1.74*exp(-abs(frame-1276.)*.129)+exp(-abs(frame-48.)*.123)+exp(-abs(frame-537.)*.096);
    if(frame>1248.&&frame<1279.){
        float hit=clamp(round((frame-1251.)/5.),0.,4.);
        kick+=1.81*exp(-abs(frame-1251.-hit*5.)*.82);
    }
    vec3 fill=mix(vec3(.42,.36,.41),vec3(.38,.44,.53),cold);
    vec3 c=base*(fill+key*(lambert*1.76+kick*1.33)+.15*max(n.y,0.));
    c+=rim*key*(.14+.51*lambert+.29*kick);
    float silhouette=smoothstep(179.,216.,frame)*(1.-smoothstep(317.,338.,frame));
    c*=1.-silhouette*.69-.68*(1.-smoothstep(46.,57.,frame))-.52*(smoothstep(474.,497.,frame)-smoothstep(539.,555.,frame));
    c+=silhouette*vec3(1.,.32,.071)*(.29*rim+.59*lambert*lambert)*(.11+base);
    float mixJade=.21+.49*pow(.5+.5*sin(.123*frame),2.);
    vec3 amber=vec3(1.,.235,.028);
    vec3 azure=mix(vec3(.049,.31,1.),vec3(.01,1.,.64),mixJade);
    vec3 blue=mix(amber,azure,smoothstep(48.,152.,frame));
    c+=(bounce(leftFire,amber,base)+bounce(rightFire,blue,base))*(.118+.18*kick+.09*smoothstep(980.,1042.,frame));
    if(frame>=497.&&frame<539.){
        float edge=pow(1.-abs(dot(n,normalize(eye-pos))),2.);
        c+=edge*mix(azure,vec3(.006,1.,.68),.36)*(.22+.44*lambert);
        c+=vec3(.025,.43,1.)*.23*max(0.,dot(n,normalize(vec3(-.5,.71,1.))));
    }
    // Fade into the cloud layer once the returning bands reach the ledge.
    color=vec4(c,1.-smoothstep(1264.,1302.,frame));
}
