package cc.sighs.cannedmonster.platform;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/**
 * Activates/deactivates the client-side space view for one session. The room itself
 * is derived from the common {@link cc.sighs.cannedmonster.space.RoomGeometry} on the
 * client, so the payload only carries the session identity and the switch.
 */
public record SpaceRoomPayload(UUID session, long generation, boolean active) {
    public static void write(FriendlyByteBuf buffer, SpaceRoomPayload packet) {
        buffer.writeUUID(packet.session);
        buffer.writeLong(packet.generation);
        buffer.writeBoolean(packet.active);
    }

    public static SpaceRoomPayload read(FriendlyByteBuf buffer) {
        return new SpaceRoomPayload(buffer.readUUID(), buffer.readLong(), buffer.readBoolean());
    }
}
