package com.example.spearswap.mixin;

import com.example.spearswap.SpearSwapClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {

    /**
     * Подменяем overlay-координаты при отрисовке предмета в руке на полностью белую
     * "вспышку" (как при ударе моба, только белая), пока включён режим свапа.
     */
    @ModifyArg(
            method = "renderItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            ),
            index = 3,
            require = 0
    )
    private int spearswap$whiteOverlay(int overlay) {
        if (SpearSwapClient.isWhite()) {
            return OverlayTexture.pack(OverlayTexture.u(1.0F), OverlayTexture.v(false));
        }
        return overlay;
    }
}
