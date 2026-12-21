package com.viewrecorder.mixin;

import com.viewrecorder.client.RecordingController;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures at the very end of {@code GameRenderer.render}, when the world, the
 * first-person hand, the HUD and any open screen have all been drawn into the
 * main render target. The recorder itself decides whether the frame is wanted
 * (it is skipped while a GUI is open).
 *
 * <p>1.20.1's render method has a single return, so RETURN is unambiguous.</p>
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "render(FJZ)V", at = @At("RETURN"))
    private void viewrecorder$afterCompletedFrame(float partialTick, long nanoTime,
                                                  boolean renderLevel, CallbackInfo callback) {
        RecordingController.onFrameRendered();
    }
}
