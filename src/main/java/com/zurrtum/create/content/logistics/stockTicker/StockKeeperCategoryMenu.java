package com.zurrtum.create.content.logistics.stockTicker;

import com.zurrtum.create.AllMenuTypes;
import com.zurrtum.create.content.logistics.filter.FilterItem;
import com.zurrtum.create.foundation.gui.menu.MenuBase;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class StockKeeperCategoryMenu extends MenuBase<StockTickerBlockEntity> {

    public boolean slotsActive = true;
    public ItemStackHandler proxyInventory;
    // Where the category in the slot came from, or -1 for a new one
    private int editedIndex = -1;
    private ItemStack editedFilter = ItemStack.EMPTY;

    public StockKeeperCategoryMenu(int id, Inventory inv, StockTickerBlockEntity contentHolder) {
        super(AllMenuTypes.STOCK_KEEPER_CATEGORY, id, inv, contentHolder);
    }

    @Override
    protected void initAndReadInventory(StockTickerBlockEntity contentHolder) {
        proxyInventory = new ItemStackHandler(1);
    }

    @Override
    protected void addSlots() {
        addSlot(new InactiveItemHandlerSlot(proxyInventory, 0, 16, 24));
        addPlayerSlots(18, 106);
    }

    @Override
    protected Slot createPlayerSlot(Inventory inventory, int index, int x, int y) {
        return new InactiveSlot(inventory, index, x, y);
    }

    @Override
    protected void saveData(StockTickerBlockEntity contentHolder) {
    }

    /**
     * A client starts to edit a category. Its filter moves to the slot, so it's in one place only.
     */
    public void startEditing(ItemStack category) {
        stopEditing();
        int index = StockTickerBlockEntity.findCategory(contentHolder.categories, category);
        if (index == -1) {
            // The client already shows it in the slot
            sendAllDataToRemote();
            return;
        }
        editedFilter = contentHolder.categories.remove(index);
        editedIndex = index;
        proxyInventory.setItem(0, editedFilter.copy());
        contentHolder.notifyUpdate();
    }

    /**
     * What's in the slot becomes the category that was edited, or a new one.
     */
    public void stopEditing() {
        ItemStack filter = proxyInventory.getItem(0);
        if (!filter.isEmpty() && !contentHolder.isRemoved()) {
            List<ItemStack> categories = contentHolder.categories;
            int index = editedIndex == -1 ? categories.size() : Math.min(editedIndex, categories.size());
            categories.add(index, filter.copy());
            proxyInventory.setItem(0, ItemStack.EMPTY);
            contentHolder.notifyUpdate();
        }
        editedIndex = -1;
        editedFilter = ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide()) {
            return;
        }
        // Closed without confirming: a category that wasn't changed stays one, anything else is the player's
        if (editedIndex != -1 && ItemStack.matches(proxyInventory.getItem(0), editedFilter)) {
            stopEditing();
        }
        clearContainer(player, proxyInventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return !contentHolder.isRemoved() && player.isWithinBlockInteractionRange(contentHolder.getBlockPos(), 4);
    }

    class InactiveSlot extends Slot {
        public InactiveSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y, playerSection(index));
        }

        @Override
        public boolean isActive() {
            return slotsActive;
        }
    }

    class InactiveItemHandlerSlot extends Slot {
        public InactiveItemHandlerSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y, Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return super.mayPlace(stack) && (stack.isEmpty() || stack.getItem() instanceof FilterItem);
        }

        @Override
        public boolean isActive() {
            return slotsActive;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player pPlayer, int index) {
        Slot clickedSlot = getSlot(index);
        if (!clickedSlot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = clickedSlot.getItem();
        int size = 1;
        boolean success;
        if (index < size) {
            success = !moveItemStackTo(stack, size, slots.size(), true);
        } else {
            success = !moveItemStackTo(stack, 0, size, false);
        }

        return success ? ItemStack.EMPTY : stack;
    }

}
