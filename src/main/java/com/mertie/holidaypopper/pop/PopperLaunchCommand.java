package com.mertie.holidaypopper.pop;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

// test command for launching the player as if hit by a holiday popper
public class PopperLaunchCommand extends AbstractCommand {
    private final PopLauncher launcher;

    public PopperLaunchCommand(PopLauncher launcher) {
        super("popperlaunch", "Launch yourself the way a holiday popper would");
        this.launcher = launcher;
    }

    @Override
    protected CompletableFuture<Void> execute(@Nonnull CommandContext context) {
        if (!context.isPlayer()) {
            context.sendMessage(Message.raw("Run this in game as a player."));
            return CompletableFuture.completedFuture(null);
        }
        PlayerRef player = context.senderAs(PlayerRef.class);
        Universe universe = Universe.get();
        World world = player == null || universe == null ? null : universe.getWorld(player.getWorldUuid());
        if (world == null) {
            context.sendMessage(Message.raw("Your world is not loaded."));
            return CompletableFuture.completedFuture(null);
        }
        world.execute(() -> {
            Ref<EntityStore> reference = player.getReference();
            if (reference == null || !reference.isValid()) {
                return;
            }
            Store<EntityStore> store = reference.getStore();
            TransformComponent transform = store.getComponent(reference, TransformComponent.getComponentType());
            if (transform == null) {
                return;
            }
            Vector3d position = new Vector3d(transform.getPosition());
            launcher.launch(store, reference, player.getUuid(), position, position);
            launcher.playEffects(store, position);
        });
        return CompletableFuture.completedFuture(null);
    }
}
