package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoTreeProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockHash;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/**
 * A rock shelf beside the Deep Road bridge carries the shrine of its guardian. The bridge princess of TH11 stage 2 is
 * the bridge's youkai and its protector. The cherry tree recalls her "Hanasaka Jiisan" spell cards, the three green
 * candles her "Ushi no Toki Mairi". The shelf and the shrine are Minecraft adaptations.
 */
final class BridgeShrine {
    private static final int AXIS=3376, FRONT=8316, BACK=8291, TORII=8311, ALTAR=8294;
    private static final int TREE_X=3368, TREE_Z=8304;
    private static final int[] EYES={3370,3382};
    private static final Map<Long,List<Span>> CHERRY=GensokyoOldCapitalLandscape.trees(List.of(
            new GensokyoOldCapitalLandscape.Planting(TREE_X,TREE_Z,0,GensokyoTreeProfile.CHERRY,Blocks.CHERRY_LOG,Blocks.CHERRY_LEAVES)),
            (tree,point)->crownFits(tree.x()+point.x(),point.y(),tree.z()+point.z()));

    private BridgeShrine() {}

    private static boolean crownFits(int x,int y,int z) {
        double dx=(x-AXIS)/20.0,dz=(z-8320)/25.0;
        int side=Math.abs(x-AXIS);
        return dx*dx+dz*dz<1 && (z<FRONT || y>5) && (side>2 || y>5) && (z>ALTAR+4 || side>5)
                && (Math.abs(z-TORII)>1 || side>3 || y>8);
    }

    /** The bridge's north rail opens here. */
    static BlockState gate(int x) {
        return Math.abs(x-AXIS)>1 ? null : Blocks.SPRUCE_FENCE_GATE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH).setValue(FenceGateBlock.OPEN,true);
    }

    /** Green eyes look up from the bottom of the shaft ("The Unseen Green-Eyed Monster"). */
    static void eyes(List<Span> spans,int x,int z,int bottom) {
        if (Math.abs(z-8330)>1) return;
        for (int eye:EYES) {
            int dx=Math.abs(x-eye);
            if (dx+Math.abs(z-8330)<=2) spans.add(new Span(bottom,bottom+1,
                    (dx==0 ? Blocks.VERDANT_FROGLIGHT : Blocks.BLACK_CONCRETE).defaultBlockState()));
        }
    }

    static void column(List<Span> spans,int deck,int x,int z,boolean shaft,boolean furnished) {
        if (Math.abs(x-AXIS)>18 || z<BACK || z>FRONT+8) return;
        int side=Math.abs(x-AXIS);
        boolean alcove=side<=6 && z<=ALTAR+6;
        if (alcove) spans.add(new Span(deck+1,deck+9-side*side/8,Blocks.AIR.defaultBlockState()));
        double reach=FRONT+1-z, spread=Math.clamp(reach/12,0,1);
        double width=4+7*spread*spread*(3-2*spread)+1.5*rockNoise(x,z,5,883);
        if (z<=FRONT && side<=width && (shaft || alcove)) shelf(spans,deck,x,z,side,width,reach);
        if (z<=FRONT && side<=5) shrine(spans,deck,x-AXIS,z,furnished);
        GensokyoOldCapitalLandscape.treeColumn(spans,CHERRY,deck,x,z);
        if (x==TREE_X+3 && z==TREE_Z+3) lamp(spans,deck+1,x,z,furnished);
        if (x==TREE_X+2 && z==TREE_Z) spans.add(new Span(deck+1,deck+2,candles()));
    }

    private static void shelf(List<Span> spans,int deck,int x,int z,int side,double width,double reach) {
        int depth=(int)Math.round(2+(width-side)*1.2+Math.max(0,reach-5)*.8+3*rockNoise(x,z,6,887));
        Block rock=rockNoise(x,z,7,907)>.2 ? Blocks.MOSSY_COBBLESTONE : rockNoise(x,z,5,911)>0 ? Blocks.TUFF : Blocks.STONE;
        spans.add(new Span(deck-Math.max(2,depth),deck,rock.defaultBlockState()));
        boolean path=side<=1;
        double wear=rockHash(x,z,919);
        Block ground=path ? wear>.5 ? Blocks.CRACKED_STONE_BRICKS : wear>-.3 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS
                : rockNoise(x,z,4,929)>-.35 ? Blocks.MOSS_BLOCK : Blocks.TUFF;
        spans.add(new Span(deck,deck+1,ground.defaultBlockState()));
        if (path) return;
        if (side>width-1.3 && z<FRONT-1) {
            // Boulders along the brink stand in for a rail.
            spans.add(new Span(deck+1,deck+2+(rockHash(x,z,937)>.6 ? 1 : 0),rock.defaultBlockState()));
        } else if (ground==Blocks.MOSS_BLOCK && Math.hypot(x-TREE_X,z-TREE_Z)<8.5 && rockHash(x,z,941)>-.35) {
            spans.add(new Span(deck+1,deck+2,Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(FlowerBedBlock.AMOUNT,1+(int)((rockHash(x,z,947)+1)*1.99))
                    .setValue(HorizontalDirectionalBlock.FACING,Direction.from2DDataValue((int)((rockHash(x,z,953)+1)*1.99)))));
        } else if (ground==Blocks.MOSS_BLOCK && rockHash(x,z,967)>.55) {
            spans.add(new Span(deck+1,deck+2,Blocks.FERN.defaultBlockState()));
        }
    }

    private static void shrine(List<Span> spans,int deck,int u,int z,boolean furnished) {
        int side=Math.abs(u);
        if (z==TORII && side<=3) {
            var beam=Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X);
            if (side==2) {
                spans.add(new Span(deck+1,deck+6,Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState()));
                spans.add(new Span(deck+1,deck+2,Blocks.POLISHED_BLACKSTONE.defaultBlockState()));
            }
            if (side<=2) spans.add(new Span(deck+4,deck+5,beam));
            spans.add(new Span(deck+6,deck+7,beam));
            spans.add(new Span(deck+7,deck+8,Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()));
            if (furnished && side<=1) spans.add(new Span(deck+5,deck+6,facingSouth(RDJapaneseShrineBlocks.SHIMENAWA.asBlock())));
        }
        if (side<=1 && z<=ALTAR+1 && z>=ALTAR-1) {
            spans.add(new Span(deck+1,deck+2,(z>ALTAR ? Blocks.MOSSY_STONE_BRICK_SLAB : Blocks.MOSSY_STONE_BRICKS).defaultBlockState()));
            if (u==0 && z==ALTAR-1) spans.add(new Span(deck+2,deck+3,furnished ? facingSouth(RDJapaneseShrineBlocks.HOKORA.asBlock())
                    : Blocks.CHISELED_STONE_BRICKS.defaultBlockState()));
            if (u==1 && z==ALTAR) spans.add(new Span(deck+2,deck+3,candles()));
        }
        if (side==3 && z==ALTAR+2) lamp(spans,deck+1,u,z,furnished);
    }

    private static void lamp(List<Span> spans,int y,int x,int z,boolean furnished) {
        spans.add(new Span(y-1,y,Blocks.MOSSY_STONE_BRICKS.defaultBlockState()));
        spans.add(new Span(y,y+1,furnished ? RDBlocks.STONE_LANTERN.asBlock().defaultBlockState() : Blocks.LANTERN.defaultBlockState()));
    }

    private static BlockState candles() {
        return Blocks.GREEN_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES,3).setValue(CandleBlock.LIT,true);
    }

    private static BlockState facingSouth(Block block) {
        return block.defaultBlockState().trySetValue(HorizontalDirectionalBlock.FACING,Direction.SOUTH);
    }
}
