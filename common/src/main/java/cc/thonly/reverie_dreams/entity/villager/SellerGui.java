package cc.thonly.reverie_dreams.entity.villager;

import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import eu.pb4.sgui.api.gui.MerchantGui;
import eu.pb4.sgui.impl.virtual.merchant.VirtualTradeOutputSlot;
import lombok.Getter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;

@Getter
public class SellerGui extends MerchantGui {
    private final AbstractSeller self;
    private final ServerPlayer customer;

    public SellerGui(ServerPlayer player, AbstractSeller self) {
        super(player, false);
        this.self = self;
        this.customer = player;
        this.setSlot(2, new VirtualTradeOutputSlot(player, this.merchant, this.merchantInventory, 2, 0, 0) {
            @Override public void onTake(Player actor, ItemStack stack) {
                var offer = SellerGui.this.merchantInventory.getActiveOffer();
                int before = offer == null ? 0 : offer.getUses();
                super.onTake(actor, stack);
                if (offer != null && offer.getUses() > before)
                    ResidentQuestEvents.traded(customer, offer, offer.getUses() - before);
            }
        });
        this.init();
    }

    public void init() {
        this.setTitle(this.self.getName());
        List<MerchantOffer> villagerOffers = this.self.getVillagerOffers();
        for (MerchantOffer offer : villagerOffers) {
            this.addTrade(offer);
        }
    }

    public boolean canTrade(MerchantOffer offer) {
        return offer.getUses() < offer.getMaxUses();
    }

    @Override
    public boolean onTrade(MerchantOffer offer) {
        if (!valid() || !canTrade(offer)) {
            return false;
        }

        MerchantOffer before = offer.copy();

        boolean success = super.onTrade(offer);

        if (!success) {
            return false;
        }

        this.self.trade(IngredientStack.of(before.assemble()));
        this.self.notifyTrade(before);

        return true;
    }

    @Override
    public void onOpen() {
        super.onOpen();
        this.self.getSessions().add(this);
    }

    @Override
    public void onTick() {
        if (!valid()) {
            close();
            return;
        }
        super.onTick();
        this.self.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 20, false, false));
    }

    private boolean valid() {
        return self.isAlive() && customer.isAlive() && self.level() == customer.level()
                && customer.distanceToSqr(self) <= 64 && self.getSessions().contains(this);
    }

    @Override
    public void onRemoved() {
        self.getSessions().remove(this);
        super.onRemoved();
    }
}
