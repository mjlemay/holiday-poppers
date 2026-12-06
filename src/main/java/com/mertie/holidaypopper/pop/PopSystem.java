package com.mertie.holidaypopper.pop;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.event.events.ecs.UseEntityEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.mertie.holidaypopper.HolidayPopperPlugin;
import com.mertie.holidaypopper.offer.OfferTracker;
import org.joml.Vector3d;
import com.mertie.holidaypopper.offer.OfferPollSystem;

import javax.annotation.Nonnull;
import java.util.Random;
import java.util.function.Consumer;

// handles the use key pressed on a player who is holding out a popper.
public final class PopSystem extends EntityEventSystem<EntityStore, UseEntityEvent.Pre> {
    private final OfferTracker tracker;
    private final PopLauncher launcher;
    private final Random random;
    private final Consumer<String> log;

    public PopSystem(OfferTracker tracker, PopLauncher launcher, Random random, Consumer<String> log) {
        super(UseEntityEvent.Pre.class);
        this.tracker = tracker;
        this.launcher = launcher;
        this.random = random;
        this.log = log;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull UseEntityEvent.Pre event) {
        if (event.getInteractionType() != InteractionType.Use) {
            return;
        }
        PlayerRef poppingPlayer = chunk.getComponent(index, PlayerRef.getComponentType());
        Ref<EntityStore> poppingReference = chunk.getReferenceTo(index);
        Ref<EntityStore> offeringReference = event.getTargetEntity();
        if (poppingPlayer == null || offeringReference == null || !offeringReference.isValid()) {
            return;
        }
        PlayerRef offeringPlayer = store.getComponent(offeringReference, PlayerRef.getComponentType());
        if (offeringPlayer == null || offeringPlayer.getUuid().equals(poppingPlayer.getUuid())) {
            return;
        }
        if (!tracker.isOffering(offeringPlayer.getUuid())) {
            return;
        }
        InventoryComponent.Hotbar hotbar =
            store.getComponent(offeringReference, InventoryComponent.Hotbar.getComponentType());
        ItemStack active = hotbar == null ? null : hotbar.getActiveItem();
        if (active == null || active.isEmpty() || !HolidayPopperPlugin.isPopper(active.getItemId())) {
            return;
        }
        TransformComponent offeringTransform =
            store.getComponent(offeringReference, TransformComponent.getComponentType());
        TransformComponent poppingTransform =
            store.getComponent(poppingReference, TransformComponent.getComponentType());
        if (offeringTransform == null || poppingTransform == null) {
            return;
        }
        // End the offer before anything else, so a second press in the same tick cannot pop twice.
        if (!tracker.consume(offeringPlayer.getUuid())) {
            return;
        }
        hotbar.getInventory().removeItemStackFromSlot((short) hotbar.getActiveSlot(), 1);

        Vector3d offeringPosition = new Vector3d(offeringTransform.getPosition());
        Vector3d poppingPosition = new Vector3d(poppingTransform.getPosition());
        boolean launchOffering = PopOutcome.pick(random) == PopOutcome.Launched.OFFERING_PLAYER;
        PlayerRef launchedPlayer = launchOffering ? offeringPlayer : poppingPlayer;
        Ref<EntityStore> launchedReference = launchOffering ? offeringReference : poppingReference;
        Vector3d launchedPosition = launchOffering ? offeringPosition : poppingPosition;
        Vector3d otherPosition = launchOffering ? poppingPosition : offeringPosition;
        log.accept("pop: " + poppingPlayer.getUsername() + " popped " + offeringPlayer.getUsername()
            + ", launched " + launchedPlayer.getUsername());

        // Adding the knockback component changes the entity's shape, which is not allowed inside
        // a system handler, so the launch runs as its own step on the world thread.
        World world = store.getExternalData().getWorld();
        world.execute(() -> {
            // Drop the offering player's arm now; otherwise it stays out for as long as they keep
            // the use button down, even though this offer is already spent.
            if (offeringReference.isValid()) {
                OfferPollSystem.endOffer(offeringReference.getStore(), offeringReference);
            }
            Store<EntityStore> liveStore = launchedReference.isValid() ? launchedReference.getStore() : null;
            if (liveStore == null) {
                return;
            }
            launcher.launch(liveStore, launchedReference, launchedPlayer.getUuid(), launchedPosition, otherPosition);
            launcher.playEffects(liveStore, offeringPosition);
        });
    }
}
