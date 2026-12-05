package com.mertie.holidaypopper.pop;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

// watches for fall damage and cancels it if the player is protected by FallProtection
public final class FallDamageGuard extends DamageEventSystem {
    private static final String FALL_CAUSE_ID = "Fall";

    private final FallProtection fallProtection;

    public FallDamageGuard(FallProtection fallProtection) {
        this.fallProtection = fallProtection;
    }

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull Damage damage) {
        int fallCauseIndex = DamageCause.getAssetMap().getIndex(FALL_CAUSE_ID);
        if (fallCauseIndex < 0 || damage.getDamageCauseIndex() != fallCauseIndex) {
            return;
        }
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        if (player != null && fallProtection.isProtected(player.getUuid())) {
            damage.setCancelled(true);
        }
    }
}