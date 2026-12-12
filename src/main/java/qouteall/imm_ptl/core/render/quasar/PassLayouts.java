package qouteall.imm_ptl.core.render.quasar;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.4: every render pass names a {@link RenderPassLayout} (attachment formats and subpasses), and pipelines
 * compile against one of its subpasses. The portal passes are all one subpass, so the layout follows from the
 * textures drawn into: colour, then any depth. One per set of formats.
 */
public final class PassLayouts {
    private static final Map<List<GpuFormat>, RenderPassLayout> LAYOUTS = new ConcurrentHashMap<>();

    private PassLayouts() {}

    public static RenderPassLayout of(GpuTextureView color, @Nullable GpuTextureView depth) {
        GpuFormat c = color.texture().getFormat();
        List<GpuFormat> key = depth == null ? List.of(c) : List.of(c, depth.texture().getFormat());
        return LAYOUTS.computeIfAbsent(key, k -> k.size() == 1
            ? RenderPassLayout.simple("Portal " + k, k.get(0))
            : RenderPassLayout.simple("Portal " + k, k.get(0), k.get(1)));
    }
}
