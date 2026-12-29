package ru.sandevistan;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MaxTacEntity extends HostileEntity {
    private final Set<UUID> neutralizedTargets = new HashSet<>();
    private int shootCooldown = 0;
    private int burstRemaining = 0;
    private int patrolTicksWithoutTarget = 0;

    public MaxTacEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 25;
    }

    public static DefaultAttributeContainer.Builder createMaxTacAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 45.0)
            .add(EntityAttributes.GENERIC_ARMOR, 10.0)
            .add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 4.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 42.0);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.isOf(DamageTypes.FALL) || source.isOf(DamageTypes.CAMPFIRE)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SandevistanMod.SCAVENGER_DEATH;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 24.0f));
        this.goalSelector.add(5, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this).setGroupRevenge());
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
            entity -> !this.neutralizedTargets.contains(entity.getUuid())));
    }
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() != null) {
            this.neutralizedTargets.remove(source.getAttacker().getUuid());
        }
        return super.damage(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient || !this.isAlive()) return;

        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) {
            this.neutralizedTargets.add(target.getUuid());
            this.setTarget(null);
            target = null;
        }

        if (target == null) {
            patrolTicksWithoutTarget++;
            if (patrolTicksWithoutTarget >= 500) {
                if (this.getWorld() instanceof ServerWorld sw) {
                    sw.playSound(null, this.getBlockPos(), SandevistanMod.MAXTAC_LAND, SoundCategory.HOSTILE, 0.9f, 1.35f);
                    sw.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.0, this.getZ(), 16, 0.5, 0.6, 0.5, 0.08);
                    sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.5, 0.6, 0.5, 0.12);
                }
                this.discard();
            }
            return;
        }

        patrolTicksWithoutTarget = 0;
        double distSq = this.squaredDistanceTo(target);
        this.getLookControl().lookAt(target, 35.0f, 35.0f);

        if (distSq > 256.0 || !this.canSee(target)) {
            this.getNavigation().startMovingTo(target, 1.15);
        } else if (distSq < 49.0) {
            Vec3d away = this.getPos().subtract(target.getPos()).normalize().multiply(5.0);
            this.getNavigation().startMovingTo(this.getX() + away.x, this.getY(), this.getZ() + away.z, 1.05);
        } else {
            this.getNavigation().stop();
        }

        if (shootCooldown > 0) {
            shootCooldown--;
            return;
        }

        if (distSq <= 1156.0 && this.canSee(target)) {
            if (burstRemaining <= 0) {
                burstRemaining = 4;
            }
            fireAtTarget(target);
            burstRemaining--;
            shootCooldown = burstRemaining > 0 ? 4 : 22;
        }
    }

    private void fireAtTarget(LivingEntity target) {
        if (!(this.getWorld() instanceof ServerWorld sw)) return;
        sw.playSound(null, this.getBlockPos(), SandevistanMod.SARATOGA_SHOT, SoundCategory.HOSTILE, 1.0f, 0.85f + sw.random.nextFloat() * 0.1f);

        Vec3d eyePos = this.getEyePos();
        Vec3d targetCenter = target.getBoundingBox().getCenter();
        Vec3d baseDir = targetCenter.subtract(eyePos).normalize();
        Vec3d dir = baseDir.add(
            (sw.random.nextDouble() - 0.5) * 0.08,
            (sw.random.nextDouble() - 0.5) * 0.07,
            (sw.random.nextDouble() - 0.5) * 0.08
        ).normalize();

        double range = 34.0;
        Vec3d endPos = eyePos.add(dir.multiply(range));
        BlockHitResult blockHit = sw.raycast(new RaycastContext(eyePos, endPos, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        double hitDist = blockHit.getType() != HitResult.Type.MISS ? blockHit.getPos().distanceTo(eyePos) : range;
        Vec3d actualEnd = eyePos.add(dir.multiply(hitDist));

        Box box = this.getBoundingBox().stretch(dir.multiply(hitDist)).expand(0.8);
        EntityHitResult entityHit = ProjectileUtil.raycast(this, eyePos, actualEnd, box, e -> e == target && e.canHit(), hitDist * hitDist);
        if (entityHit != null) {
            actualEnd = entityHit.getPos();
            target.damage(this.getDamageSources().mobAttack(this), 3.5f);
        }

        Vec3d muzzle = eyePos.add(dir.multiply(0.6)).add(0, -0.15, 0);
        Vec3d traceVec = actualEnd.subtract(muzzle);
        double len = traceVec.length();
        if (len > 0.2) {
            Vec3d step = traceVec.normalize();
            DustParticleEffect tracer = new DustParticleEffect(new Vector3f(0.0f, 0.85f, 1.0f), 0.8f);
            for (double d = 0.0; d < len; d += 1.5) {
                Vec3d pt = muzzle.add(step.multiply(d));
                sw.spawnParticles(tracer, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
        }
    }

    @Override
    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        super.dropEquipment(world, source, causedByPlayer);
        if (world.random.nextFloat() <= 0.65f) {
            this.dropStack(new ItemStack(SandevistanMod.SMG_AMMO, 8 + world.random.nextInt(16)));
        }
        if (world.random.nextFloat() <= 0.12f) {
            this.dropStack(new ItemStack(SandevistanMod.SARATOGA_M221));
        }
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient && damageSource.getAttacker() instanceof ServerPlayerEntity sp && sp.getServer() != null) {
            CyberwareStorage.get(sp.getServer()).addEddies(sp.getUuid(), 120L, "MAXTAC");
            FixerContractManager.syncPlayer(sp);
            CyberCraftManager.grantXp(sp, 15);
        }
    }

    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(SandevistanMod.SARATOGA_M221));
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
        return data;
    }

    @Override
    protected Text getDefaultName() {
        return Text.translatable("entity.sandevistan.maxtac");
    }
}
