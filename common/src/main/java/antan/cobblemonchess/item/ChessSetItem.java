package antan.cobblemonchess.item;

import antan.cobblemonchess.match.ChallengeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Optional;

public final class ChessSetItem extends Item {
    private final ChessSetType type;

    public ChessSetItem(Properties properties, ChessSetType type) {
        super(properties);
        this.type = type;
    }

    public ChessSetType type() {
        return type;
    }

    public static Optional<ChessSetItem> held(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof ChessSetItem item) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && target instanceof ServerPlayer serverTarget) {
            ChallengeManager.interact(serverPlayer, serverTarget);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.cobblemonchess.chess_set.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.cobblemonchess.chess_set.region", type.region())
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
