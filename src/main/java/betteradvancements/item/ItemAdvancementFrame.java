package betteradvancements.item;

import betteradvancements.entity.EntityAdvancementFrame;
import betteradvancements.reference.Reference;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class ItemAdvancementFrame extends Item {
    public ItemAdvancementFrame() {
        setRegistryName(Reference.ID, "advancementframe");
        setTranslationKey(Reference.ID + ".advancementframe");
        setCreativeTab(CreativeTabs.DECORATIONS);
        addPropertyOverride(new ResourceLocation(Reference.ID, "texture"),
            (stack, world, entity) -> getTexture(stack));
    }

    public static int getTexture(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("Texture")) return 0;
        if (tag.hasKey("Texture", 99)) return Math.max(0, Math.min(2, tag.getInteger("Texture")));
        String value = tag.getString("Texture");
        return "gold".equalsIgnoreCase(value) ? 1
            : "dynamic".equalsIgnoreCase(value) ? 2 : 0;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        BlockPos target = pos.offset(facing);
        if (facing.getAxis().isVertical() || !player.canPlayerEdit(target, facing, stack)) return EnumActionResult.FAIL;

        // Surface checks against the client world's entity list can temporarily disagree
        // with the server.  Let the authoritative side create and validate the hanging
        // entity, while the client reports a handled use just like vanilla hanging items.
        if (world.isRemote) return EnumActionResult.SUCCESS;

        EntityAdvancementFrame frame = new EntityAdvancementFrame(world, target, facing);
        frame.readFromItem(stack);
        // EntityItemFrame performs the same support/collision check periodically and
        // drops itself when the surface is invalid.  Do not let an eager check silently
        // prevent this custom hanging entity from ever reaching the world.
        if (!world.spawnEntity(frame)) return EnumActionResult.FAIL;
        frame.playPlaceSound();
        stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("Advancement", 8)) tooltip.add("§7" + tag.getString("Advancement"));
        int texture = getTexture(stack);
        tooltip.add(texture == 1 ? "§6Gold" : texture == 2 ? "§eDynamic" : "§7Silver");
    }
}
