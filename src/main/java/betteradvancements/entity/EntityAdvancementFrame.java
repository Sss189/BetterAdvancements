package betteradvancements.entity;

import betteradvancements.BetterAdvancements;
import betteradvancements.item.ItemAdvancementFrame;
import betteradvancements.item.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

import javax.annotation.Nullable;

public class EntityAdvancementFrame extends EntityItemFrame implements IEntityAdditionalSpawnData {
    private static final DataParameter<String> ADVANCEMENT = EntityDataManager.createKey(EntityAdvancementFrame.class, DataSerializers.STRING);
    private static final DataParameter<Integer> TEXTURE = EntityDataManager.createKey(EntityAdvancementFrame.class, DataSerializers.VARINT);

    public EntityAdvancementFrame(World world) {
        super(world);
    }

    public EntityAdvancementFrame(World world, BlockPos pos, EnumFacing facing) {
        super(world, pos, facing);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(ADVANCEMENT, "");
        this.dataManager.register(TEXTURE, 0);
    }

    public void readFromItem(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return;
        setAdvancement(tag.getString("Advancement"));
        setTexture(ItemAdvancementFrame.getTexture(stack));
    }

    public String getAdvancement() { return this.dataManager.get(ADVANCEMENT); }
    public void setAdvancement(String id) { this.dataManager.set(ADVANCEMENT, id == null ? "" : id); }
    public int getTexture() { return this.dataManager.get(TEXTURE); }
    public void setTexture(int texture) { this.dataManager.set(TEXTURE, Math.max(0, Math.min(2, texture))); }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(this.getHangingPosition().toLong());
        buffer.writeByte(this.facingDirection.getHorizontalIndex());
    }

    @Override
    public void readSpawnData(ByteBuf additionalData) {
        this.hangingPosition = BlockPos.fromLong(additionalData.readLong());
        this.updateFacingWithBoundingBox(EnumFacing.byHorizontalIndex(additionalData.readUnsignedByte()));
    }

    @Override
    public boolean onValidSurface() {
        if (this.facingDirection == null) return false;
        BlockPos support = this.getHangingPosition().offset(this.facingDirection.getOpposite());
        IBlockState state = this.world.getBlockState(support);
        return state.isSideSolid(this.world, support, this.facingDirection)
            || state.getMaterial().isSolid();
    }

    @Override public int getWidthPixels() { return 12; }
    @Override public int getHeightPixels() { return 12; }

    @Override
    public void onBroken(@Nullable Entity brokenEntity) {
        playSound(SoundEvents.ENTITY_ITEMFRAME_BREAK, 1.0F, 1.0F);
        if (!this.world.getGameRules().getBoolean("doEntityDrops")) return;
        if (brokenEntity instanceof EntityPlayer && ((EntityPlayer) brokenEntity).capabilities.isCreativeMode) return;
        ItemStack drop = new ItemStack(ModItems.ADVANCEMENT_FRAME);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Texture", getTexture());
        tag.setString("Advancement", getAdvancement());
        drop.setTagCompound(tag);
        entityDropItem(drop, 0.0F);
    }

    @Override public void playPlaceSound() { playSound(SoundEvents.ENTITY_ITEMFRAME_PLACE, 1.0F, 1.0F); }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.world.isRemote && !getAdvancement().isEmpty()) {
            try { BetterAdvancements.proxy.openAdvancement(new ResourceLocation(getAdvancement())); }
            catch (IllegalArgumentException ignored) {}
        }
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("Texture", getTexture());
        compound.setString("Advancement", getAdvancement());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        setTexture(compound.getInteger("Texture"));
        setAdvancement(compound.getString("Advancement"));
    }
}
