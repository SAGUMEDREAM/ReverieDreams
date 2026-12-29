package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

public interface LunarResident extends SettlementTradeSession.Merchant {
    LunarLife life();
    @Nullable BlockPos post();

    @Override
    default SettlementTradeSession settlementTradeSession() {
        return life().session();
    }
}
