package com.soulworld.douluo.menu;

import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.cultivation.StatCalculator;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.item.SoulBoneItem;
import com.soulworld.douluo.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SoulStatusMenu extends AbstractContainerMenu {
    private final Player player;
    private final Container boneContainer;
    private boolean initializing = true;

    public SoulStatusMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.SOUL_STATUS_MENU.get(), containerId);
        this.player = playerInventory.player;

        PlayerSoulData data = SoulDataHelper.get(player);
        this.boneContainer = new SimpleContainer(7) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!initializing) {
                    syncBonesBackToPlayer();
                }
            }
        };
        List<ItemStack> saved = data.getSoulBones();
        ItemStack[] snapshot = new ItemStack[7];
        for (int i = 0; i < 7; i++) {
            snapshot[i] = i < saved.size() ? saved.get(i).copy() : ItemStack.EMPTY;
        }
        for (int i = 0; i < 7; i++) {
            this.boneContainer.setItem(i, snapshot[i]);
        }
        this.initializing = false;

        int[] slotX = {26, 26, 8, 44, 8, 44, 26};
        int[] slotY = {18, 40, 40, 40, 62, 62, 84};
        for (int i = 0; i < 7; i++) {
            SpiritBoneSlot required = SpiritBoneSlot.values()[i];
            this.addSlot(new Slot(boneContainer, i, slotX[i], slotY[i]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof SoulBoneItem bone && bone.getBoneSlot() == required;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        int invX = 8;
        int invY = 128;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, invX + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, invX + col * 18, invY + 58));
        }
    }

    private void syncBonesBackToPlayer() {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerSoulData data = SoulDataHelper.get(serverPlayer);
            while (data.getSoulBones().size() < 7) {
                data.getSoulBones().add(ItemStack.EMPTY);
            }
            for (int i = 0; i < 7; i++) {
                data.getSoulBones().set(i, boneContainer.getItem(i).copy());
            }
            StatCalculator.applyPlayerStats(serverPlayer);
            SoulDataHelper.saveAndSync(serverPlayer, data);
        }
    }

    @Override
    public void removed(Player player) {
        syncBonesBackToPlayer();
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < 7) {
                if (!this.moveItemStackTo(stack, 7, 43, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (stack.getItem() instanceof SoulBoneItem bone) {
                int targetSlot = bone.getBoneSlot().containerIndex();
                if (!this.moveItemStackTo(stack, targetSlot, targetSlot + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    public Player getPlayer() {
        return player;
    }
}
