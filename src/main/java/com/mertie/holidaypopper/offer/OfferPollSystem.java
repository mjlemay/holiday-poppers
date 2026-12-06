package com.mertie.holidaypopper.offer;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.InteractionChain;
import com.hypixel.hytale.server.core.entity.InteractionManager;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.modules.interaction.InteractionModule;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.mertie.holidaypopper.HolidayPopperPlugin;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Watches every player each tick. A player who is holding the use button on a popper is offering;
 * while offering they carry the components that show other players the pop prompt.
 */
public final class OfferPollSystem extends EntityTickingSystem<EntityStore> {
    private final OfferTracker tracker;
    private final Consumer<String> log;

    /**
     * @param tracker the shared offer state
     * @param log receives one line when an offer starts or ends
     */
    public OfferPollSystem(OfferTracker tracker, Consumer<String> log) {
        this.tracker = tracker;
        this.log = log;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(PlayerRef.getComponentType(), InteractionModule.get().getInteractionManagerComponent());
    }

    @Override
    public void tick(float deltaTime, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        InteractionManager manager =
            chunk.getComponent(index, InteractionModule.get().getInteractionManagerComponent());
        if (player == null || manager == null) {
            return;
        }
        Ref<EntityStore> reference = chunk.getReferenceTo(index);

        boolean holding = isHoldChainActive(manager) && isHoldingPopper(commandBuffer, reference);
        OfferTracker.Transition transition = tracker.observe(player.getUuid(), holding);
        if (transition != OfferTracker.Transition.NONE) {
            log.accept("offer " + (transition == OfferTracker.Transition.STARTED ? "started" : "ended")
                + ": " + player.getUsername());
        }

        boolean shouldShowPrompt = tracker.isOffering(player.getUuid());
        Interactions current = commandBuffer.getComponent(reference, Interactions.getComponentType());
        boolean showsPrompt = current != null
            && HolidayPopperPlugin.POP_HINT.equals(current.getInteractionHint());
        if (shouldShowPrompt && !showsPrompt) {
            Interactions interactions =
                new Interactions(Map.of(InteractionType.Use, HolidayPopperPlugin.POP_ROOT_INTERACTION));
            interactions.setInteractionHint(HolidayPopperPlugin.POP_HINT);
            commandBuffer.ensureComponent(reference, Interactable.getComponentType());
            commandBuffer.putComponent(reference, Interactions.getComponentType(), interactions);
        } else if (!shouldShowPrompt && showsPrompt) {
            commandBuffer.tryRemoveComponent(reference, Interactions.getComponentType());
            commandBuffer.tryRemoveComponent(reference, Interactable.getComponentType());
        }
    }

    public static void endOffer(Store<EntityStore> store, Ref<EntityStore> reference) {
        InteractionManager manager =
            store.getComponent(reference, InteractionModule.get().getInteractionManagerComponent());
        if (manager != null) {
            List<InteractionChain> offerChains = new ArrayList<>();
            for (InteractionChain chain : manager.getChains().values()) {
                if (isActiveOfferChain(chain)) {
                    offerChains.add(chain);
                }
            }
            for (InteractionChain chain : offerChains) {
                manager.cancelChains(chain);
            }
        }
        AnimationUtils.stopAnimation(reference, AnimationSlot.Action, true, store);
    }

    private static boolean isHoldChainActive(InteractionManager manager) {
        for (InteractionChain chain : manager.getChains().values()) {
            if (isActiveOfferChain(chain)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isActiveOfferChain(InteractionChain chain) {
        if (chain.getType() != InteractionType.Secondary
            || chain.getServerState() != InteractionState.NotFinished) {
            return false;
        }
        RootInteraction root = chain.getInitialRootInteraction();
        return root != null && HolidayPopperPlugin.OFFER_ROOT_INTERACTION.equals(root.getId());
    }

    private static boolean isHoldingPopper(CommandBuffer<EntityStore> commandBuffer, Ref<EntityStore> reference) {
        InventoryComponent.Hotbar hotbar =
            commandBuffer.getComponent(reference, InventoryComponent.Hotbar.getComponentType());
        if (hotbar == null) {
            return false;
        }
        ItemStack active = hotbar.getActiveItem();
        return active != null && !active.isEmpty() && HolidayPopperPlugin.isPopper(active.getItemId());
    }
}
