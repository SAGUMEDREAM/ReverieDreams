package cc.thonly.reverie_dreams.world.dream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import org.jetbrains.annotations.Nullable;

public interface DreamSleepAnchor {
    @Nullable BlockPos reverie_dreams$getDreamSleepAnchor();

    void reverie_dreams$setDreamSleepAnchor(@Nullable BlockPos pos);

    @Nullable GlobalPos reverie_dreams$getDreamEntryBed();

    void reverie_dreams$setDreamEntryBed(@Nullable GlobalPos pos);

    boolean reverie_dreams$isLoadingSleepData();
}
