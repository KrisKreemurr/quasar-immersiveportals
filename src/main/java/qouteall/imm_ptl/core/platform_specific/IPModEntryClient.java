package qouteall.imm_ptl.core.platform_specific;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.IPMcHelper;
import qouteall.imm_ptl.core.IPModMainClient;
import qouteall.imm_ptl.core.compat.IPModInfoChecking;
import qouteall.imm_ptl.core.portal.BreakableMirror;
import qouteall.imm_ptl.core.portal.EndPortalEntity;
import qouteall.imm_ptl.core.portal.LoadingIndicatorEntity;
import qouteall.imm_ptl.core.portal.Mirror;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.global_portals.GlobalTrackedPortal;
import qouteall.imm_ptl.core.portal.global_portals.VerticalConnectingPortal;
import qouteall.imm_ptl.core.portal.global_portals.WorldWrappingPortal;
import qouteall.imm_ptl.core.portal.nether_portal.GeneralBreakablePortal;
import qouteall.imm_ptl.core.portal.nether_portal.NetherPortalEntity;
import qouteall.q_misc_util.Helper;
import qouteall.q_misc_util.my_util.MyTaskList;

import java.util.Arrays;

public class IPModEntryClient {
    


    // 26.4: entity renderers are a client registry, keyed by the entity type's id, filled through RegisterEvent
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void initPortalRenderers(net.neoforged.neoforge.registries.RegisterEvent event) {
        
        Arrays.stream(new EntityType<?>[]{
            Portal.ENTITY_TYPE,
            NetherPortalEntity.ENTITY_TYPE,
            EndPortalEntity.ENTITY_TYPE,
            Mirror.ENTITY_TYPE,
            BreakableMirror.ENTITY_TYPE,
            GlobalTrackedPortal.ENTITY_TYPE,
            WorldWrappingPortal.ENTITY_TYPE,
            VerticalConnectingPortal.ENTITY_TYPE,
            GeneralBreakablePortal.ENTITY_TYPE,
            LoadingIndicatorEntity.entityType
        }).forEach(
            entityType -> event.register(
                net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entityType),
                // Quasar MC: portal views are drawn by Quasar Meshelium; the entity itself draws nothing.
                // Each type needs its own provider object: the registry rejects a value registered twice,
                // and a method reference made in this loop would be one shared object.
                () -> new EntityRendererProvider() {
                    @Override
                    public net.minecraft.client.renderer.entity.EntityRenderer create(EntityRendererProvider.Context context) {
                        return new net.minecraft.client.renderer.entity.NoopRenderer(context);
                    }
                }
            )
        );
        
    }
    
    public void onInitializeClient(IEventBus modEventBus) {
        IPModMainClient.init();
        
        // Quasar MC: visible stand-in for portals until the real portal rendering is built
        qouteall.imm_ptl.core.render.quasar.PortalPlaceholderOutline.init();
        // Quasar MC: live portal views through Quasar Meshelium (falls back to the outline without it)
        qouteall.imm_ptl.core.render.quasar.PortalSettings.load();
        qouteall.imm_ptl.core.render.quasar.PortalViewRenderer.init();

        // Quasar MC: renderers are registered by IPModEntry; no Sodium/Iris in the pack.

        IPModInfoChecking.initClient();
    }
    
}
