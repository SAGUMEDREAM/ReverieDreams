package cc.thonly.reverie_dreams.registry.content.block;

import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import cc.thonly.reverie_dreams.world.settlement.tengu.SentryBell;
import cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation;
import cc.thonly.reverie_dreams.world.settlement.tengu.WindVent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.List;
import static cc.thonly.reverie_dreams.registry.content.block.RDBlocks.registerBlock;

public final class RDTenguBlocks {
    public static final BlockDelegate VAT = station("washi_vat", TenguStation.Job.PULP);
    public static final BlockDelegate RACK = station("washi_rack", TenguStation.Job.DRY);
    public static final BlockDelegate PRESS = station("tengu_press", TenguStation.Job.PRINT);
    public static final BlockDelegate MAIL = station("tengu_mailbox", TenguStation.Job.POST);
    public static final BlockDelegate NEWSSTAND = station("newsstand", TenguStation.Job.NEWSSTAND);
    public static final BlockDelegate SHOGI = station("tengu_shogi", TenguStation.Job.SHOGI);
    public static final BlockDelegate VENT = registerBlock("tengu_vent", WindVent::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DISPENSER));
    public static final BlockDelegate BELL = registerBlock("sentry_bell", SentryBell::new, BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK));
    public static final List<BlockDelegate> STATIONS = List.of(VAT, RACK, PRESS, MAIL, SHOGI, NEWSSTAND);
    public static final List<BlockDelegate> ALL = List.of(VAT, RACK, PRESS, MAIL, SHOGI, VENT, BELL, NEWSSTAND);

    private static BlockDelegate station(String name, TenguStation.Job job) {
        return registerBlock(name, p -> new TenguStation(job, p), BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    }
    private RDTenguBlocks() {}
    public static void initialize() {}
}
