package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 幽冥骨皇 (Nether Sovereign) v0.3.0
 *
 * Upgrades in v0.3.0:
 *   1. Chanted Projectile Barrier: Boss chants an ancient incantation (1.4s), then raises a persistent
 *      3D glowing shield absorbing up to 1000 projectile damage. Breaks when EITHER >=1000 projectile
 *      damage is absorbed OR >=250 melee damage is dealt to the boss (staggers boss for 1.2s!).
 *      Respawn cooldown after breaking: 30s (22s in Phase 2).
 *   2. Melee Parry raised to 30% chance (only 0.5s internal anti-double-trigger ICD).
 *   3. Synced shield ratio & weapon modes so the client model smoothly ORBITS & BOBS both staff and
 *      greatsword around the boss, flying them into the boss's corresponding hands during attacks/parries!
 */
public class NetherSovereignEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_FIRE_SKULL = 1;
    public static final int STATE_WITHER_SKULL = 2;
    public static final int STATE_STAFF_LASER = 3;
    public static final int STATE_SHIELD_CHANT = 4;
    public static final int STATE_SWORD_CLEAVE = 5;
    public static final int STATE_SOUL_DASH = 6;
    public static final int STATE_DUAL_VOLLEY = 7;
    public static final int STATE_STAR_BARRAGE = 8;
    public static final int STATE_STAGGER = 9;
    public static final int STATE_ULTIMATE_SKULL = 10;
    public static final int STATE_SUMMON_WRAITHS = 11;

    public static final String TAG_NETHER_WRAITH = "twelvetrials_nether_wraith";
    public static final float SHIELD_MAX_PROJECTILE_HP = 1000.0F;
    public static final float SHIELD_MAX_MELEE_BREAK = 250.0F;

    private static final String[] SHIELD_CHANTS = {
            "万骸静默，星穹垂幕——凡尘飞矢，皆归虚无。",
            "以朽骨为铭，以死寂为壁——圣骸结界，启。"
    };
    private static final String[] WRAITH_CHANTS = {
            "随我赴死的旧部啊……再借汝等冥火一战。",
            "未竟的誓言仍在燃烧——冥火死灵，现身吧。"
    };

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.reincarnated_wither.idle");
    private static final RawAnimation ANIM_FIRE_SKULL = RawAnimation.begin().thenPlay("animation.reincarnated_wither.fire_skull_cast");
    private static final RawAnimation ANIM_WITHER_SKULL = RawAnimation.begin().thenPlay("animation.reincarnated_wither.wither_skull_cast");
    private static final RawAnimation ANIM_STAFF_LASER = RawAnimation.begin().thenPlay("animation.reincarnated_wither.staff_laser_chant");
    private static final RawAnimation ANIM_RANGED_SHIELD = RawAnimation.begin().thenPlay("animation.reincarnated_wither.ranged_shield");
    private static final RawAnimation ANIM_SWORD_CLEAVE = RawAnimation.begin().thenPlay("animation.reincarnated_wither.sword_cleave");

    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD_ACTIVE =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SHIELD_RATIO =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_PARRY_FLASH =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_STAFF_PITCH =
            SynchedEntityData.defineId(NetherSovereignEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    private int attackTimer = 0;
    private int actionCooldown = 24;
    private float shieldProjectileHp = 0.0F;
    private float shieldMeleeTaken = 0.0F;
    private int shieldCooldownTicks = 180;
    private int meleeParryIcd = 0;
    private int dashCooldown = 60;
    private int blinkCooldown = 140;
    private int barrageCooldown = 120;
    private int wraithCooldown = 120;
    private int staggerDuration = 24;
    private int lastPickedSkill = STATE_IDLE;
    private int kiteCounter = 0;
    private boolean actionFired = false;
    private boolean secondaryFired = false;
    private boolean ultimateUsed = false;
    private Vec3 ultimateTargetPos = Vec3.ZERO;
    private Vec3 lockedLaserDir = new Vec3(0, 0, -1);
    private Vec3 dashDir = new Vec3(0, 0, -1);

    public NetherSovereignEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.xpReward = 240;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FOLLOW_RANGE, 56.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.92D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ATTACK_STATE, STATE_IDLE);
        this.entityData.define(DATA_SHIELD_ACTIVE, false);
        this.entityData.define(DATA_SHIELD_RATIO, 1.0F);
        this.entityData.define(DATA_PARRY_FLASH, 0);
        this.entityData.define(DATA_PHASE_TWO, false);
        this.entityData.define(DATA_STAFF_PITCH, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 36.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getAttackState() {
        return this.entityData.get(DATA_ATTACK_STATE);
    }

    public boolean isShieldActive() {
        return this.entityData.get(DATA_SHIELD_ACTIVE);
    }

    public float getShieldRatio() {
        return this.entityData.get(DATA_SHIELD_RATIO);
    }

    public int getParryFlashTicks() {
        return this.entityData.get(DATA_PARRY_FLASH);
    }

    public boolean isPhaseTwo() {
        return this.entityData.get(DATA_PHASE_TWO);
    }

    public float getStaffPitch() {
        return this.entityData.get(DATA_STAFF_PITCH);
    }

    private void startAction(int state, String animName) {
        this.entityData.set(DATA_ATTACK_STATE, state);
        this.attackTimer = 0;
        this.actionFired = false;
        this.secondaryFired = false;
        if (animName != null) {
            this.triggerAnim("action_controller", animName);
        }
    }

    // Verified against live GeckoLib 180° model orientation
    private Vec3 getForwardVec() {
        float yawRad = this.yBodyRot * ((float) Math.PI / 180.0F);
        return new Vec3(-Mth.sin(yawRad), 0.0D, Mth.cos(yawRad)).normalize();
    }

    private Vec3 getRightVec() {
        Vec3 fwd = getForwardVec();
        return new Vec3(-fwd.z, 0.0D, fwd.x).normalize();
    }

    private Vec3 getFireSkullPos() {
        return this.position()
                .add(getRightVec().scale(1.55D))
                .add(getForwardVec().scale(0.25D))
                .add(0.0D, 3.85D, 0.0D);
    }

    private Vec3 getWitherSkullPos() {
        return this.position()
                .add(getRightVec().scale(-1.55D))
                .add(getForwardVec().scale(0.25D))
                .add(0.0D, 3.85D, 0.0D);
    }

    private Vec3 getStaffOrbPos() {
        return this.position()
                .add(getRightVec().scale(1.05D))
                .add(getForwardVec().scale(1.55D))
                .add(0.0D, 2.85D, 0.0D);
    }

    private void broadcastNearby(Component msg, boolean actionBar) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) <= 44.0D * 44.0D)) {
            sp.displayClientMessage(msg, actionBar);
        }
    }

    private void sendBossBubble(String text, int durationTicks) {
        int borderRgb = this.isPhaseTwo() ? 0xC44DFF : 0x55D6FF;
        ModNetwork.sendSpeechBubble(this, text, borderRgb, durationTicks);
    }

    private static boolean isSummonedWraith(LivingEntity entity) {
        return entity instanceof Vex vex && vex.getPersistentData().getBoolean(TAG_NETHER_WRAITH);
    }

    private int countActiveWraiths() {
        return this.level().getEntitiesOfClass(Vex.class, this.getBoundingBox().inflate(48.0D),
                v -> v.isAlive() && v.getPersistentData().getBoolean(TAG_NETHER_WRAITH)).size();
    }

    private boolean isPlayerBlockingFacingBoss(Player player) {
        if (!player.isBlocking()) return false;
        Vec3 toBoss = this.position().subtract(player.position());
        Vec3 flatToBoss = new Vec3(toBoss.x, 0.0D, toBoss.z);
        if (flatToBoss.lengthSqr() < 1.0E-4D) return true;
        Vec3 look = player.getLookAngle();
        Vec3 flatLook = new Vec3(look.x, 0.0D, look.z);
        if (flatLook.lengthSqr() < 1.0E-4D) return false;
        return flatLook.normalize().dot(flatToBoss.normalize()) >= 0.2D;
    }

    private void triggerShieldParryStagger(Player blocker, boolean fromDash) {
        blocker.getUseItem().hurtAndBreak(fromDash ? 6 : 8, blocker, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
        this.setDeltaMovement(Vec3.ZERO);
        this.staggerDuration = 36; // 1.8s counterplay vulnerability window

        this.playSound(SoundEvents.SHIELD_BLOCK, 1.8F, 0.85F);
        this.playSound(SoundEvents.ANVIL_LAND, 1.1F, 1.45F);
        this.playSound(SoundEvents.BELL_BLOCK, 1.6F, 0.72F);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 mid = this.position().add(blocker.position()).scale(0.5D).add(0.0D, 1.4D, 0.0D);
            sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 24, 0.6, 0.6, 0.6, 0.16);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mid.x, mid.y, mid.z, 28, 0.7, 0.6, 0.7, 0.22);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0D, this.getZ(), 20, 0.9, 0.8, 0.9, 0.12);
            spawnGroundRing(sl, this.position(), 3.4D, ParticleTypes.ELECTRIC_SPARK, 28);
        }
        broadcastNearby(Component.literal("✦ 盾反成功！幽冥骨皇陷入破防硬直（受击 +25%）！")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        sendBossBubble(fromDash ? "这面盾……竟挡住了昔日的剑锋……" : "沉稳的举盾……令我想起曾经的誓言……", 80);
        startAction(STATE_STAGGER, null);
    }

    private void updateShieldRatio() {
        float projLeft = Mth.clamp(this.shieldProjectileHp / SHIELD_MAX_PROJECTILE_HP, 0.0F, 1.0F);
        float meleeLeft = Mth.clamp(1.0F - this.shieldMeleeTaken / SHIELD_MAX_MELEE_BREAK, 0.0F, 1.0F);
        this.entityData.set(DATA_SHIELD_RATIO, Math.min(projLeft, meleeLeft));
    }

    private void shatterShield() {
        this.shieldProjectileHp = 0.0F;
        this.shieldMeleeTaken = 0.0F;
        this.entityData.set(DATA_SHIELD_ACTIVE, false);
        this.entityData.set(DATA_SHIELD_RATIO, 0.0F);
        this.shieldCooldownTicks = this.isPhaseTwo() ? 440 : 600; // 22s P2 / 30s P1

        this.playSound(SoundEvents.GLASS_BREAK, 1.8F, 0.75F);
        this.playSound(SoundEvents.BEACON_DEACTIVATE, 1.8F, 0.85F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.2D, this.getZ(), 48, 1.5, 1.2, 1.5, 0.22);
            sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.2D, this.getZ(), 32, 1.4, 1.2, 1.4, 0.18);
            spawnGroundRing(sl, this.position(), 4.2D, ParticleTypes.ELECTRIC_SPARK, 32);
        }
        broadcastNearby(Component.literal("✦ 幽冥骨皇的圣骸光盾已破碎！").withStyle(ChatFormatting.GOLD), true);
        sendBossBubble("圣骸光盾竟碎了……好凌厉的剑意……", 75);
        this.staggerDuration = 24;
        startAction(STATE_STAGGER, null);
    }

    // -----------------------------------------------------------------------
    // Main tick loop
    // -----------------------------------------------------------------------
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            spawnAmbientSkullParticles();
            return;
        }

        if (!this.isPhaseTwo() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            enterPhaseTwo();
        }

        // Trigger Super-Tier Ultimate Magic ONCE when HP <= 25%!
        LivingEntity curTarget = this.getTarget();
        if (!this.ultimateUsed && this.getHealth() <= this.getMaxHealth() * 0.25F
                && curTarget != null && curTarget.isAlive()
                && this.getAttackState() != STATE_ULTIMATE_SKULL) {
            this.ultimateUsed = true;
            this.ultimateTargetPos = new Vec3(curTarget.getX(), findGroundBelow(curTarget.blockPosition()), curTarget.getZ());
            startAction(STATE_ULTIMATE_SKULL, "ranged_shield");
        }

        if (!this.isShieldActive() && this.shieldCooldownTicks > 0) this.shieldCooldownTicks--;
        if (this.meleeParryIcd > 0) this.meleeParryIcd--;
        if (this.dashCooldown > 0) this.dashCooldown--;
        if (this.blinkCooldown > 0) this.blinkCooldown--;
        if (this.barrageCooldown > 0) this.barrageCooldown--;
        if (this.wraithCooldown > 0) this.wraithCooldown--;

        int parry = this.getParryFlashTicks();
        if (parry > 0) this.entityData.set(DATA_PARRY_FLASH, parry - 1);

        if (this.isShieldActive()) {
            spawnShieldRingParticles();
        }

        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && this.distanceTo(target) > 10.0D) {
            this.kiteCounter++;
        } else {
            this.kiteCounter = Math.max(0, this.kiteCounter - 2);
        }

        if (!(this.getAttackState() == STATE_SOUL_DASH && this.attackTimer >= 8 && this.attackTimer <= 17)) {
            updateFloatingMovement(target);
        }

        if (this.getAttackState() == STATE_IDLE) {
            if (this.actionCooldown > 0) {
                this.actionCooldown--;
            } else if (target != null && target.isAlive()) {
                pickNextAction(target);
            }
        } else {
            tickActiveAction(target);
        }
    }

    private void enterPhaseTwo() {
        this.entityData.set(DATA_PHASE_TWO, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        this.playSound(SoundEvents.WITHER_SPAWN, 2.0F, 0.85F);
        broadcastNearby(Component.literal("[幽冥骨皇] ").withStyle(ChatFormatting.DARK_PURPLE)
                .append(Component.literal("“冥火已燃——尔等再无退路！”").withStyle(ChatFormatting.LIGHT_PURPLE)), false);
        sendBossBubble("冥火已燃，昔日荣光化作焦土——再无退路！", 90);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0, this.getZ(), 60, 1.5, 1.5, 1.5, 0.25);
            sl.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 2.0, this.getZ(), 2, 0.0, 0.0, 0.0, 0.0);
            spawnGroundRing(sl, this.position(), 6.5D, ParticleTypes.SOUL_FIRE_FLAME, 40);
        }
        AABB box = this.getBoundingBox().inflate(7.0D, 3.0D, 7.0D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box,
                en -> en != this && en.isAlive() && !(en instanceof NetherSovereignEntity) && !isSummonedWraith(en))) {
            Vec3 away = e.position().subtract(this.position()).normalize();
            e.hurt(this.damageSources().indirectMagic(this, this), 10.0F);
            e.knockback(1.4D, -away.x, -away.z);
        }
        this.barrageCooldown = 20;
        this.actionCooldown = 12;
    }

    private void updateFloatingMovement(LivingEntity target) {
        double groundY = findGroundBelow(this.blockPosition());
        double desiredY = groundY + (this.getAttackState() == STATE_ULTIMATE_SKULL ? 5.2D : 1.85D)
                + Math.sin(this.tickCount * 0.08D) * 0.24D;
        double dy = Mth.clamp((desiredY - this.getY()) * 0.12D, -0.22D, 0.22D);

        Vec3 vel = this.getDeltaMovement();
        double vx = vel.x * 0.82D;
        double vz = vel.z * 0.82D;

        if (target != null && target.isAlive() && this.getAttackState() != STATE_STAGGER) {
            Vec3 toTarget = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
            double dist = toTarget.length();
            boolean lockFacing = (this.getAttackState() == STATE_STAFF_LASER && this.attackTimer >= 13)
                    || (this.getAttackState() == STATE_SWORD_CLEAVE && this.attackTimer >= 9)
                    || (this.getAttackState() == STATE_SOUL_DASH && this.attackTimer >= 7);
            if (!lockFacing && dist > 0.05D) {
                float targetYaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * (180.0F / Math.PI)) - 90.0F;
                this.setYRot(rotLerp(this.getYRot(), targetYaw, 12.0F));
                this.yBodyRot = this.getYRot();
                this.yHeadRot = this.getYRot();
            }

            if (this.getAttackState() == STATE_IDLE && dist > 0.1D) {
                Vec3 dir = toTarget.normalize();
                if (dist > 8.5D) {
                    vx += dir.x * 0.085D;
                    vz += dir.z * 0.085D;
                } else if (dist < 3.6D) {
                    vx -= dir.x * 0.045D;
                    vz -= dir.z * 0.045D;
                }
            }
        }
        this.setDeltaMovement(vx, dy, vz);
        this.fallDistance = 0.0F;
    }

    private double findGroundBelow(BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 0; i < 14; i++) {
            if (cursor.getY() <= this.level().getMinBuildHeight()) break;
            if (!this.level().getBlockState(cursor.below()).isAir()) {
                return cursor.getY();
            }
            cursor.move(0, -1, 0);
        }
        return this.getY() - 1.8D;
    }

    private static float rotLerp(float from, float to, float maxStep) {
        return from + Mth.clamp(Mth.wrapDegrees(to - from), -maxStep, maxStep);
    }

    private static void addWeighted(List<Integer> candidates, int state, int weight) {
        for (int i = 0; i < weight; i++) {
            candidates.add(state);
        }
    }

    private void pickNextAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        boolean p2 = this.isPhaseTwo();

        // 1. Critical defensive check: Chanted 1000-HP Projectile Barrier (reasonable rate without starving other skills)
        if (!this.isShieldActive() && this.shieldCooldownTicks <= 0
                && this.random.nextFloat() < (dist > 6.0D ? 0.38F : 0.22F)) {
            startAction(STATE_SHIELD_CHANT, "ranged_shield");
            return;
        }

        // 2. Anti-kite Blink Ambush when heavily kited
        if (this.blinkCooldown <= 0 && (dist > 16.0D || (this.kiteCounter >= 65 && dist > 10.0D))) {
            performBlinkAmbush(target);
            this.blinkCooldown = p2 ? 150 : 220;
            this.kiteCounter = 0;
            startAction(STATE_SWORD_CLEAVE, "sword_cleave");
            return;
        }

        // 3. Weighted candidate-pool selection for general combat skills (prevents rigid if-return starvation)
        List<Integer> candidates = new ArrayList<>();

        if (this.wraithCooldown <= 0 && countActiveWraiths() < 4) {
            addWeighted(candidates, STATE_SUMMON_WRAITHS, p2 ? 4 : 3);
        }
        if (p2 && this.barrageCooldown <= 0) {
            addWeighted(candidates, STATE_STAR_BARRAGE, 3);
        }
        if (this.dashCooldown <= 0 && dist >= 5.5D && dist <= 22.0D) {
            addWeighted(candidates, STATE_SOUL_DASH, p2 ? 4 : 3);
        }
        if (dist <= 5.8D) {
            addWeighted(candidates, STATE_SWORD_CLEAVE, 5);
        }
        addWeighted(candidates, STATE_DUAL_VOLLEY, dist > 4.5D ? (p2 ? 4 : 3) : 1);
        if (dist <= 20.0D) {
            addWeighted(candidates, STATE_STAFF_LASER, 3);
        }
        addWeighted(candidates, STATE_FIRE_SKULL, 2);
        addWeighted(candidates, STATE_WITHER_SKULL, 2);

        int chosen = candidates.get(this.random.nextInt(candidates.size()));
        if (chosen == this.lastPickedSkill && candidates.size() > 1) {
            chosen = candidates.get(this.random.nextInt(candidates.size()));
        }
        this.lastPickedSkill = chosen;

        switch (chosen) {
            case STATE_SUMMON_WRAITHS -> {
                this.wraithCooldown = p2 ? 240 : 320;
                startAction(STATE_SUMMON_WRAITHS, "ranged_shield");
            }
            case STATE_STAR_BARRAGE -> {
                this.barrageCooldown = 190;
                startAction(STATE_STAR_BARRAGE, "ranged_shield");
            }
            case STATE_SOUL_DASH -> {
                this.dashCooldown = p2 ? 110 : 160;
                Vec3 flat = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
                this.dashDir = flat.lengthSqr() > 0.01 ? flat.normalize() : getForwardVec();
                this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.7F);
                startAction(STATE_SOUL_DASH, null);
            }
            case STATE_SWORD_CLEAVE -> startAction(STATE_SWORD_CLEAVE, "sword_cleave");
            case STATE_DUAL_VOLLEY -> startAction(STATE_DUAL_VOLLEY, "fire_skull_cast");
            case STATE_STAFF_LASER -> startAction(STATE_STAFF_LASER, "staff_laser_chant");
            case STATE_FIRE_SKULL -> startAction(STATE_FIRE_SKULL, "fire_skull_cast");
            case STATE_WITHER_SKULL -> startAction(STATE_WITHER_SKULL, "wither_skull_cast");
            default -> startAction(STATE_FIRE_SKULL, "fire_skull_cast");
        }
    }

    private void tickActiveAction(LivingEntity target) {
        this.attackTimer++;
        int state = this.getAttackState();
        int cdScale = this.isPhaseTwo() ? 14 : 20;

        switch (state) {
            case STATE_STAGGER -> {
                if (this.level() instanceof ServerLevel sl && this.attackTimer % 4 == 0) {
                    sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.0, this.getZ(), 5, 0.5, 0.6, 0.5, 0.02);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.2, this.getZ(), 4, 0.6, 0.5, 0.6, 0.04);
                }
                if (this.attackTimer >= this.staggerDuration) finishAction(16);
            }
            case STATE_SUMMON_WRAITHS -> {
                if (this.attackTimer == 1) {
                    String line = WRAITH_CHANTS[this.random.nextInt(WRAITH_CHANTS.length)];
                    broadcastNearby(Component.literal("[幽冥骨皇] ")
                            .withStyle(this.isPhaseTwo() ? ChatFormatting.DARK_PURPLE : ChatFormatting.AQUA)
                            .append(Component.literal("“" + line + "”").withStyle(ChatFormatting.GRAY)), false);
                    sendBossBubble(line, 75);
                    this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.8F, 0.68F);
                }
                if (this.level() instanceof ServerLevel sl && this.attackTimer < 22 && this.attackTimer % 3 == 0) {
                    double r = 1.4D + (this.attackTimer / 22.0D) * 2.2D;
                    spawnGroundRing(sl, this.position(), r, ParticleTypes.SOUL_FIRE_FLAME, 18);
                    sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 2.0D, this.getZ(), 5, 0.8, 0.6, 0.8, 0.04);
                }
                if (this.attackTimer == 22 && !this.actionFired) {
                    this.actionFired = true;
                    summonSpectralWraiths(target);
                }
                if (this.attackTimer >= 34) finishAction(cdScale + 6);
            }
            case STATE_ULTIMATE_SKULL -> {
                // 3.0s INVINCIBLE chant (ticks 1..60) -> spawn colossal skull + 3-tier golden circles & sky beam!
                if (this.attackTimer == 1) {
                    broadcastNearby(Component.literal("[幽冥骨皇] ").withStyle(ChatFormatting.DARK_RED)
                            .append(Component.literal("“万灵缄默——「终焉骸颅·星穹陨落」！”")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), false);
                    broadcastNearby(Component.literal("⚠ 骸颅降临！5秒疾跑逃离半径 26 格法阵！")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), true);
                    sendBossBubble("万灵缄默——见识坠落星穹的终焉吧！", 90);
                    this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 2.5F, 0.6F);
                    this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.2F, 0.55F);
                }
                if (this.level() instanceof ServerLevel sl && this.attackTimer <= 110) {
                    // Persistent outer 26-block perimeter ring + shrinking countdown ring
                    if (this.attackTimer % 3 == 0) {
                        spawnGroundRing(sl, this.ultimateTargetPos, GiantDoomSkullEntity.BLAST_RADIUS,
                                ParticleTypes.FLAME, 64);
                    }
                    double shrinkT = Mth.clamp(this.attackTimer / 108.0D, 0.0D, 1.0D);
                    double innerR = Math.max(1.0D, GiantDoomSkullEntity.BLAST_RADIUS * (1.0D - shrinkT));
                    if (this.attackTimer % 3 == 0) {
                        spawnGroundRing(sl, this.ultimateTargetPos, innerR, ParticleTypes.SOUL_FIRE_FLAME, 36);
                    }
                    // Golden invincible aura & sky-link beam while Boss chants (0..3s)
                    if (this.attackTimer <= 60 && this.attackTimer % 2 == 0) {
                        sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.2, this.getZ(), 4, 1.2, 1.2, 1.2, 0.04);
                        spawnGroundRing(sl, this.ultimateTargetPos.add(0, 22.0, 0), 8.0D, ParticleTypes.END_ROD, 24);
                    }
                }
                // Spawn Giant Doom Skull right at tick 60 (end of 3s invincible chant!)
                if (this.attackTimer == 60 && !this.actionFired) {
                    this.actionFired = true;
                    GiantDoomSkullEntity skull = new GiantDoomSkullEntity(ModEntities.GIANT_DOOM_SKULL.get(), this.level());
                    skull.setPos(this.ultimateTargetPos.x, this.ultimateTargetPos.y + 22.0D, this.ultimateTargetPos.z);
                    skull.configure(this, this.ultimateTargetPos.y);
                    this.level().addFreshEntity(skull);
                    this.playSound(SoundEvents.WITHER_SPAWN, 2.8F, 0.65F);
                }
                if (this.attackTimer >= 135) {
                    finishAction(34);
                }
            }
            case STATE_SHIELD_CHANT -> {
                if (this.attackTimer == 1) {
                    String line = SHIELD_CHANTS[this.random.nextInt(SHIELD_CHANTS.length)];
                    broadcastNearby(Component.literal("[幽冥骨皇] ").withStyle(ChatFormatting.AQUA)
                            .append(Component.literal("“" + line + "”").withStyle(ChatFormatting.WHITE)), false);
                    sendBossBubble(line, 75);
                    this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.8F, 0.75F);
                }
                if (this.level() instanceof ServerLevel sl && this.attackTimer < 28) {
                    double r = 1.6D + (this.attackTimer / 28.0D) * 2.2D;
                    spawnGroundRing(sl, this.position(), r, ParticleTypes.END_ROD, 16);
                }
                if (this.attackTimer == 28 && !this.actionFired) {
                    this.actionFired = true;
                    this.shieldProjectileHp = SHIELD_MAX_PROJECTILE_HP;
                    this.shieldMeleeTaken = 0.0F;
                    this.entityData.set(DATA_SHIELD_ACTIVE, true);
                    this.entityData.set(DATA_SHIELD_RATIO, 1.0F);
                    this.playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.15F);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.2D, this.getZ(), 36, 1.6, 1.3, 1.6, 0.12);
                        spawnGroundRing(sl, this.position(), 3.6D, ParticleTypes.SOUL_FIRE_FLAME, 32);
                    }
                    broadcastNearby(Component.literal("✦ 圣骸光盾已展开（弹射物 1000 / 近战 250 可破）").withStyle(ChatFormatting.AQUA), true);
                }
                if (this.attackTimer >= 36) finishAction(18);
            }
            case STATE_FIRE_SKULL -> {
                if (this.attackTimer == 10 && !this.actionFired && target != null) {
                    fireFlameSkull(target);
                    this.actionFired = true;
                }
                if (this.attackTimer >= 22) finishAction(cdScale);
            }
            case STATE_WITHER_SKULL -> {
                if (this.attackTimer == 10 && !this.actionFired && target != null) {
                    fireWitherSkull(target);
                    this.actionFired = true;
                }
                if (this.attackTimer >= 22) finishAction(cdScale);
            }
            case STATE_DUAL_VOLLEY -> {
                if (this.attackTimer == 9 && !this.actionFired && target != null) {
                    fireFlameSkull(target);
                    this.actionFired = true;
                    this.triggerAnim("action_controller", "wither_skull_cast");
                }
                if (this.attackTimer == 18 && !this.secondaryFired && target != null) {
                    fireWitherSkull(target);
                    this.secondaryFired = true;
                }
                if (this.attackTimer >= 30) finishAction(cdScale + 4);
            }
            case STATE_STAFF_LASER -> {
                Vec3 orbPos = getStaffOrbPos();
                if (this.attackTimer < 14 && target != null) {
                    Vec3 dir = target.getEyePosition().subtract(orbPos).normalize();
                    this.lockedLaserDir = dir;
                    float pitch = (float) (-Mth.atan2(dir.y, Math.hypot(dir.x, dir.z)) * (180.0F / Math.PI));
                    this.entityData.set(DATA_STAFF_PITCH, Mth.clamp(pitch, -45.0F, 45.0F));
                    if (this.attackTimer == 1) {
                        this.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.72F);
                    }
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, orbPos.x, orbPos.y, orbPos.z, 5, 0.2, 0.2, 0.2, 0.03);
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, orbPos.x, orbPos.y, orbPos.z, 2, 0.15, 0.15, 0.15, 0.05);
                        for (double d = 1.0; d <= 16.0; d += 1.6) {
                            Vec3 tp = orbPos.add(dir.scale(d));
                            sl.sendParticles(ParticleTypes.END_ROD, tp.x, tp.y, tp.z, 1, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                } else if (this.attackTimer >= 15 && this.attackTimer <= 34) {
                    if (this.attackTimer == 15) {
                        this.playSound(SoundEvents.WITHER_SHOOT, 1.6F, 0.6F);
                    }
                    fireSoulLaserBeam(orbPos, this.lockedLaserDir, this.attackTimer % 4 == 0);
                }
                if (this.attackTimer >= 44) {
                    this.entityData.set(DATA_STAFF_PITCH, 0.0F);
                    finishAction(cdScale + 8);
                }
            }
            case STATE_SOUL_DASH -> {
                if (this.attackTimer <= 7) {
                    if (this.level() instanceof ServerLevel sl) {
                        spawnGroundRing(sl, this.position(), 2.2D, ParticleTypes.SOUL_FIRE_FLAME, 14);
                    }
                    if (target != null) {
                        Vec3 flat = new Vec3(target.getX() - this.getX(), 0.0D, target.getZ() - this.getZ());
                        if (flat.lengthSqr() > 0.01) this.dashDir = flat.normalize();
                    }
                } else if (this.attackTimer <= 17) {
                    if (this.attackTimer == 8) {
                        this.playSound(SoundEvents.TRIDENT_RIPTIDE_3, 1.6F, 0.75F);
                    }
                    this.setDeltaMovement(this.dashDir.x * 1.45D, 0.0D, this.dashDir.z * 1.45D);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1.8, this.getZ(), 8, 0.4, 0.9, 0.4, 0.04);
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.5, this.getZ(), 6, 0.35, 0.7, 0.35, 0.02);
                    }
                    AABB dashHitBox = this.getBoundingBox().inflate(1.35D, 0.6D, 1.35D);
                    for (Player p : this.level().getEntitiesOfClass(Player.class, dashHitBox,
                            pl -> pl.isAlive() && !pl.isSpectator())) {
                        if (isPlayerBlockingFacingBoss(p)) {
                            triggerShieldParryStagger(p, true);
                            return;
                        }
                    }
                    if (target != null && this.distanceTo(target) <= 4.4D) {
                        this.setDeltaMovement(Vec3.ZERO);
                        if (target instanceof Player p && isPlayerBlockingFacingBoss(p)) {
                            triggerShieldParryStagger(p, true);
                            return;
                        }
                        startAction(STATE_SWORD_CLEAVE, "sword_cleave");
                        return;
                    }
                } else {
                    this.setDeltaMovement(Vec3.ZERO);
                    startAction(STATE_SWORD_CLEAVE, "sword_cleave");
                }
            }
            case STATE_STAR_BARRAGE -> {
                if (this.attackTimer == 10 && this.level() instanceof ServerLevel sl) {
                    spawnGroundRing(sl, this.position(), 5.0D, ParticleTypes.SOUL_FIRE_FLAME, 32);
                    this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.6F, 0.85F);
                }
                if (this.attackTimer == 20 && !this.actionFired) {
                    fireStarBarrage();
                    this.actionFired = true;
                }
                if (this.attackTimer >= 38) finishAction(cdScale + 8);
            }
            case STATE_SWORD_CLEAVE -> {
                if (this.attackTimer == 3 && this.level() instanceof ServerLevel sl) {
                    spawnCleaveTelegraph(sl);
                }
                if (this.attackTimer == 12 && !this.actionFired) {
                    performSwordCleave();
                    this.actionFired = true;
                }
                if (this.attackTimer >= 27) finishAction(cdScale);
            }
            default -> finishAction(20);
        }
    }

    private void finishAction(int nextCooldown) {
        this.entityData.set(DATA_ATTACK_STATE, STATE_IDLE);
        this.attackTimer = 0;
        this.actionFired = false;
        this.secondaryFired = false;
        this.actionCooldown = nextCooldown;
    }

    private void summonSpectralWraiths(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        int existing = countActiveWraiths();
        int desired = this.isPhaseTwo() ? 3 : 2;
        int toSpawn = Math.min(desired, Math.max(0, 4 - existing));
        if (toSpawn <= 0) return;

        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.8F, 0.72F);
        this.playSound(SoundEvents.VEX_CHARGE, 1.8F, 0.85F);
        spawnGroundRing(sl, this.position(), 3.6D, ParticleTypes.SOUL_FIRE_FLAME, 32);

        for (int i = 0; i < toSpawn; i++) {
            Vex vex = EntityType.VEX.create(this.level());
            if (vex == null) continue;
            double angle = (Math.PI * 2.0D / toSpawn) * i + this.random.nextDouble() * 0.6D;
            double sx = this.getX() + Math.cos(angle) * 2.6D;
            double sy = this.getY() + 1.8D + this.random.nextDouble() * 0.6D;
            double sz = this.getZ() + Math.sin(angle) * 2.6D;

            vex.moveTo(sx, sy, sz, this.getYRot(), 0.0F);
            vex.setOwner(this);
            vex.setBoundOrigin(this.blockPosition());
            vex.setLimitedLife(20 * 28);
            vex.getPersistentData().putBoolean(TAG_NETHER_WRAITH, true);

            vex.setCustomName(Component.literal("冥火死灵")
                    .withStyle(this.isPhaseTwo() ? ChatFormatting.DARK_PURPLE : ChatFormatting.AQUA));
            vex.setCustomNameVisible(true);

            AttributeInstance maxHp = vex.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(14.0D);
            }
            vex.setHealth(14.0F);

            AttributeInstance atk = vex.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null) {
                atk.setBaseValue(5.0D);
            }

            vex.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            vex.setDropChance(EquipmentSlot.MAINHAND, 0.0F);

            if (target != null && target.isAlive()) {
                vex.setTarget(target);
            }

            this.level().addFreshEntity(vex);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sx, sy + 0.3D, sz, 22, 0.35, 0.35, 0.35, 0.08);
            sl.sendParticles(ParticleTypes.SOUL, sx, sy + 0.3D, sz, 10, 0.25, 0.25, 0.25, 0.04);
        }
        broadcastNearby(Component.literal("✦ 幽冥骨皇唤出了冥火死灵！")
                .withStyle(this.isPhaseTwo() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA), true);
    }

    private void clearSummonedWraiths() {
        if (this.level().isClientSide) return;
        ServerLevel sl = (this.level() instanceof ServerLevel s) ? s : null;
        for (Vex vex : this.level().getEntitiesOfClass(Vex.class, this.getBoundingBox().inflate(64.0D),
                v -> v.getPersistentData().getBoolean(TAG_NETHER_WRAITH))) {
            if (sl != null) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, vex.getX(), vex.getY() + 0.4D, vex.getZ(),
                        12, 0.25, 0.25, 0.25, 0.04);
                sl.sendParticles(ParticleTypes.SOUL, vex.getX(), vex.getY() + 0.4D, vex.getZ(),
                        6, 0.2, 0.2, 0.2, 0.03);
            }
            vex.discard();
        }
    }

    private void performBlinkAmbush(LivingEntity target) {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 2.0, this.getZ(), 28, 0.6, 1.2, 0.6, 0.08);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.8, this.getZ(), 14, 0.5, 1.0, 0.5, 0.03);
        }
        this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.8F, 0.7F);

        Vec3 look = target.getLookAngle();
        Vec3 behind = new Vec3(-look.x, 0.0D, -look.z).normalize();
        Vec3 dest = target.position().add(behind.scale(4.0D));
        double gy = findGroundBelow(BlockPos.containing(dest).above(3));
        this.teleportTo(dest.x, gy + 1.6D, dest.z);

        Vec3 face = target.position().subtract(this.position());
        float yaw = (float) (Mth.atan2(face.z, face.x) * (180.0F / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0, this.getZ(), 32, 0.7, 1.2, 0.7, 0.12);
            spawnGroundRing(sl, target.position(), 4.5D, ParticleTypes.FLAME, 28);
        }
    }

    private void fireFlameSkull(LivingEntity target) {
        Vec3 origin = getFireSkullPos();
        Vec3 dir = target.getEyePosition().subtract(origin).normalize();
        SmallFireball fb = new SmallFireball(this.level(), this, dir.x * 1.45, dir.y * 1.45, dir.z * 1.45);
        fb.setPos(origin.x, origin.y, origin.z);
        this.level().addFreshEntity(fb);
        this.playSound(SoundEvents.BLAZE_SHOOT, 1.5F, 0.85F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 22, 0.25, 0.25, 0.25, 0.08);
            sl.sendParticles(ParticleTypes.LAVA, origin.x, origin.y, origin.z, 5, 0.18, 0.18, 0.18, 0.03);
        }
    }

    private void fireWitherSkull(LivingEntity target) {
        Vec3 origin = getWitherSkullPos();
        Vec3 dir = target.getEyePosition().subtract(origin).normalize();
        WitherSkull skull = new WitherSkull(this.level(), this, dir.x, dir.y, dir.z);
        skull.setOwner(this);
        skull.setDangerous(this.isPhaseTwo() || this.random.nextFloat() < 0.45F);
        skull.setPos(origin.x, origin.y, origin.z);
        this.level().addFreshEntity(skull);
        this.playSound(SoundEvents.WITHER_SHOOT, 1.5F, 1.0F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, origin.x, origin.y, origin.z, 18, 0.25, 0.25, 0.25, 0.06);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z, 14, 0.22, 0.22, 0.22, 0.05);
        }
    }

    private void fireStarBarrage() {
        Vec3 center = this.position().add(0.0D, 2.2D, 0.0D);
        this.playSound(SoundEvents.WITHER_BREAK_BLOCK, 1.6F, 1.15F);
        int count = 10;
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 / count) * i + this.tickCount * 0.1;
            double dx = Math.cos(a);
            double dz = Math.sin(a);
            WitherSkull skull = new WitherSkull(this.level(), this, dx, -0.05D, dz);
            skull.setOwner(this);
            skull.setDangerous(false);
            skull.setPos(center.x + dx * 1.6, center.y, center.z + dz * 1.6);
            this.level().addFreshEntity(skull);
        }
        if (this.level() instanceof ServerLevel sl) {
            spawnGroundRing(sl, center, 3.0D, ParticleTypes.END_ROD, 36);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z, 40, 1.0, 0.4, 1.0, 0.22);
        }
    }

    private void fireSoulLaserBeam(Vec3 origin, Vec3 dir, boolean dealDamage) {
        double maxDist = 20.0D;
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 0.01) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        if (this.level() instanceof ServerLevel sl) {
            for (double d = 0.4D; d <= maxDist; d += 0.4D) {
                Vec3 p = origin.add(dir.scale(d));
                BlockPos bp = BlockPos.containing(p);
                if (!sl.getBlockState(bp).isAir() && sl.getBlockState(bp).isSolid()) {
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 8, 0.2, 0.2, 0.2, 0.06);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 5, 0.2, 0.2, 0.2, 0.12);
                    maxDist = d;
                    break;
                }
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                double ang = d * 1.6D + this.tickCount * 0.7D;
                Vec3 h = p.add(right.scale(Math.cos(ang) * 0.35)).add(up.scale(Math.sin(ang) * 0.35));
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, h.x, h.y, h.z, 1, 0.0, 0.0, 0.0, 0.0);
                if (((int) (d * 2)) % 3 == 0) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.12, 0.12, 0.12, 0.02);
                }
            }
        }
        if (!dealDamage) return;
        AABB search = new AABB(origin, origin.add(dir.scale(maxDist))).inflate(1.3D);
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, search,
                en -> en != this && en.isAlive() && !(en instanceof NetherSovereignEntity) && !isSummonedWraith(en))) {
            Vec3 toE = e.getBoundingBox().getCenter().subtract(origin);
            double proj = toE.dot(dir);
            if (proj < 0.0D || proj > maxDist) continue;
            if (toE.subtract(dir.scale(proj)).lengthSqr() <= 1.3D * 1.3D) {
                e.hurt(this.damageSources().indirectMagic(this, this), this.isPhaseTwo() ? 9.0F : 7.0F);
                if (this.random.nextBoolean()) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                } else {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            }
        }
    }

    private void spawnCleaveTelegraph(ServerLevel sl) {
        Vec3 fwd = getForwardVec();
        float baseYaw = (float) Math.atan2(fwd.z, fwd.x);
        for (int i = -6; i <= 6; i++) {
            double a = baseYaw + Math.toRadians(i * 9.0);
            sl.sendParticles(ParticleTypes.FLAME,
                    this.getX() + Math.cos(a) * 4.5D, this.getY() + 0.35, this.getZ() + Math.sin(a) * 4.5D,
                    1, 0.04, 0.05, 0.04, 0.0);
        }
    }

    private void performSwordCleave() {
        Vec3 forward = getForwardVec();
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.65F);
        this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.4F, 0.8F);

        if (this.level() instanceof ServerLevel sl) {
            float baseYaw = (float) Math.atan2(forward.z, forward.x);
            for (int i = -10; i <= 10; i++) {
                double a = baseYaw + Math.toRadians(i * 5.5);
                for (double r = 2.4D; r <= 4.8D; r += 1.2D) {
                    double px = this.getX() + Math.cos(a) * r;
                    double pz = this.getZ() + Math.sin(a) * r;
                    double py = this.getY() + 1.4D + Math.sin((i + 10) * 0.15) * 0.5D;
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.05, 0.05, 0.05, 0.02);
                    if (r >= 3.6D) {
                        sl.sendParticles(ParticleTypes.FLAME, px, py, pz, 1, 0.05, 0.05, 0.05, 0.03);
                    }
                }
            }
            Vec3 center = this.position().add(forward.scale(3.0D)).add(0.0D, 1.5D, 0.0D);
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 4, 1.2, 0.4, 1.2, 0.0);
        }

        AABB box = this.getBoundingBox().inflate(5.5D, 2.2D, 5.5D);
        double minCos = Math.cos(Math.toRadians(58.0D));
        List<LivingEntity> hitTargets = new ArrayList<>();
        for (LivingEntity e : this.level().getEntitiesOfClass(LivingEntity.class, box,
                en -> en != this && en.isAlive() && !(en instanceof NetherSovereignEntity) && !isSummonedWraith(en))) {
            Vec3 flat = new Vec3(e.getX() - this.getX(), 0.0D, e.getZ() - this.getZ());
            double d = flat.length();
            if (d > 5.6D) continue;
            if (d > 0.2D && flat.normalize().dot(forward) < minCos) continue;
            if (e instanceof Player player && isPlayerBlockingFacingBoss(player)) {
                triggerShieldParryStagger(player, false);
                return;
            }
            hitTargets.add(e);
        }
        for (LivingEntity e : hitTargets) {
            e.hurt(this.damageSources().mobAttack(this), this.isPhaseTwo() ? 19.0F : 16.0F);
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
            e.setSecondsOnFire(4);
            e.knockback(1.0D, -forward.x, -forward.z);
        }
    }

    // -----------------------------------------------------------------------
    // Defenses: 1000-HP Projectile Shield (250 Melee Break) + 30% Melee Parry
    // -----------------------------------------------------------------------
    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Invincible during the 3s (60-tick) ultimate chant!
        if (this.getAttackState() == STATE_ULTIMATE_SKULL && this.attackTimer <= 60) {
            if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.2F, 1.6F);
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.2D, this.getZ(), 8, 1.0, 1.0, 1.0, 0.12);
            }
            return false;
        }
        // Stagger vulnerability window (+25% damage taken)
        if (this.getAttackState() == STATE_STAGGER) {
            amount *= 1.25F;
        }
        boolean isProjectile = source.is(DamageTypeTags.IS_PROJECTILE);
        boolean isMelee = source.getDirectEntity() instanceof LivingEntity && !isProjectile;

        // 1. Persistent Chanted Projectile Barrier
        if (this.isShieldActive() && isProjectile) {
            this.shieldProjectileHp -= amount;
            if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
                if (this.shieldProjectileHp <= 0.0F) {
                    shatterShield();
                } else {
                    updateShieldRatio();
                    sl.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.5F, 1.3F);
                    sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.2D, this.getZ(), 14, 1.2, 1.0, 1.2, 0.12);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.2D, this.getZ(), 18, 1.2, 1.0, 1.2, 0.18);
                }
            }
            return false;
        }

        // 2. 30% Greatsword Melee Parry (blocked hits also reduce damage by 70% & flash gold-cyan shield!)
        if (isMelee && this.meleeParryIcd <= 0 && this.getAttackState() != STATE_STAGGER
                && this.getAttackState() != STATE_SHIELD_CHANT && this.random.nextFloat() < 0.30F) {
            this.meleeParryIcd = 10; // 0.5s anti-double-trigger ICD
            this.entityData.set(DATA_PARRY_FLASH, 14);
            amount *= 0.30F;
            if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 1.55F);
                sl.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.3F, 1.0F);
                Vec3 fwd = getForwardVec();
                Vec3 sp = this.position().add(fwd.scale(1.4D)).add(0.0D, 2.0D, 0.0D);
                sl.sendParticles(ParticleTypes.CRIT, sp.x, sp.y, sp.z, 22, 0.7, 0.7, 0.7, 0.35);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.x, sp.y, sp.z, 18, 0.8, 0.8, 0.8, 0.25);
            }
        }

        float prevHp = this.getHealth();
        boolean damaged = super.hurt(source, amount);
        // Track actual melee damage dealt while barrier is up (250 breaks the barrier!)
        if (damaged && isMelee && this.isShieldActive() && !this.level().isClientSide) {
            float actualDealt = Math.max(0.0F, prevHp - this.getHealth());
            this.shieldMeleeTaken += actualDealt;
            if (this.shieldMeleeTaken >= SHIELD_MAX_MELEE_BREAK) {
                shatterShield();
            } else {
                updateShieldRatio();
            }
        }
        return damaged;
    }

    private void spawnAmbientSkullParticles() {
        if (this.tickCount % 3 == 0) {
            Vec3 fire = getFireSkullPos();
            Vec3 wither = getWitherSkullPos();
            this.level().addParticle(ParticleTypes.FLAME,
                    fire.x + (this.random.nextDouble() - 0.5) * 0.45,
                    fire.y + 0.15,
                    fire.z + (this.random.nextDouble() - 0.5) * 0.45,
                    0.0, 0.03, 0.0);
            this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    wither.x + (this.random.nextDouble() - 0.5) * 0.45,
                    wither.y + 0.15,
                    wither.z + (this.random.nextDouble() - 0.5) * 0.45,
                    0.0, 0.03, 0.0);
        }
        if (this.isPhaseTwo() && this.tickCount % 2 == 0) {
            this.level().addParticle(ParticleTypes.SOUL,
                    this.getX() + (this.random.nextDouble() - 0.5) * 1.6,
                    this.getY() + 0.4 + this.random.nextDouble() * 3.0,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 1.6,
                    0.0, 0.05, 0.0);
        }
    }

    private void spawnShieldRingParticles() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        double base = this.tickCount * 0.25D;
        for (int i = 0; i < 6; i++) {
            double a = base + i * (Math.PI * 2.0 / 6.0);
            double px = this.getX() + Math.cos(a) * 2.2D;
            double pz = this.getZ() + Math.sin(a) * 2.2D;
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, this.getY() + 2.0D, pz, 1, 0.04, 0.45, 0.04, 0.0);
        }
    }

    private static void spawnGroundRing(ServerLevel sl, Vec3 center, double radius,
                                        net.minecraft.core.particles.ParticleOptions particle, int points) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2.0 / points) * i;
            sl.sendParticles(particle, center.x + Math.cos(a) * radius, center.y + 0.25, center.z + Math.sin(a) * radius,
                    1, 0.0, 0.02, 0.0, 0.0);
        }
    }

    @Override
    public void die(DamageSource source) {
        clearSummonedWraiths();
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(ModItems.NETHER_STAR_REMNANT.get());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle_controller", 6, state -> state.setAndContinue(ANIM_IDLE)));
        controllers.add(new AnimationController<>(this, "action_controller", 2, state -> PlayState.STOP)
                .triggerableAnim("fire_skull_cast", ANIM_FIRE_SKULL)
                .triggerableAnim("wither_skull_cast", ANIM_WITHER_SKULL)
                .triggerableAnim("staff_laser_chant", ANIM_STAFF_LASER)
                .triggerableAnim("ranged_shield", ANIM_RANGED_SHIELD)
                .triggerableAnim("sword_cleave", ANIM_SWORD_CLEAVE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
