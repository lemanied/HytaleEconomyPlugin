package org.hytalehq.economy.util;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.entity.entities.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class InventoryHelper {

    private static final HytaleLogger LOG = HytaleLogger.forEnclosingClass();

    public static class HeldItemResult {
        public final String itemId;
        public final int quantity;
        public final int slot;

        public HeldItemResult(String itemId, int quantity, int slot) {
            this.itemId = itemId;
            this.quantity = quantity;
            this.slot = slot;
        }
    }

    public static class InventoryItem {
        public final String itemId;
        public final int quantity;
        public final int slot;
        public final String section;

        public InventoryItem(String itemId, int quantity, int slot, String section) {
            this.itemId = itemId;
            this.quantity = quantity;
            this.slot = slot;
            this.section = section;
        }
    }

    public static List<InventoryItem> getInventoryItems(Player player) {
        List<InventoryItem> items = new ArrayList<>();

        try {
            Object inventory = invokeMethod(player, "getInventory");
            if (inventory == null) {
                LOG.atWarning().log("Could not get inventory from player");
                return items;
            }

            Object hotbar = invokeMethod(inventory, "getHotbar");
            if (hotbar != null) {
                scanSection(hotbar, "hotbar", items);
            }

            Object backpack = invokeMethod(inventory, "getBackpack");
            if (backpack != null) {
                scanSection(backpack, "backpack", items);
            }

        } catch (Exception e) {
            LOG.atWarning().log("Failed to get inventory items: " + e.getMessage());
        }

        return items;
    }

    private static void scanSection(Object section, String sectionName, List<InventoryItem> items) {
        try {

            Integer size = (Integer) invokeMethod(section, "getSize");
            if (size == null) {
                size = (Integer) invokeMethod(section, "getSlotCount");
            }
            if (size == null) {

                size = sectionName.equals("hotbar") ? 10 : 30;
            }

            for (int slot = 0; slot < size; slot++) {
                try {

                    Object itemStack = invokeMethodWithArg(section, "getItemStack", short.class, (short) slot);
                    if (itemStack == null) {
                        continue;
                    }

                    Boolean isEmpty = (Boolean) invokeMethod(itemStack, "isEmpty");
                    if (isEmpty != null && isEmpty) {
                        continue;
                    }

                    String itemId = getItemId(itemStack);
                    if (itemId == null) {
                        continue;
                    }

                    Integer quantity = (Integer) invokeMethod(itemStack, "getQuantity");
                    if (quantity == null) {
                        quantity = (Integer) invokeMethod(itemStack, "getCount");
                    }
                    if (quantity == null || quantity <= 0) {
                        continue;
                    }

                    items.add(new InventoryItem(itemId, quantity, slot, sectionName));
                } catch (Exception e) {

                }
            }
        } catch (Exception e) {
            LOG.atFine().log("Failed to scan section " + sectionName + ": " + e.getMessage());
        }
    }

    public static HeldItemResult getHeldItem(Player player) {
        try {

            Object inventory = invokeMethod(player, "getInventory");
            if (inventory == null) {
                LOG.atWarning().log("Could not get inventory from player");
                return null;
            }

            Object activeSlotObj = invokeMethod(inventory, "getActiveHotbarSlot");
            int activeSlot = 0;
            if (activeSlotObj instanceof Number) {
                activeSlot = ((Number) activeSlotObj).intValue();
            }

            Object heldItem = invokeMethod(inventory, "getItemInHand");
            if (heldItem == null) {

                heldItem = invokeMethod(inventory, "getActiveHotbarItem");
            }

            if (heldItem == null) {
                LOG.atInfo().log("No item in hand");
                return null;
            }

            LOG.atInfo().log("Got item: " + heldItem.getClass().getName());

            Boolean isEmpty = (Boolean) invokeMethod(heldItem, "isEmpty");
            if (isEmpty != null && isEmpty) {
                LOG.atInfo().log("Item slot is empty");
                return null;
            }

            Object itemType = invokeMethod(heldItem, "getItem");
            String itemId = null;
            if (itemType != null) {
                itemId = (String) invokeMethod(itemType, "getId");
                if (itemId == null) {
                    itemId = (String) invokeMethod(itemType, "getIdentifier");
                }
            }

            if (itemId == null) {
                itemId = (String) invokeMethod(heldItem, "getItemId");
            }
            if (itemId == null) {
                itemId = (String) invokeMethod(heldItem, "getId");
            }

            Integer quantity = (Integer) invokeMethod(heldItem, "getQuantity");
            if (quantity == null) {
                quantity = (Integer) invokeMethod(heldItem, "getCount");
            }

            LOG.atInfo().log("Item details - ID: " + itemId + ", Quantity: " + quantity + ", Slot: " + activeSlot);

            if (itemId == null || quantity == null) {

                logAvailableMethods(heldItem, "ItemStack");
                if (itemType != null) {
                    logAvailableMethods(itemType, "Item");
                }
                LOG.atWarning().log("Could not get item ID or quantity");
                return null;
            }

            return new HeldItemResult(itemId, quantity, activeSlot);
        } catch (Exception e) {
            LOG.atWarning().log("Failed to get held item: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private static void logAvailableMethods(Object obj, String label) {
        if (obj == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(label).append(" methods: ");
        for (Method m : obj.getClass().getMethods()) {

            if (m.getDeclaringClass() == Object.class) continue;
            sb.append(m.getName()).append("(");
            Class<?>[] params = m.getParameterTypes();
            for (int i = 0; i < params.length; i++) {
                if (i > 0) sb.append(",");
                sb.append(params[i].getSimpleName());
            }
            sb.append("), ");
        }
        LOG.atInfo().log(sb.toString());
    }

    public static boolean removeItemFromSlot(Player player, int slot, String expectedItemId, int quantityToRemove) {
        try {
            Object inventory = invokeMethod(player, "getInventory");
            if (inventory == null) {
                LOG.atWarning().log("Could not get inventory");
                return false;
            }

            Object hotbar = invokeMethod(inventory, "getHotbar");
            if (hotbar == null) {
                LOG.atWarning().log("Could not get hotbar section");
                return false;
            }

            short slotShort = (short) slot;

            Object currentItem = invokeMethodWithArg(hotbar, "getItemStack", short.class, slotShort);

            if (currentItem == null) {
                LOG.atWarning().log("No item at hotbar slot " + slot);
                return false;
            }

            LOG.atInfo().log("Got item from hotbar: " + currentItem.getClass().getName());

            Boolean isEmpty = (Boolean) invokeMethod(currentItem, "isEmpty");
            if (isEmpty != null && isEmpty) {
                LOG.atWarning().log("Item at slot " + slot + " is empty");
                return false;
            }

            String itemId = getItemId(currentItem);
            if (!expectedItemId.equals(itemId)) {
                LOG.atWarning().log("Item mismatch: expected " + expectedItemId + ", got " + itemId);
                return false;
            }

            Integer currentQuantity = (Integer) invokeMethod(currentItem, "getQuantity");
            if (currentQuantity == null || currentQuantity < quantityToRemove) {
                LOG.atWarning().log("Insufficient quantity: have " + currentQuantity + ", need " + quantityToRemove);
                return false;
            }

            int remaining = currentQuantity - quantityToRemove;
            LOG.atInfo().log("Removing " + quantityToRemove + " from slot " + slot + ", remaining: " + remaining);

            if (remaining <= 0) {

                invokeMethodWithArg(hotbar, "removeItemStackFromSlot", short.class, slotShort);
                LOG.atInfo().log("Removed item from slot " + slot);
            } else {

                invokeMethodWith2Args(hotbar, "removeItemStackFromSlot", short.class, slotShort, int.class, quantityToRemove);
                LOG.atInfo().log("Removed " + quantityToRemove + " from slot " + slot);
            }

            invokeMethod(inventory, "markChanged");
            invokeMethod(player, "sendInventory");
            return true;
        } catch (Exception e) {
            LOG.atWarning().log("Failed to remove item: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private static String getItemId(Object itemStack) {
        String itemId = null;

        itemId = (String) invokeMethod(itemStack, "getItemId");
        if (itemId != null && itemId.contains(":")) {
            LOG.atFine().log("Got namespaced itemId from ItemStack.getItemId(): " + itemId);
            return itemId;
        }

        Object itemType = invokeMethod(itemStack, "getItem");
        if (itemType != null) {

            String fullId = (String) invokeMethod(itemType, "getFullId");
            if (fullId != null && fullId.contains(":")) {
                LOG.atFine().log("Got namespaced ID from Item.getFullId(): " + fullId);
                return fullId;
            }

            fullId = (String) invokeMethod(itemType, "getQualifiedId");
            if (fullId != null && fullId.contains(":")) {
                LOG.atFine().log("Got namespaced ID from Item.getQualifiedId(): " + fullId);
                return fullId;
            }

            fullId = (String) invokeMethod(itemType, "getNamespacedId");
            if (fullId != null && fullId.contains(":")) {
                LOG.atFine().log("Got namespaced ID from Item.getNamespacedId(): " + fullId);
                return fullId;
            }

            fullId = (String) invokeMethod(itemType, "getIdentifier");
            if (fullId != null && fullId.contains(":")) {
                LOG.atFine().log("Got namespaced ID from Item.getIdentifier(): " + fullId);
                return fullId;
            }

            if (itemId == null) {
                itemId = (String) invokeMethod(itemType, "getId");
            }
            if (itemId == null) {
                itemId = fullId;
            }
        }

        if (itemId == null) {
            itemId = (String) invokeMethod(itemStack, "getId");
        }

        if (itemId != null && !itemId.contains(":")) {
            LOG.atInfo().log("WARNING: Got non-namespaced item ID: " + itemId + " - may cause issues when recreating item");
        }

        return itemId;
    }

    public static int countItem(Player player, String itemId) {
        List<InventoryItem> items = getInventoryItems(player);
        int total = 0;
        for (InventoryItem item : items) {
            if (itemId.equals(item.itemId)) {
                total += item.quantity;
            }
        }
        return total;
    }

    public static boolean removeItemFromInventory(Player player, String itemId, int quantity) {
        List<InventoryItem> items = getInventoryItems(player);
        int remaining = quantity;

        for (InventoryItem item : items) {
            if (remaining <= 0) break;
            if (!itemId.equals(item.itemId)) continue;

            int toRemove = Math.min(remaining, item.quantity);

            if ("hotbar".equals(item.section)) {
                if (removeItemFromSlot(player, item.slot, itemId, toRemove)) {
                    remaining -= toRemove;
                }
            } else if ("backpack".equals(item.section)) {
                if (removeItemFromBackpackSlot(player, item.slot, itemId, toRemove)) {
                    remaining -= toRemove;
                }
            }
        }

        return remaining <= 0;
    }

    public static boolean removeItemFromBackpackSlot(Player player, int slot, String expectedItemId, int quantityToRemove) {
        try {
            Object inventory = invokeMethod(player, "getInventory");
            if (inventory == null) {
                return false;
            }

            Object backpack = invokeMethod(inventory, "getBackpack");
            if (backpack == null) {
                return false;
            }

            short slotShort = (short) slot;
            Object currentItem = invokeMethodWithArg(backpack, "getItemStack", short.class, slotShort);

            if (currentItem == null) {
                return false;
            }

            Boolean isEmpty = (Boolean) invokeMethod(currentItem, "isEmpty");
            if (isEmpty != null && isEmpty) {
                return false;
            }

            String itemId = getItemId(currentItem);
            if (!expectedItemId.equals(itemId)) {
                return false;
            }

            Integer currentQuantity = (Integer) invokeMethod(currentItem, "getQuantity");
            if (currentQuantity == null || currentQuantity < quantityToRemove) {
                return false;
            }

            int remaining = currentQuantity - quantityToRemove;

            if (remaining <= 0) {
                invokeMethodWithArg(backpack, "removeItemStackFromSlot", short.class, slotShort);
            } else {
                invokeMethodWith2Args(backpack, "removeItemStackFromSlot", short.class, slotShort, int.class, quantityToRemove);
            }

            invokeMethod(inventory, "markChanged");
            invokeMethod(player, "sendInventory");
            return true;
        } catch (Exception e) {
            LOG.atWarning().log("Failed to remove item from backpack: " + e.getMessage());
            return false;
        }
    }

    public static boolean addItemToInventory(Player player, String itemId, int quantity) {
        try {
            Object inventory = invokeMethod(player, "getInventory");
            if (inventory == null) {
                LOG.atWarning().log("addItemToInventory: Could not get inventory from player");
                return false;
            }

            List<String> idsToTry = new ArrayList<>();
            if (itemId.contains(":")) {

                idsToTry.add(itemId);
            } else {

                idsToTry.add(itemId);

                idsToTry.add("hytale:" + itemId);
            }

            for (String tryItemId : idsToTry) {
                LOG.atInfo().log("addItemToInventory: Trying to add " + quantity + "x " + tryItemId + " to inventory");
                Boolean result = tryAddItemWithId(inventory, player, tryItemId, quantity);
                if (result != null && result) {
                    LOG.atInfo().log("addItemToInventory: Successfully added item with ID: " + tryItemId);
                    return true;
                }
            }

            LOG.atWarning().log("addItemToInventory: Failed to add item with any ID variant");
            return false;
        } catch (Exception e) {
            LOG.atWarning().log("Failed to add item: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private static Boolean tryAddItemWithId(Object inventory, Player player, String itemId, int quantity) {
        try {

            Object combinedContainer = invokeMethod(inventory, "getCombinedHotbarFirst");
            if (combinedContainer != null) {

                Object itemStack = createItemStack(itemId, quantity);
                if (itemStack != null) {

                    Object transaction = findAndInvokeAddItemStack(combinedContainer, itemStack);
                    if (transaction != null) {

                        Boolean succeeded = (Boolean) invokeMethod(transaction, "succeeded");
                        LOG.atFine().log("tryAddItemWithId: getCombinedHotbarFirst().addItemStack transaction succeeded: " + succeeded);
                        if (succeeded != null && succeeded) {
                            invokeMethod(player, "sendInventory");
                            return true;
                        }
                    }
                } else {
                    LOG.atFine().log("tryAddItemWithId: Could not create ItemStack for " + itemId);
                }
            }

            Object hotbar = invokeMethod(inventory, "getHotbar");
            if (hotbar != null) {
                Object itemStack = createItemStack(itemId, quantity);
                if (itemStack != null) {
                    Object transaction = findAndInvokeAddItemStack(hotbar, itemStack);
                    if (transaction != null) {
                        Boolean succeeded = (Boolean) invokeMethod(transaction, "succeeded");
                        LOG.atFine().log("tryAddItemWithId: hotbar.addItemStack transaction succeeded: " + succeeded);
                        if (succeeded != null && succeeded) {
                            invokeMethod(inventory, "markChanged");
                            invokeMethod(player, "sendInventory");
                            return true;
                        }
                    }
                }
            }

            Object backpack = invokeMethod(inventory, "getBackpack");
            if (backpack != null) {
                Object itemStack = createItemStack(itemId, quantity);
                if (itemStack != null) {
                    Object transaction = findAndInvokeAddItemStack(backpack, itemStack);
                    if (transaction != null) {
                        Boolean succeeded = (Boolean) invokeMethod(transaction, "succeeded");
                        LOG.atFine().log("tryAddItemWithId: backpack.addItemStack transaction succeeded: " + succeeded);
                        if (succeeded != null && succeeded) {
                            invokeMethod(inventory, "markChanged");
                            invokeMethod(player, "sendInventory");
                            return true;
                        }
                    }
                }
            }

            return false;
        } catch (Exception e) {
            LOG.atFine().log("tryAddItemWithId failed for " + itemId + ": " + e.getMessage());
            return false;
        }
    }

    private static String normalizeItemId(String itemId) {
        if (itemId == null) return null;

        if (itemId.contains(":")) {
            return itemId;
        }

        return "hytale:" + itemId;
    }

    private static Object findAndInvokeAddItemStack(Object container, Object itemStack) {
        try {

            for (Method method : container.getClass().getMethods()) {
                if (method.getName().equals("addItemStack") && method.getParameterCount() == 1) {
                    Class<?> paramType = method.getParameterTypes()[0];

                    if (paramType.isInstance(itemStack)) {
                        LOG.atFine().log("Found addItemStack method with param type: " + paramType.getName());
                        return method.invoke(container, itemStack);
                    }
                }
            }
            LOG.atWarning().log("Could not find suitable addItemStack method for " + itemStack.getClass().getName());
        } catch (Exception e) {
            LOG.atWarning().log("Error invoking addItemStack: " + e.getMessage());
        }
        return null;
    }

    private static Object createItemStack(String itemId, int quantity) {
        try {

            Class<?> itemStackClass = Class.forName("com.hypixel.hytale.server.core.inventory.ItemStack");

            try {
                java.lang.reflect.Constructor<?> constructor = itemStackClass.getConstructor(String.class, int.class);
                return constructor.newInstance(itemId, quantity);
            } catch (NoSuchMethodException e) {
                LOG.atFine().log("ItemStack(String, int) constructor not found");
            }

            try {
                java.lang.reflect.Constructor<?> constructor = itemStackClass.getConstructor(String.class);
                Object stack = constructor.newInstance(itemId);

                invokeMethodWithArg(stack, "setQuantity", int.class, quantity);
                return stack;
            } catch (NoSuchMethodException e) {
                LOG.atFine().log("ItemStack(String) constructor not found");
            }

            LOG.atWarning().log("Could not find suitable ItemStack constructor. Available constructors:");
            for (java.lang.reflect.Constructor<?> c : itemStackClass.getConstructors()) {
                StringBuilder sb = new StringBuilder("  ItemStack(");
                Class<?>[] params = c.getParameterTypes();
                for (int i = 0; i < params.length; i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(params[i].getSimpleName());
                }
                sb.append(")");
                LOG.atWarning().log(sb.toString());
            }

        } catch (ClassNotFoundException e) {
            LOG.atWarning().log("ItemStack class not found: " + e.getMessage());
        } catch (Exception e) {
            LOG.atWarning().log("Error creating ItemStack: " + e.getMessage());
        }
        return null;
    }

    private static Object invokeMethod(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (NoSuchMethodException e) {
            LOG.atFine().log("Method not found: " + methodName);
            return null;
        } catch (Exception e) {
            LOG.atFine().log("Failed to invoke " + methodName + ": " + e.getMessage());
            return null;
        }
    }

    private static Object invokeMethodWithArg(Object target, String methodName, Class<?> argType, Object arg) {
        try {
            Method method = target.getClass().getMethod(methodName, argType);
            return method.invoke(target, arg);
        } catch (NoSuchMethodException e) {
            LOG.atFine().log("Method not found: " + methodName + "(" + argType.getSimpleName() + ")");
            return null;
        } catch (Exception e) {
            LOG.atFine().log("Failed to invoke " + methodName + ": " + e.getMessage());
            return null;
        }
    }

    private static Object invokeMethodWith2Args(Object target, String methodName,
                                                  Class<?> arg1Type, Object arg1,
                                                  Class<?> arg2Type, Object arg2) {
        try {
            Method method = target.getClass().getMethod(methodName, arg1Type, arg2Type);
            return method.invoke(target, arg1, arg2);
        } catch (NoSuchMethodException e) {
            LOG.atFine().log("Method not found: " + methodName);
            return null;
        } catch (Exception e) {
            LOG.atFine().log("Failed to invoke " + methodName + ": " + e.getMessage());
            return null;
        }
    }

    private static void invokeSetItemNull(Object inventory, int slot) {
        try {

            for (Method method : inventory.getClass().getMethods()) {
                if (method.getName().equals("setItem") && method.getParameterCount() == 2) {
                    Class<?>[] params = method.getParameterTypes();
                    if (params[0] == int.class || params[0] == Integer.class) {
                        method.invoke(inventory, slot, null);
                        return;
                    }
                }
            }
            LOG.atFine().log("No suitable setItem method found for clearing slot");
        } catch (Exception e) {
            LOG.atFine().log("Failed to clear item slot: " + e.getMessage());
        }
    }
}
