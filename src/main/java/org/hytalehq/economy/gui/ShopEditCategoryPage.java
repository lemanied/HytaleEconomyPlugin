package org.hytalehq.economy.gui;

import au.ellie.hyui.builders.PageBuilder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.hytalehq.economy.data.ShopData;
import org.hytalehq.economy.data.ShopDataManager;
import org.hytalehq.economy.util.InventoryHelper;

import java.util.UUID;

public class ShopEditCategoryPage {

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private final ShopData.ShopCategory existingCategory;
    private final boolean isCreateMode;
    private String currentIconItemId;

    public ShopEditCategoryPage(ShopData.ShopCategory existingCategory) {
        this.existingCategory = existingCategory;
        this.isCreateMode = (existingCategory == null);
        this.currentIconItemId = existingCategory != null ? existingCategory.getIconItemId() : "Resource_Stone";
    }

    private String buildHtml() {
        String title = isCreateMode ? "Create Category" : "Edit Category";
        String nameValue = isCreateMode ? "" : existingCategory.getName();
        String idValue = isCreateMode ? "" : existingCategory.getId();
        String buttonLabel = isCreateMode ? "Create" : "Save";

        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .edit-category-container {
                        anchor-width: 580;
                        anchor-height: 450;
                    }
                    .icon-section {
                        layout-mode: Left;
                        anchor-height: 100;
                    }
                    .icon-preview {
                        anchor-width: 100;
                    }
                    .icon-image {
                        anchor-width: 64;
                        anchor-height: 64;
                    }
                    .icon-controls {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .icon-label {
                        color: #aaaaaa;
                        font-size: 14;
                    }
                    .icon-id {
                        color: #888888;
                        font-size: 12;
                    }
                    .form-section {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .form-row {
                        layout-mode: Left;
                        anchor-height: 55;
                    }
                    .form-label {
                        anchor-width: 120;
                        color: #aaaaaa;
                        font-size: 12;
                    }
                    .form-input {
                        flex-weight: 1;
                    }
                    .form-spacer {
                        anchor-height: 8;
                    }
                    .id-hint {
                        color: #666666;
                        font-size: 10;
                        text-align: center;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .cancel-btn {
                        anchor-width: 100;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .save-btn {
                        anchor-width: 120;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container edit-category-container" data-hyui-title=\"""");
        html.append(title);
        html.append("""
                ">
                        <div class="container-contents">

                            <!-- Icon Section -->
                            <div class="icon-section">
                                <div class="icon-preview">
                                    <span class="icon-image" data-hyui-item-id=\"""");
        html.append(currentIconItemId);
        html.append("""
                \"></span>
                                </div>
                                <div class="icon-controls">
                                    <p class="icon-label">Category Icon</p>
                                    <p class="icon-id">""");
        html.append(currentIconItemId);
        html.append("""
                </p>
                                    <button id="btn-set-icon">Set from Held Item</button>
                                </div>
                            </div>

                            <!-- Form Section -->
                            <div class="form-section">
                                <!-- Category Name -->
                                <div class="form-row">
                                    <p class="form-label">Category Name:</p>
                                    <input id="input-name" type="text" class="form-input" value=\"""");
        html.append(nameValue);
        html.append("""
                " placeholder="Enter category name">
                                </div>
                                <div class="form-spacer"></div>
                """);

        if (isCreateMode) {
            html.append("""
                                <!-- Category ID -->
                                <div class="form-row">
                                    <p class="form-label">Category ID:</p>
                                    <input id="input-id" type="text" class="form-input" value="" placeholder="unique_id">
                                </div>
                                <p class="id-hint">ID must be unique, lowercase, no spaces (e.g., "weapons", "rare_items")</p>
                    """);
        } else {
            html.append("""
                                <p class="id-hint">Category ID: """);
            html.append(idValue);
            html.append("""
                </p>
                    """);
        }

        html.append("""
                            </div>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-cancel">Cancel</button>
                                <div class="spacer"></div>
                                <button id="btn-save">""");
        html.append(buttonLabel);
        html.append("""
                </button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-cancel", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopCategoriesPage().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-set-icon", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    InventoryHelper.HeldItemResult heldItem = InventoryHelper.getHeldItem(player);
                    if (heldItem == null) {
                        playerRef.sendMessage(Message.raw("Hold an item to use as the category icon."));
                        return;
                    }

                    this.currentIconItemId = heldItem.itemId;
                    playerRef.sendMessage(Message.raw("Icon set to: " + heldItem.itemId));
                    open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-save", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    String name = ctx.getValue("input-name", String.class).orElse("").trim();

                    if (name.isEmpty()) {
                        playerRef.sendMessage(Message.raw("Category name cannot be empty."));
                        return;
                    }

                    if (isCreateMode) {
                        String id = ctx.getValue("input-id", String.class).orElse("").trim().toLowerCase().replace(" ", "_");

                        if (id.isEmpty()) {
                            playerRef.sendMessage(Message.raw("Category ID cannot be empty."));
                            return;
                        }

                        if (!id.matches("[a-z0-9_]+")) {
                            playerRef.sendMessage(Message.raw("ID can only contain lowercase letters, numbers, and underscores."));
                            return;
                        }

                        if (ShopDataManager.getInstance().getCategory(id) != null) {
                            playerRef.sendMessage(Message.raw("A category with this ID already exists."));
                            return;
                        }

                        ShopData.ShopCategory newCategory = ShopDataManager.getInstance().createCategory(id, name, currentIconItemId);
                        if (newCategory != null) {
                            playerRef.sendMessage(Message.raw("Created category: " + name));
                            new ShopCategoriesPage().open(playerRef, store, playerUuid, playerName, player);
                        } else {
                            playerRef.sendMessage(Message.raw("Failed to create category."));
                        }
                    } else {

                        if (ShopDataManager.getInstance().updateCategory(existingCategory.getId(), name, currentIconItemId)) {
                            playerRef.sendMessage(Message.raw("Updated category: " + name));
                            new ShopCategoriesPage().open(playerRef, store, playerUuid, playerName, player);
                        } else {
                            playerRef.sendMessage(Message.raw("Failed to update category."));
                        }
                    }
                });

        page.open(store);
    }
}
