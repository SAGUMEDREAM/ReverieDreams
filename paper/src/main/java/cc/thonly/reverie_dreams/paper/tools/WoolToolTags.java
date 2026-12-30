package cc.thonly.reverie_dreams.paper.tools;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent;
import net.momirealms.craftengine.core.util.Key;
import net.momirealms.craftengine.proxy.minecraft.core.HolderProxy.ReferenceProxy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The Mod gives shears a dedicated wool tag. Vanilla shears only consult minecraft:wool.
 * CE expands that tag to vibration occlusion, which the Mod does not give its stairs or slabs.
 * Keep the speed and damping, and correct only the server-side holders CE owns for these shapes.
 */
final class WoolToolTags implements Listener {
    private static final Key SHEARS = Ids.key("shears_wool");
    private static final Key OCCLUSION = Key.of("minecraft:occludes_vibration_signals");
    private record Binding(Set<Object> original, Set<Object> installed) {}
    private final Map<Object, Binding> changed = new IdentityHashMap<>();

    @EventHandler
    public void onReload(CraftEngineReloadEvent event) {
        bind();
    }

    void bind() {
        restore();
        for (var block : CraftEngineBlocks.loadedBlocks().values()) {
            if (!block.id().namespace().equals(Ids.MOD_ID)) continue;
            for (var state : block.variantProvider().states()) {
                var tags = state.settings().tags();
                if (!tags.contains(SHEARS) || tags.contains(OCCLUSION)) continue;
                var wrapper = state.customBlockState();
                if (!wrapper.isCustom()) continue;
                var holder = ((BlockState) wrapper.minecraftState()).typeHolder();
                if (!holder.is(BlockTags.WOOL) || !holder.is(BlockTags.OCCLUDES_VIBRATION_SIGNALS)) continue;
                var original = ReferenceProxy.INSTANCE.getTags(holder);
                var adjusted = new HashSet<>(original);
                adjusted.remove(BlockTags.OCCLUDES_VIBRATION_SIGNALS);
                var installed = Set.copyOf(adjusted);
                ReferenceProxy.INSTANCE.setTags(holder, installed);
                changed.put(holder, new Binding(original, installed));
            }
        }
    }

    private void restore() {
        changed.forEach((holder, binding) -> {
            if (ReferenceProxy.INSTANCE.getTags(holder) == binding.installed())
                ReferenceProxy.INSTANCE.setTags(holder, binding.original());
        });
        changed.clear();
    }

    void close() {
        HandlerList.unregisterAll(this);
        restore();
    }
}
