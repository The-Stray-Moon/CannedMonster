package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.space.SpaceClientView;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Real chunk and biome packets are decoded into the real chunk cache. Decoding loops
 * over the chunk's section array, so it must see the real dimension height even while
 * the client view reports its own profile. Only the room reads use the view height.
 */
@Mixin(ClientPacketListener.class)
public abstract class SpaceClientChunkDataMixin {
    @Inject(method = "handleLevelChunkWithLight", at = @At("HEAD"))
    private void cannedmonster$realChunkHead(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        SpaceClientView.pushRealHeight();
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void cannedmonster$realChunkReturn(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        SpaceClientView.popRealHeight();
    }

    @Inject(method = "handleChunksBiomes", at = @At("HEAD"))
    private void cannedmonster$realBiomesHead(ClientboundChunksBiomesPacket packet, CallbackInfo ci) {
        SpaceClientView.pushRealHeight();
    }

    @Inject(method = "handleChunksBiomes", at = @At("RETURN"))
    private void cannedmonster$realBiomesReturn(ClientboundChunksBiomesPacket packet, CallbackInfo ci) {
        SpaceClientView.popRealHeight();
    }
}
