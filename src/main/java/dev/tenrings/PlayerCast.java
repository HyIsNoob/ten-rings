package dev.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Render the real PlayerRenderer parts without writing to the shared player model. */
final class PlayerCast implements VertexConsumer {
    private float[] data;
    private int vertices;
    private PoseStack stack;
    private VertexConsumer consumer;
    private int light;
    private float red=1,green=1,blue=1;
    private HumanoidArmorModel<AbstractClientPlayer> inner,outer;

    private void limb(ModelPart part,Matrix4f joint){
        stack.pushPose();
        Matrix4f transform=new Matrix4f(joint).scale(-1,-1,1);
        stack.last().pose().mul(transform);
        stack.last().normal().mul(new Matrix3f(transform));
        // Cube vertices are relative to the pivot. Ignore the renderer's previous pose.
        part.visit(new PoseStack(),(pose,path,index,cube)->{
            if(path.isEmpty())cube.compile(stack.last(),consumer,light,OverlayTexture.NO_OVERLAY,red,green,blue,1);
        });
        stack.popPose();
    }
    // Split side faces at the joint in bind space. Both halves share the same
    // seam and skin coordinates, including the second layer of a slim skin.
    private final float[][] face=new float[4][8];
    private final org.joml.Vector3f point=new org.joml.Vector3f(),norm=new org.joml.Vector3f();
    private Matrix4f top,bottom;
    private Matrix3f topN,bottomN;
    private int index;
    private float pivot;
    private boolean capture;
    private void bend(ModelPart part,Matrix4f upper,Matrix4f lower,float y){
        top=new Matrix4f(stack.last().pose()).mul(upper).scale(-1,-1,1);
        bottom=new Matrix4f(stack.last().pose()).mul(lower).scale(-1,-1,1);
        topN=new Matrix3f(stack.last().normal()).mul(new Matrix3f(upper)).scale(-1,-1,1);
        bottomN=new Matrix3f(stack.last().normal()).mul(new Matrix3f(lower)).scale(-1,-1,1);
        pivot=y;index=0;capture=true;
        PoseStack neutral=new PoseStack();
        part.visit(new PoseStack(),(pose,path,i,cube)->{
            if(path.isEmpty())cube.compile(neutral.last(),this,light,OverlayTexture.NO_OVERLAY,1,1,1,1);
        });
        capture=false;
    }
    private void splitFace(){
        capture=false;
        boolean hi=false,lo=false;
        for(float[] a:face){hi|=a[1]<pivot;lo|=a[1]>pivot;}
        for(int half=0;half<2;half++){
            boolean upper=half==0;
            if(upper?!hi:!lo)continue;
            for(int i=0;i<4;i++){
                float[] a=face[i],b=face[(i+1)%4];
                if(b[1]==a[1])b=face[(i+3)%4];
                boolean cut=(a[1]<pivot)!=upper;
                float t=cut?(pivot-a[1])/(b[1]-a[1]):0;
                // Bury the upper edge of each thigh inside the turning waist.
                float y=cut?pivot:a[1];
                if(pivot>.36f&&y<.001f)y-=.133f;
                point.set(a[0],y,a[2]);
                (upper||cut?top:bottom).transformPosition(point);
                if(cut){
                    bottom.transformPosition(norm.set(a[0],pivot,a[2]));
                    point.lerp(norm,.5f);
                }
                (upper?topN:bottomN).transform(norm.set(a[3],a[4],a[5])).normalize();
                consumer.vertex(point.x,point.y,point.z,red,green,blue,1,Orbit.mix(a[6],b[6],t),Orbit.mix(a[7],b[7],t),
                        OverlayTexture.NO_OVERLAY,light,norm.x,norm.y,norm.z);
            }
        }
        capture=true;
    }
    private void pose(AbstractClientPlayer player,PlayerModel<?> m,Form form){
        limb(m.body,form.torso);limb(m.head,form.head);
        bend(m.rightArm,form.leftArm,form.foreL,.26f);bend(m.leftArm,form.rightArm,form.foreR,.26f);
        if(player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE))bend(m.rightSleeve,form.leftArm,form.foreL,.26f);
        if(player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE))bend(m.leftSleeve,form.rightArm,form.foreR,.26f);
        bend(m.rightLeg,form.leftLeg,form.shinL,.375f);bend(m.leftLeg,form.rightLeg,form.shinR,.375f);
        if(player.isModelPartShown(PlayerModelPart.HAT))limb(m.hat,form.head);
        if(player.isModelPartShown(PlayerModelPart.JACKET))limb(m.jacket,form.torso);
        if(player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG))bend(m.rightPants,form.leftLeg,form.shinL,.375f);
        if(player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG))bend(m.leftPants,form.rightLeg,form.shinR,.375f);
    }
    /** The same form, performed in the level for everyone watching. Returns false to keep the vanilla pose. */
    boolean world(AbstractClientPlayer player,PlayerRenderer renderer,TenRings.Cast cast,float f,PoseStack pose,MultiBufferSource buffers,int packed,float part){
        if(player.isSpectator()||player.isPassenger()||player.isInvisible()||player.isSleeping()||player.isFallFlying()||player.isVisuallySwimming()||player.isDeadOrDying())return false;
        float walk=Orbit.s(.12f,.55f,player.walkAnimation.speed(part));
        float yaw=cast.yaw()+walk*Mth.wrapDegrees(Mth.rotLerp(part,player.yBodyRotO,player.yBodyRot)-cast.yaw());
        Form form=new Form(f,player.walkAnimation.position(part)*.6662f,walk);
        stack=pose;light=packed;
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotation(Orbit.PI-yaw*Orbit.PI/180));
        pose.scale(.9375f,.9375f,.9375f);
        consumer=buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        pose(player,renderer.getModel(),form);
        if(outer==null){
            var models=Minecraft.getInstance().getEntityModels();
            inner=new HumanoidArmorModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
            outer=new HumanoidArmorModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        }
        for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.CHEST,EquipmentSlot.HEAD})armor(player,slot,form,buffers);
        pose.popPose();
        light=0;
        return true;
    }
    private void armor(AbstractClientPlayer player,EquipmentSlot slot,Form form,MultiBufferSource buffers){
        ItemStack item=player.getItemBySlot(slot);
        if(!(item.getItem() instanceof ArmorItem armor)||armor.getEquipmentSlot()!=slot)return;
        var m=slot==EquipmentSlot.LEGS?inner:outer;
        boolean dyed=armor instanceof DyeableLeatherItem;
        for(int layer=0;layer<(dyed?2:1);layer++){
            ResourceLocation name=new ResourceLocation(armor.getMaterial().getName());
            String type=layer==1?"overlay":null;
            String path=name.getNamespace()+":textures/models/armor/"+name.getPath()+"_layer_"+(m==inner?2:1)+(type==null?"":"_"+type)+".png";
            int tint=dyed&&layer==0?((DyeableLeatherItem)armor).getColor(item):0xffffff;
            red=(tint>>16&255)/255f;green=(tint>>8&255)/255f;blue=(tint&255)/255f;
            consumer=ItemRenderer.getArmorFoilBuffer(buffers,RenderType.armorCutoutNoCull(new ResourceLocation(RingsClient.armor(player,item,path,slot,type))),false,item.hasFoil());
            if(slot==EquipmentSlot.HEAD){limb(m.head,form.head);limb(m.hat,form.head);}
            if(slot==EquipmentSlot.CHEST||slot==EquipmentSlot.LEGS)limb(m.body,form.torso);
            if(slot==EquipmentSlot.CHEST){bend(m.rightArm,form.leftArm,form.foreL,.26f);bend(m.leftArm,form.rightArm,form.foreR,.26f);}
            if(slot==EquipmentSlot.LEGS||slot==EquipmentSlot.FEET){bend(m.rightLeg,form.leftLeg,form.shinL,.375f);bend(m.leftLeg,form.rightLeg,form.shinR,.375f);}
        }
        red=green=blue=1;
    }
    void cinema(Stage stage,float f){
        Minecraft mc=Minecraft.getInstance();
        AbstractClientPlayer player=mc.player;
        if(player==null||!Orbit.actorShot(f))return;
        if(!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer))return;
        if(data==null)data=new float[8*6*128];
        vertices=corner=0;stack=new PoseStack();consumer=this;
        pose(player,renderer.getModel(),new Form(f));
        stage.actor(mc.getTextureManager().getTexture(player.getSkinTextureLocation()).getId(),data,vertices);
    }
    // ModelPart.Cube emits four vertices per face. Expand the two triangles into the HDR mesh.
    private int corner;
    @Override public VertexConsumer vertex(double x,double y,double z){
        if(capture){float[] a=face[index];a[0]=(float)x;a[1]=(float)y;a[2]=(float)z;return this;}
        int i=vertices*8;
        data[i]=(float)x;data[i+1]=(float)y;data[i+2]=(float)z;return this;
    }
    @Override public VertexConsumer normal(float x,float y,float z){
        if(capture){float[] a=face[index];a[3]=x;a[4]=y;a[5]=z;return this;}
        int i=vertices*8+3;
        data[i]=x;data[i+1]=y;data[i+2]=z;return this;
    }
    @Override public VertexConsumer uv(float x,float y){if(capture){face[index][6]=x;face[index][7]=y;return this;}data[vertices*8+6]=x;data[vertices*8+7]=y;return this;}
    @Override public void endVertex(){
        if(capture){if(++index==4){index=0;splitFace();}return;}
        vertices++;
        if(++corner==4){
            int base=(vertices-4)*8;
            System.arraycopy(data,base+24,data,base+40,8);
            System.arraycopy(data,base,data,base+24,8);
            System.arraycopy(data,base+16,data,base+32,8);
            vertices+=2;corner=0;
        }
    }
    @Override public VertexConsumer color(int r,int g,int b,int a){return this;}
    @Override public VertexConsumer overlayCoords(int u,int v){return this;}
    @Override public VertexConsumer uv2(int u,int v){return this;}
    @Override public void defaultColor(int r,int g,int b,int a){}
    @Override public void unsetDefaultColor(){}
}
