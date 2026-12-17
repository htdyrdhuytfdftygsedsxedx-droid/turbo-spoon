package pl.kopiarka.mixin;

import net.minecraft.block.*;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(HopperBlockEntity.class)
public class HopperMixin {
    // poprzedni stan zasilania każdej kopiarki
    @Unique
    private static final Map<HopperBlockEntity, Boolean> kopiarka$power = new WeakHashMap<>();

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void kopiarka$tick(World world, BlockPos pos, BlockState state,
                                      HopperBlockEntity hopper, CallbackInfo ci) {
        if (!(world.getBlockEntity(pos.up()) instanceof ShulkerBoxBlockEntity shulker)) return;

        BlockPos target = pos.offset(state.get(HopperBlock.FACING));
        if (!(world.getBlockState(target).getBlock() instanceof ChestBlock)) return;

        boolean hasLever = false;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.offset(dir)).isOf(Blocks.LEVER)) hasLever = true;
        }
        if (!hasLever) return;

        // to jest kopiarka: lejek nie może wyciągać oryginałów z shulkera
        ci.cancel();

        boolean powered = world.isReceivingRedstonePower(pos);
        Boolean before = kopiarka$power.put(hopper, powered);
        if (!powered || before == null || before) return;

        Inventory chest = HopperBlockEntity.getInventoryAt(world, target);
        if (chest == null) return;
        for (int i = 0; i < shulker.size(); i++) {
            ItemStack stack = shulker.getStack(i);
            if (!stack.isEmpty()) {
                HopperBlockEntity.transfer(null, chest, stack.copy(), null);
            }
        }
        chest.markDirty();
    }
}
