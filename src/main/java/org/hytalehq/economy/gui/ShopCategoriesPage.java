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

import java.util.List;
import java.util.UUID;

public class ShopCategoriesPage {

    private PageBuilder page;
    private UUID playerUuid;
    private String playerName;
    private List<ShopData.ShopCategory> categories;

    public ShopCategoriesPage() {
        this.categories = ShopDataManager.getInstance().getCategories();
    }

    private String buildHtml() {
        StringBuilder html = new StringBuilder();
        html.append("""
                <style>
                    .categories-container {
                        anchor-width: 720;
                        anchor-height: 580;
                    }
                    .categories-list {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                    }
                    .category-row {
                        layout-mode: Left;
                        anchor-height: 70;
                    }
                    .category-icon-area {
                        anchor-width: 70;
                        anchor-height: 70;
                    }
                    .category-icon {
                        anchor-width: 52;
                        anchor-height: 52;
                    }
                    .category-info {
                        layout-mode: TopScrolling;
                        flex-weight: 1;
                        padding-left: 8;
                    }
                    .category-name {
                        font-weight: bold;
                        font-size: 17;
                        anchor-height: 28;
                    }
                    .category-items-count {
                        color: #888888;
                        font-size: 13;
                    }
                    .category-actions {
                        layout-mode: Left;
                        anchor-width: 240;
                    }
                    .action-btn-small {
                        anchor-width: 55;
                        anchor-height: 42;
                    }
                    .category-spacer {
                        anchor-height: 6;
                    }
                    .footer-section {
                        layout-mode: Left;
                        anchor-height: 50;
                    }
                    .back-btn {
                        anchor-width: 100;
                    }
                    .spacer {
                        flex-weight: 1;
                    }
                    .add-btn {
                        anchor-width: 140;
                    }
                </style>
                <div class="page-overlay">
                    <div class="decorated-container categories-container" data-hyui-title="Shop Categories">
                        <div class="container-contents">

                            <!-- Categories List -->
                            <div class="categories-list">
                """);

        if (categories.isEmpty()) {
            html.append("""
                                <p style="color: #888888; text-align: center;">No categories yet. Create one!</p>
                    """);
        } else {
            for (int i = 0; i < categories.size(); i++) {
                ShopData.ShopCategory category = categories.get(i);
                html.append(buildCategoryRow(category, i));
                if (i < categories.size() - 1) {
                    html.append("<div class=\"category-spacer\"></div>\n");
                }
            }
        }

        html.append("""
                            </div>

                            <!-- Footer -->
                            <div class="footer-section">
                                <button id="btn-back">Back</button>
                                <div class="spacer"></div>
                                <button id="btn-add-category">Add Category</button>
                            </div>

                        </div>
                    </div>
                </div>
                """);

        return html.toString();
    }

    private String buildCategoryRow(ShopData.ShopCategory category, int index) {
        int itemCount = category.getItems() != null ? category.getItems().size() : 0;
        String iconItemId = category.getIconItemId() != null ? category.getIconItemId() : "Resource_Stone";

        return """
                <div class="category-row">
                    <div class="category-icon-area">
                        <span id="cat-icon-%d" class="category-icon" data-hyui-item-id="%s"></span>
                    </div>
                    <div class="category-info">
                        <p id="cat-name-%d" class="category-name">%s</p>
                        <p id="cat-count-%d" class="category-items-count">%d items</p>
                    </div>
                    <div class="category-actions">
                        <button id="cat-up-%d">Up</button>
                        <button id="cat-down-%d">Down</button>
                        <button id="cat-edit-%d">Edit</button>
                        <button id="cat-del-%d">Del</button>
                    </div>
                </div>
                """.formatted(
                index, iconItemId,
                index, escapeHtml(category.getName()),
                index, itemCount,
                index,
                index,
                index,
                index
        );
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    public void open(PlayerRef playerRef, Store<EntityStore> store, UUID playerUuid, String playerName, Player player) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;

        page = PageBuilder.pageForPlayer(playerRef)
                .withLifetime(CustomPageLifetime.CanDismiss)
                .fromHtml(buildHtml())
                .addEventListener("btn-back", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopAdminPage().open(playerRef, store, playerUuid, playerName, player);
                })
                .addEventListener("btn-add-category", CustomUIEventBindingType.Activating, (data, ctx) -> {
                    new ShopEditCategoryPage(null).open(playerRef, store, playerUuid, playerName, player);
                });

        for (int i = 0; i < categories.size(); i++) {
            final ShopData.ShopCategory category = categories.get(i);

            page = page.addEventListener("cat-up-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                if (ShopDataManager.getInstance().moveCategoryUp(category.getId())) {
                    this.categories = ShopDataManager.getInstance().getCategories();
                    open(playerRef, store, playerUuid, playerName, player);
                }
            });

            page = page.addEventListener("cat-down-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                if (ShopDataManager.getInstance().moveCategoryDown(category.getId())) {
                    this.categories = ShopDataManager.getInstance().getCategories();
                    open(playerRef, store, playerUuid, playerName, player);
                }
            });

            page = page.addEventListener("cat-edit-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                new ShopEditCategoryPage(category).open(playerRef, store, playerUuid, playerName, player);
            });

            page = page.addEventListener("cat-del-" + i, CustomUIEventBindingType.Activating, (data, ctx) -> {
                if (category.getItems() != null && !category.getItems().isEmpty()) {
                    playerRef.sendMessage(Message.raw("Cannot delete category with items. Remove all items first."));
                    return;
                }

                if (ShopDataManager.getInstance().deleteCategory(category.getId())) {
                    playerRef.sendMessage(Message.raw("Deleted category: " + category.getName()));
                    this.categories = ShopDataManager.getInstance().getCategories();
                    open(playerRef, store, playerUuid, playerName, player);
                } else {
                    playerRef.sendMessage(Message.raw("Failed to delete category."));
                }
            });
        }

        page.open(store);
    }
}
