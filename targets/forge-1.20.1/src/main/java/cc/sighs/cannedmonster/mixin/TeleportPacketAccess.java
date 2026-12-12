package cc.sighs.cannedmonster.mixin;

import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundTeleportEntityPacket.class)
public interface TeleportPacketAccess {
    @Accessor("id")
    int cannedmonster$id();
}
