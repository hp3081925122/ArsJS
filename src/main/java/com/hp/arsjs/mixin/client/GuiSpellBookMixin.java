package com.hp.arsjs.mixin.client;

import com.hollingsworth.arsnouveau.api.spell.ISpellCaster;
import com.hollingsworth.arsnouveau.api.util.CasterUtil;
import com.hollingsworth.arsnouveau.client.gui.book.BaseBook;
import com.hollingsworth.arsnouveau.client.gui.book.GuiSpellBook;
import com.hollingsworth.arsnouveau.client.gui.buttons.GuiSpellSlot;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 动态适配自定义法术书的槽位数量（Ars Nouveau 4.12.7 原版 GuiSpellBook.init 硬编码了 10 个 GuiSpellSlot）：
 * 当法术书的 ISpellCaster.getMaxSlots() 不等于 10 时，自动按实际槽位数重建右侧法术槽按钮列表。
 */
@Mixin(GuiSpellBook.class)
public abstract class GuiSpellBookMixin extends BaseBook {

    @Shadow(remap = false)
    public ItemStack bookStack;

    @Shadow(remap = false)
    public int selectedSpellSlot;

    @Shadow(remap = false)
    public GuiSpellSlot selected_slot;

    @Shadow(remap = false)
    public abstract void onSlotChange(net.minecraft.client.gui.components.Button button);

    @Inject(method = "init()V", at = @At("TAIL"))
    private void arsjs$syncCustomSpellSlots(CallbackInfo ci) {
        if (this.bookStack == null || this.bookStack.isEmpty()) {
            return;
        }
        ISpellCaster caster = CasterUtil.getCaster(this.bookStack);
        if (caster == null) {
            return;
        }
        int maxSlots = caster.getMaxSlots();
        if (maxSlots <= 0 || maxSlots == 10) {
            return;
        }

        // 移除父类硬编码创建的 10 个 GuiSpellSlot
        List<GuiSpellSlot> existing = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof GuiSpellSlot slot) {
                existing.add(slot);
            }
        }
        for (GuiSpellSlot slot : existing) {
            this.removeWidget(slot);
        }

        int currentSlot = Math.max(0, Math.min(maxSlots - 1, caster.getCurrentSlot()));
        int perCol = maxSlots <= 12 ? maxSlots : 12;
        int rowSpacing = maxSlots <= 10 ? 15 : Math.max(12, 168 / perCol);

        this.selected_slot = null;
        for (int i = 0; i < maxSlots; i++) {
            int col = i / perCol;
            int row = i % perCol;
            int x = this.bookLeft + 281 + col * 20;
            int y = this.bookTop + 1 + rowSpacing * (row + 1);
            String name = caster.getSpellName(i);
            GuiSpellSlot slot = new GuiSpellSlot(x, y, i, name, this::onSlotChange);
            if (i == currentSlot) {
                this.selected_slot = slot;
                this.selectedSpellSlot = i;
                slot.isSelected = true;
            }
            this.addRenderableWidget(slot);
        }
    }
}
