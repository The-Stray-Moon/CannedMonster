package cc.sighs.cannedmonster.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Persists the virtual-space ledger in the overworld data storage. */
public final class SpaceStore {
    private static final String NAME = "cannedmonster_virtual_spaces";

    private SpaceStore() {}

    public static CompoundTag read(MinecraftServer server) {
        CompoundTag result = new CompoundTag();
        result.put("Spaces", data(server).tag().copy());
        return result;
    }

    public static void write(MinecraftServer server, CompoundTag tag) {
        SpaceData data = data(server);
        data.tag = tag.getList("Spaces", Tag.TAG_COMPOUND).copy();
        data.setDirty();
    }

    public static void saveNow(MinecraftServer server) {
        server.overworld().getDataStorage().save();
    }

    private static SpaceData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SpaceData::load, SpaceData::new, NAME);
    }

    public static final class SpaceData extends SavedData {
        private ListTag tag = new ListTag();

        private SpaceData() {}

        private ListTag tag() {
            return tag;
        }

        private static SpaceData load(CompoundTag tag) {
            SpaceData data = new SpaceData();
            data.tag = tag.getList("Spaces", Tag.TAG_COMPOUND).copy();
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.put("Spaces", this.tag.copy());
            return tag;
        }
    }
}
