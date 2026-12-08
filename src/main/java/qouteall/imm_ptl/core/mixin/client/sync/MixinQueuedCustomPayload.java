package qouteall.imm_ptl.core.mixin.client.sync;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.QueuedPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.network.PacketRedirectionClient;

/**
 * Quasar MC: in 26.x, NeoForge runs a mod packet's main-thread handler later, from the packet queue
 * (QueuedPacket.CustomPayload), not through Minecraft.execute, so MixinMinecraft_RedirectedPacket never saw it.
 * A mod packet meant for another world (such as NeoForge's extra spawn data for an entity, or Create's contraption
 * data) then ran against the player's own world: a Create train that spawned on the far side of a portal arrived
 * without its contraption and stayed invisible until a relog. Keep the redirected world with the queued task.
 */
@Mixin(QueuedPacket.CustomPayload.class)
public class MixinQueuedCustomPayload {
    @Shadow @Final @Mutable private Runnable task;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ip_keepRedirection(Runnable original, CallbackInfo ci) {
        ResourceKey<Level> dim = PacketRedirectionClient.clientTaskRedirection.get();
        if (dim == null || original == null) {
            return;
        }
        this.task = () -> ClientWorldLoader.withSwitchedWorldFailSoft(dim, original);
    }
}
