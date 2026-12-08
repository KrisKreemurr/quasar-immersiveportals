package qouteall.imm_ptl.core.network;

import net.minecraft.world.entity.EntitySpawnReason;
import de.nick1st.imm_ptl.events.ClientPortalSpawnEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.commons.lang3.Validate;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.api.PortalAPI;
import qouteall.imm_ptl.core.portal.Portal;

import java.util.Objects;

import static qouteall.imm_ptl.core.network.ImmPtlNetworking.LOGGER;

public abstract class ImmPtlNetworkingClient {
    public static void handleSyncPacket(ImmPtlNetworking.PortalSyncPacket syncPacket) {
//      Helper.LOGGER.info("PortalSyncPacket handle {}", RenderStates.frameIndex);
        ResourceKey<Level> dimension = PortalAPI.clientIntToDimKey(syncPacket.dimensionId());
        ClientLevel world = ClientWorldLoader.getWorld(dimension);

        Entity existing = world.getEntity(syncPacket.id());

        if (existing instanceof Portal existingPortal) {
            // update existing portal (handles default animation)
            if (!Objects.equals(existingPortal.getUUID(), syncPacket.uuid())) {
                LOGGER.error("UUID mismatch when syncing portal {} {}", existingPortal, syncPacket.uuid());
                return;
            }

            if (existingPortal.getType() != syncPacket.entityType()) {
                LOGGER.error("Entity type mismatch when syncing portal {} {}", existingPortal, syncPacket.type());
                return;
            }

            existingPortal.acceptDataSync(new Vec3(syncPacket.x(), syncPacket.y(), syncPacket.z()), syncPacket.extraData());
        }
        else {
            // spawn new portal
            Entity entity = syncPacket.entityType().create(world, EntitySpawnReason.COMMAND);
            Validate.notNull(entity, "Entity type is null");

            if (!(entity instanceof Portal portal)) {
                LOGGER.error("Spawned entity is not a portal. {} {}", entity, syncPacket.type());
                return;
            }

            entity.setId(syncPacket.id());
            entity.setUUID(syncPacket.uuid());
            entity.syncPacketPositionCodec(syncPacket.x(), syncPacket.y(), syncPacket.z());
            entity.snapTo(syncPacket.x(), syncPacket.y(), syncPacket.z());

            portal.readPortalDataFromNbt(syncPacket.extraData());

            world.addEntity(entity);

            ClientWorldLoader.getWorld(portal.dimensionTo);
            NeoForge.EVENT_BUS.post(new ClientPortalSpawnEvent(portal));

            if (IPGlobal.clientPortalLoadDebug) {
                LOGGER.info("Portal loaded to client {}", portal);
            }
        }
    }

    /** Quasar MC: see {@link ImmPtlNetworking.ForceDimensionPacket}. */
    public static void handleForceDimension(ImmPtlNetworking.ForceDimensionPacket packet) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.client.player.LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim =
            qouteall.imm_ptl.core.api.PortalAPI.clientIntToDimKey(packet.dimensionId());
        if (dim == null || dim == player.level().dimension()) {
            return;
        }
        // the server already took the player off its vehicle (a Create carriage stays in its own world);
        // don't drag the client's copy of it across
        if (!packet.keepVehicle() && player.getVehicle() != null) {
            player.unRide();
        }
        qouteall.imm_ptl.core.teleportation.ClientTeleportationManager.forceTeleportPlayer(
            dim, new net.minecraft.world.phys.Vec3(packet.x(), packet.y(), packet.z())
        );
    }
}
