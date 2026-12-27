#version 150
in vec2 uv;
out vec4 color;
uniform sampler2D hdr;
uniform float fade;
void main(){
    vec3 raw=max(vec3(0.),textureLod(hdr,uv,0.).rgb);
    vec3 glow=vec3(0.);
    for(int i=1;i<=6;i++){
        vec3 c=textureLod(hdr,uv,float(i)).rgb;
        glow+=max(vec3(0.),c-.91)*(.075+float(i)*.019);
    }
    // Preserve the sRGB scene outside the illuminated area and compress
    // only the highlights, keeping the bright core luminous in daylight.
    vec3 light=raw+vec3(.87,.99,1.22)*glow;
    vec3 rolled=vec3(.78)+.22*(1.-exp(-max(vec3(0.),light-.78)*3.1));
    light=mix(light,rolled,smoothstep(.78,1.17,light));
    color=vec4(pow(clamp(light,0.,1.),vec3(1./2.2)),fade);
}
