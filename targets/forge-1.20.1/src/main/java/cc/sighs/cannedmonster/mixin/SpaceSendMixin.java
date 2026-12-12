package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.platform.SpacePlatform;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SpaceSendMixin {
    @Shadow
    public net.minecraft.server.level.ServerPlayer player;

    /**
     * The drop decision and the projection must both see the original packet, so the
     * connection call itself is redirected instead of translating the method argument.
     */
    @Redirect(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V"))
    private void cannedmonster$spaceSend(Connection connection, Packet<?> packet, PacketSendListener listener) {
        if (SpacePlatform.sendingRoom() || SpacePlatform.sendingEntities()) {
            connection.send(packet, listener);
            return;
        }
        boolean sound = packet instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket;
        boolean particle = packet instanceof net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
        if (SpacePlatform.dropChunkPacket(player, packet)) {
            if (sound || particle) SpacePlatform.countPacket(true, sound, particle);
            return;
        }
        if (sound || particle) SpacePlatform.countPacket(false, sound, particle);
        connection.send(SpacePlatform.translateOutbound(player, packet), listener);
    }
}
