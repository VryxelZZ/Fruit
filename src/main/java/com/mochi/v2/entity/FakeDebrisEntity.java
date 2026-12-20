package com.mochi.v2.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Mảnh địa hình 3D giả (FakeDebrisEntity).
 * - Lưu BlockState thật của mặt đất tại điểm va chạm (qua DataTracker).
 * - Nảy tung lên, xoay lộn nhào theo trọng lực, rồi tự chìm xuống biến mất.
 * - TUYỆT ĐỐI KHÔNG phá hỏng hay thay đổi block thật trong thế giới.
 */
public class FakeDebrisEntity extends Entity {
    private static final TrackedData<Integer> BLOCK_STATE_ID =
            DataTracker.registerData(FakeDebrisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> SCALE =
            DataTracker.registerData(FakeDebrisEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> MAX_LIFE =
            DataTracker.registerData(FakeDebrisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> SPIN_SPEED =
            DataTracker.registerData(FakeDebrisEntity.class, TrackedDataHandlerRegistry.FLOAT);

    public float rotX, rotY, rotZ;
    public float prevRotX, prevRotY, prevRotZ;
    private int ageTicks = 0;

    public FakeDebrisEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = false;
    }

    public FakeDebrisEntity(World world, double x, double y, double z, BlockState state,
                            Vec3d velocity, float scale, int maxLife, float spinSpeed) {
        this(ModEntities.FAKE_DEBRIS, world);
        this.setPosition(x, y, z);
        this.setVelocity(velocity);
        this.setBlockState(state == null || state.isAir() ? Blocks.DIRT.getDefaultState() : state);
        this.dataTracker.set(SCALE, scale);
        this.dataTracker.set(MAX_LIFE, maxLife);
        this.dataTracker.set(SPIN_SPEED, spinSpeed);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(BLOCK_STATE_ID, Block.getRawIdFromState(Blocks.STONE.getDefaultState()));
        builder.add(SCALE, 0.85f);
        builder.add(MAX_LIFE, 55);
        builder.add(SPIN_SPEED, 12.0f);
    }

    public void setBlockState(BlockState state) {
        this.dataTracker.set(BLOCK_STATE_ID, Block.getRawIdFromState(state));
    }

    public BlockState getBlockState() {
        BlockState state = Block.getStateFromRawId(this.dataTracker.get(BLOCK_STATE_ID));
        return state.isAir() ? Blocks.STONE.getDefaultState() : state;
    }

    public float getDebrisScale() {
        return this.dataTracker.get(SCALE);
    }

    public int getMaxLife() {
        return this.dataTracker.get(MAX_LIFE);
    }

    public float getSpinSpeed() {
        return this.dataTracker.get(SPIN_SPEED);
    }

    public int getAgeTicks() {
        return ageTicks;
    }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;

        prevRotX = rotX;
        prevRotY = rotY;
        prevRotZ = rotZ;

        int maxLife = getMaxLife();
        float spin = getSpinSpeed();

        // Chuyển sang pha chìm dần trong 16 tick cuối
        if (ageTicks > maxLife - 16) {
            this.noClip = true;
            this.setPosition(this.getX(), this.getY() - 0.055, this.getZ());
        } else {
            // Trọng lực và ma sát đơn giản
            Vec3d vel = this.getVelocity().add(0.0, -0.065, 0.0);
            this.setVelocity(vel);
            this.move(MovementType.SELF, this.getVelocity());

            if (this.isOnGround()) {
                this.setVelocity(this.getVelocity().multiply(0.55, -0.22, 0.55));
                rotX += spin * 0.15f;
            } else {
                rotX += spin;
                rotY += spin * 0.7f;
                rotZ += spin * 0.45f;
            }
        }

        if (!this.getEntityWorld().isClient() && ageTicks >= maxLife) {
            this.discard();
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) {
        this.ageTicks = view.getInt("AgeTicks", 0);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        view.putInt("AgeTicks", this.ageTicks);
    }

    @Override
    public boolean canHit() {
        return false;
    }
}
