package nl.requios.effortlessbuilding.mixin.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import nl.requios.effortlessbuilding.render.RenderHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    // Submit after vanilla features are collected and before the renderer consumes the queue.
    @Inject(method = "submitFeatures", at = @At("RETURN"))
    private void effortlessbuilding$submitPreviews(LevelRenderState levelRenderState, SubmitNodeCollector collector,
                                                   boolean renderOutline, CallbackInfo ci) {
        var camera = levelRenderState.cameraRenderState.pos;
        RenderHandler.onRenderLevel(new PoseStack(), collector, camera.x, camera.y, camera.z);
    }
}
