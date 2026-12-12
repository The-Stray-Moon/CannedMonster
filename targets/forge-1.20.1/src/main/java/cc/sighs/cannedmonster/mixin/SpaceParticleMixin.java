package cc.sighs.cannedmonster.mixin;

import cc.sighs.cannedmonster.space.SpaceDomain;
import cc.sighs.cannedmonster.space.SpaceManager;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * The vanilla particle range check uses blockPosition(), which is projected to the
 * external anchor for space entities, so room particles would never reach an inside
 * player. Re-deliver them with the real room position; the send path then projects
 * the packet into the client room.
 */
@Mixin(ServerLevel.class)
public abstract class SpaceParticleMixin {
    @Shadow
    @Final
    List<ServerPlayer> players;

    @Inject(method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I", at = @At("RETURN"))
    private <T extends ParticleOptions> void cannedmonster$particles(T particle, double x, double y, double z, int count,
                                                                    double xDist, double yDist, double zDist, double speed,
                                                                    CallbackInfoReturnable<Integer> cir) {
        if (SpaceManager.spaceCount() == 0) return;
        ClientboundLevelParticlesPacket packet = null;
        for (ServerPlayer player : players) {
            SpaceManager.Space space = SpaceManager.spaceForPlayer(player);
            if (space == null || !space.internal().contains(x, y, z)) continue;
            if (player.blockPosition().closerToCenterThan(new Vec3(x, y, z), 32.0)) continue;
            Vec3 real = SpaceDomain.raw(player::position);
            if (real.distanceToSqr(x, y, z) > 1024.0) continue;
            if (packet == null) {
                packet = new ClientboundLevelParticlesPacket(particle, false, x, y, z,
                        (float) xDist, (float) yDist, (float) zDist, (float) speed, count);
            }
            player.connection.send(packet);
        }
    }
}
