package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

import java.util.WeakHashMap;

/**
 * Adds smooth real-time ORBITING & BOBBING motion to both floating weapons:
 *   - While idle / casting skulls: staff & greatsword orbit around the boss 180° apart while bobbing gently up & down
 *   - During STAFF_LASER / SHIELD_CHANT: staff glides smoothly forward to the boss's casting hand position
 *   - During SWORD_CLEAVE / Melee Parry: greatsword glides smoothly forward to the boss's guarding/cleaving hand position
 */
public class NetherSovereignModel extends GeoModel<NetherSovereignEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/nether_sovereign.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/nether_sovereign.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/nether_sovereign.animation.json");

    // Rest pivots in geo space (pixels): staff=(-34,22,0), sword=(34,14,0)
    private static final WeakHashMap<NetherSovereignEntity, float[]> SMOOTH_BLEND = new WeakHashMap<>();

    @Override
    public ResourceLocation getModelResource(NetherSovereignEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(NetherSovereignEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NetherSovereignEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(NetherSovereignEntity entity, long instanceId, AnimationState<NetherSovereignEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);

        float[] blend = SMOOTH_BLEND.computeIfAbsent(entity, k -> new float[]{0.0F, 0.0F}); // [staffToHand, swordToHand]
        int atk = entity.getAttackState();
        float staffTarget = (atk == NetherSovereignEntity.STATE_STAFF_LASER || atk == NetherSovereignEntity.STATE_SHIELD_CHANT) ? 1.0F : 0.0F;
        float swordTarget = (atk == NetherSovereignEntity.STATE_SWORD_CLEAVE || entity.getParryFlashTicks() > 0) ? 1.0F : 0.0F;

        blend[0] = Mth.lerp(0.14F, blend[0], staffTarget);
        blend[1] = Mth.lerp(0.18F, blend[1], swordTarget);

        float t = entity.tickCount + state.getPartialTick();
        float orbitSpeed = entity.isPhaseTwo() ? 0.068F : 0.046F;
        float radius = 32.0F;
        float angleStaff = t * orbitSpeed;
        float angleSword = angleStaff + (float) Math.PI;

        CoreGeoBone staff = this.getAnimationProcessor().getBone("floating_staff");
        if (staff != null) {
            // Orbit around boss center (offset relative to v6 rest pivot x=-16, z=-4)
            float orbX = (float) Math.cos(angleStaff) * radius - (-16.0F);
            float orbY = (float) Math.sin(t * 0.11F) * 4.5F + 2.0F;
            float orbZ = (float) Math.sin(angleStaff) * radius - (-4.0F);

            // Blend smoothly toward casting-hand position when firing laser/chanting shield
            float w = blend[0];
            float handX = staff.getPosX() * 0.4F + 2.0F;
            float handY = staff.getPosY() * 0.4F + 6.0F;
            float handZ = staff.getPosZ() * 0.4F - 8.0F;

            staff.setPosX(Mth.lerp(w, orbX, handX));
            staff.setPosY(Mth.lerp(w, orbY, handY));
            staff.setPosZ(Mth.lerp(w, orbZ, handZ));

            if (atk == NetherSovereignEntity.STATE_STAFF_LASER) {
                staff.setRotX((float) Math.toRadians(90.0F + entity.getStaffPitch()));
                staff.setRotY(0.0F);
                staff.setRotZ(0.0F);
            } else if (w < 0.5F) {
                staff.setRotY(-angleStaff + (float) Math.PI * 0.5F);
                staff.setRotZ((float) Math.toRadians(Math.sin(t * 0.09F) * 8.0F));
            }
        }

        CoreGeoBone sword = this.getAnimationProcessor().getBone("floating_greatsword");
        if (sword != null) {
            // v6 rest pivot x=30, z=0
            float orbX = (float) Math.cos(angleSword) * radius - 30.0F;
            float orbY = (float) Math.sin(t * 0.11F + Math.PI) * 5.0F + 3.0F;
            float orbZ = (float) Math.sin(angleSword) * radius;

            float w = blend[1];
            float handX = -14.0F;
            float handY = 14.0F;
            float handZ = -12.0F;

            if (entity.getParryFlashTicks() > 0 && atk != NetherSovereignEntity.STATE_SWORD_CLEAVE) {
                handX = -26.0F;
                handY = 18.0F;
                handZ = -18.0F;
                sword.setRotX((float) Math.toRadians(12.0F));
                sword.setRotZ((float) Math.toRadians(58.0F));
                sword.setRotY(0.0F);
            } else if (atk == NetherSovereignEntity.STATE_SWORD_CLEAVE) {
                // Smooth forward overhead cleave driven by animation time
                float ct = (entity.tickCount % 27) / 27.0F;
                float swingX = ct < 0.44F ? Mth.lerp(ct / 0.44F, 0.0F, -32.0F) : Mth.lerp((ct - 0.44F) / 0.3F, -32.0F, 96.0F);
                sword.setRotX((float) Math.toRadians(Mth.clamp(swingX, -35.0F, 98.0F)));
                sword.setRotY(0.0F);
                sword.setRotZ(0.0F);
            } else if (w < 0.5F) {
                sword.setRotY(-angleSword + (float) Math.PI * 0.5F);
                sword.setRotZ((float) Math.toRadians(Math.cos(t * 0.09F) * 10.0F));
            }

            sword.setPosX(Mth.lerp(w, orbX, handX));
            sword.setPosY(Mth.lerp(w, orbY, handY));
            sword.setPosZ(Mth.lerp(w, orbZ, handZ));
        }
    }
}
