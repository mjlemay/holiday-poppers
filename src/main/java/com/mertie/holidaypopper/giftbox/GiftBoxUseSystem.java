package com.mertie.holidaypopper.giftbox;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.mertie.holidaypopper.HolidayPopperPlugin;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Gives a popper of a random color to a player who presses the use key on a gift box, with a per-player cooldown. */
public final class GiftBoxUseSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {
    private final CooldownTracker cooldowns;
    private final Random random;

    /**
     * @param cooldowns the shared per-player cooldown
     * @param random picks which popper color a player gets
     */
    public GiftBoxUseSystem(CooldownTracker cooldowns, Random random) {
        super(UseBlockEvent.Pre.class);
        this.cooldowns = cooldowns;
        this.random = random;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull UseBlockEvent.Pre event) {
        if (event.getInteractionType() != InteractionType.Use) {
            return;
        }
        BlockType blockType = event.getBlockType();
        if (blockType == null || !HolidayPopperPlugin.GIFT_BOX_ID.equals(blockType.getId())) {
            return;
        }
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        if (player == null) {
            return;
        }
        UUID playerId = player.getUuid();
        if (!cooldowns.tryUse(playerId)) {
            long seconds = (cooldowns.remainingMillis(playerId) + 999) / 1000;
            player.sendMessage(Message.raw("The gift box needs " + seconds + " more "
                + (seconds == 1 ? "second" : "seconds") + "."));
            return;
        }
        Ref<EntityStore> reference = chunk.getReferenceTo(index);
        World world = store.getExternalData().getWorld();
        // Inventory changes run as their own step on the world thread, outside the system handler.
        world.execute(() -> {
            if (!reference.isValid()) {
                cooldowns.forget(playerId);
                return;
            }
            List<String> colors = HolidayPopperPlugin.POPPER_ITEM_IDS;
            String popperItemId = colors.get(random.nextInt(colors.size()));
            ItemStackTransaction transaction = Player.giveItem(
                new ItemStack(popperItemId, 1), reference, reference.getStore());
            ItemStack remainder = transaction.getRemainder();
            if (remainder != null && !remainder.isEmpty()) {
                // Nothing was given, so the player should not have to wait.
                cooldowns.forget(playerId);
                player.sendMessage(Message.raw("Your inventory is full."));
            }
        });
    }
}
