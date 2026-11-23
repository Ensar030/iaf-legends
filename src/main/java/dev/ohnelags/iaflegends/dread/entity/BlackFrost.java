package dev.ohnelags.iaflegends.dread.entity;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.util.IDreadMob;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Black Frost: the undead ice dragon of the Dread Queen.
 * <p>
 * Reuses the complete Ice and Fire ice dragon (AI, flight, ice breath, Tabula model) and only changes what makes her
 * Black Frost: always fully grown, her own health, never tameable, allied to the Dread mobs and bound to her queen.
 */
public class BlackFrost extends IceDragonEntity implements IDreadMob {
    /** Black Frost is always a fully grown stage 5 dragon. */
    public static final int AGE_IN_DAYS = 125;
    public static final ResourceLocation CORPSE_LOOT = IafLegends.id("entities/black_frost");

    /**
     * Full-grown render size per stage. Stages 1-5 follow Ice and Fire (stage 5 ends at 30); 6 and 7 continue its
     * growth curve (steps 2, 4, 5.5, 7.5, 10, then 12.5 and 15).
     */
    public static final float[] STAGE_SIZE = {3.0F, 7.0F, 12.5F, 20.0F, 30.0F, 42.5F, 57.5F};
    private static final EntityDataAccessor<Integer> SIZE_STAGE = SynchedEntityData.defineId(BlackFrost.class, EntityDataSerializers.INT);

    @Nullable
    private UUID queenId;

    public BlackFrost(EntityType<? extends IceDragonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public @NotNull SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                 @NotNull MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        this.setSizeStage(LegendsConfig.BLACK_FROST_STAGE.get());
        this.setGender(false);
        this.setAgeInDays(AGE_IN_DAYS);
        this.refreshDirtyAttributes();
        this.setHealth(this.getMaxHealth());
        return result;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE_STAGE, 5);
    }

    /** The size Black Frost is drawn at (5 = a full-grown Ice and Fire dragon). Her game logic stays that of stage 5. */
    public int getSizeStage() {
        return this.entityData.get(SIZE_STAGE);
    }

    public void setSizeStage(int stage) {
        this.entityData.set(SIZE_STAGE, Math.max(5, Math.min(7, stage)));
    }

    @Override
    public float getRenderSize() {
        int stage = this.getSizeStage();
        return stage <= 5 ? super.getRenderSize() : STAGE_SIZE[stage - 1];
    }

    @Override
    public void refreshDirtyAttributes() {
        super.refreshDirtyAttributes();
        // Ice and Fire scales health with the dragon age; Black Frost has a fixed, configurable health instead.
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.BLACK_FROST_HEALTH));
        if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        // Her corpse can still be harvested like every Ice and Fire dragon; while alive she does not let anyone near.
        return this.isModelDead() ? super.mobInteract(player, hand) : InteractionResult.PASS;
    }

    @Override
    public boolean isTame() {
        return false;
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        return !(entity instanceof IDreadMob) && super.shouldTarget(entity)
                || entity instanceof DragonBaseEntity dragon && !(dragon instanceof BlackFrost) && !dragon.isMobDead();
    }

    @Override
    public boolean isAlliedTo(@NotNull Entity other) {
        return other instanceof IDreadMob || super.isAlliedTo(other);
    }

    @Override
    public ResourceLocation getDeadLootTable() {
        return CORPSE_LOOT;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    // --- the queen rides on her back ---

    @Override
    public void positionRider(@NotNull Entity passenger, @NotNull MoveFunction callback) {
        if (passenger instanceof DreadQueen && this.hasPassenger(passenger)) {
            // Ice and Fire treats non-owner passengers as prey in the mouth; the queen sits on the back instead
            if (this.isModelDead()) {
                passenger.stopRiding();
                return;
            }
            net.minecraft.world.phys.Vec3 seat = this.getRiderPosition();
            callback.accept(passenger, seat.x, seat.y + passenger.getBbHeight() * 0.25, seat.z);
            return;
        }
        super.positionRider(passenger, callback);
    }

    // --- binding to the Dread Queen ---

    public void bindToQueen(DreadQueen queen) {
        this.queenId = queen.getUUID();
    }

    @Nullable
    public UUID getQueenId() {
        return this.queenId;
    }

    @Override
    @Nullable
    public Entity getCommander() {
        return this.queenId != null && this.level() instanceof ServerLevel server ? server.getEntity(this.queenId) : null;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SizeStage", this.getSizeStage());
        if (this.queenId != null) {
            tag.putUUID("QueenUUID", this.queenId);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SizeStage")) {
            this.setSizeStage(tag.getInt("SizeStage"));
        }
        this.queenId = tag.hasUUID("QueenUUID") ? tag.getUUID("QueenUUID") : null;
    }
}
