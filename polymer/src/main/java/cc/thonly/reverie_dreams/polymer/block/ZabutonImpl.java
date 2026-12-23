package cc.thonly.reverie_dreams.polymer.block;

import cc.thonly.reverie_dreams.block.decor.ZabutonBlock;
import cc.thonly.reverie_dreams.block.decor.ZabutonSupportInteraction;
import eu.pb4.factorytools.api.block.FactoryBlock;
import eu.pb4.factorytools.api.block.model.generic.ShiftyBlockStateModel;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.BlockAwareAttachment;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Lowered cushions live above their visible cell. Never send a ghost carpet in that host cell. */
public final class ZabutonImpl implements FactoryBlock, PolymerTexturedBlock {
    private final ZabutonBlock block;
    private final BlockState carpet;

    public ZabutonImpl(ZabutonBlock block) {
        this.block = block;
        this.carpet = BuiltInRegistries.BLOCK.getValue(
                Identifier.withDefaultNamespace(block.color().getName() + "_carpet")).defaultBlockState();
    }

    @Override public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        // Polymer also uses this proxy for server-side player collision queries.
        // The slab/bed/floor below supplies the walking surface on both ends.
        return lowered(state) ? Blocks.AIR.defaultBlockState() : carpet;
    }

    static boolean lowered(BlockState state) {
        return state.getValue(ZabutonBlock.SUPPORT) != ZabutonBlock.Support.FLOOR;
    }

    static Vec3 interactionOffset(BlockState state) {
        return new Vec3(0, -.5 + state.getValue(ZabutonBlock.SUPPORT).offsetY(), 0);
    }

    @Override public ElementHolder createElementHolder(ServerLevel world, BlockPos pos, BlockState state) {
        return new Model(world, pos.immutable(), state);
    }

    @Override public boolean isIgnoringBlockInteractionPlaySoundExceptedEntity(BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack, ServerLevel world, BlockHitResult hit) {
        return true;
    }

    final class Model extends ShiftyBlockStateModel implements VirtualElement.InteractionHandler {
        private final ServerLevel world;
        private final Map<ServerPlayer, Long> lastUse = new WeakHashMap<>();
        private InteractionElement interaction;

        Model(ServerLevel world, BlockPos pos, BlockState state) {
            super(state, pos, 100);
            this.world = world;
            applyUpdates(state, pos);
        }

        @Override protected void applyUpdates(BlockState state, BlockPos pos) {
            if (!state.is(block) || !lowered(state)) {
                if (interaction != null) removeElement(interaction);
                interaction = null;
                return;
            }
            if (interaction == null) {
                interaction = new InteractionElement(this);
                interaction.setSize(1, 1 / 16f);
                interaction.setResponse(true);
                interaction.setOffset(interactionOffset(state));
                addElement(interaction);
            } else {
                interaction.setOffset(interactionOffset(state));
                interaction.tick();
            }
        }

        /** Recompute the ray on the server; never trust virtual-entity packet coordinates. */
        private BlockHitResult target(ServerPlayer player) {
            if (interaction == null || !(getAttachment() instanceof BlockAwareAttachment attachment)
                    || !attachment.isPartOfTheWorld() || player.level() != world || !player.isAlive()
                    || player.isSpectator()) return null;
            // FactoryTools can reuse this holder after a piston move. Its current attachment
            // owns the position; coordinates captured by the constructor would be stale.
            BlockPos host = attachment.getBlockPos();
            if (!world.hasChunkAt(host) || !world.getWorldBorder().isWithinBounds(host)) return null;
            BlockState state = world.getBlockState(host);
            if (!state.is(block) || !lowered(state) || !state.canSurvive(world, host)
                    || !world.mayInteract(player, host)) return null;
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
            BlockHitResult hit = world.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.BLOCK) return null;
            if (hit.getBlockPos().equals(host)) return hit;
            var resolved = ZabutonSupportInteraction.targetForHit(world.getBlockState(hit.getBlockPos()), world, hit);
            return resolved != null && resolved.pos().equals(host) ? resolved.hostHit(hit) : null;
        }

        @Override public void interact(ServerPlayer player, InteractionHand hand, Vec3 ignored, boolean secondary) {
            var hit = target(player);
            if (hit == null) return;
            long tick = world.getGameTime();
            // Interact-at and generic-interact can arrive together. Do not seat/eject twice.
            if (lastUse.getOrDefault(player, Long.MIN_VALUE) == tick) return;
            lastUse.put(player, tick);
            player.setShiftKeyDown(secondary);
            player.gameMode.useItemOn(player, world, player.getItemInHand(hand), hand, hit);
        }

        @Override public void attack(ServerPlayer player) {
            var hit = target(player);
            if (hit == null || player.blockActionRestricted(world, hit.getBlockPos(), player.gameMode.getGameModeForPlayer())) return;
            // The client targets an interaction entity and cannot send block-mining progress.
            // Like other entity decorations, a hit removes only the cushion, through vanilla
            // game-mode destruction (adventure/tool/drop rules), never the bed/slab/banner.
            player.gameMode.destroyBlock(hit.getBlockPos());
        }

        @Override public void pickItem(ServerPlayer player, boolean includeData) {
            var hit = target(player);
            if (hit != null)
                player.connection.handlePickItemFromBlock(new ServerboundPickItemFromBlockPacket(hit.getBlockPos(), includeData));
        }
    }
}
