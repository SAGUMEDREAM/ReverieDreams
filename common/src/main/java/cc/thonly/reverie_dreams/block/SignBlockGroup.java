package cc.thonly.reverie_dreams.block;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class SignBlockGroup {
    public Block standingBlock;
    public Block wallBlock;
    public Item sign;
}
