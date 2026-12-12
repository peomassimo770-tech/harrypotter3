package it.hpmod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Oggetto a parte (non un incantesimo): click destro per volare come fumo nero, di nuovo per tornare normale. */
public class ApparitionItem extends Item {
    public ApparitionItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient() || !(player instanceof ServerPlayerEntity p)) {
            return TypedActionResult.success(stack, world.isClient());
        }
        ApparitionFlight.toggle(p);
        p.getItemCooldownManager().set(this, 10);
        return TypedActionResult.success(stack, false);
    }
}
