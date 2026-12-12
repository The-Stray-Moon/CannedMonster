package cc.sighs.cannedmonster.platform;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Persists the virtual-space ledger in the overworld data storage. */
public final class SpaceStore {
    private static final String NAME = "cannedmonster_virtual_spaces";
    private static final Codec<SpaceData> CODEC = CompoundTag.CODEC.xmap(SpaceData::load, SpaceData::saveTag);
    private static final SavedDataType<SpaceData> TYPE =
            new SavedDataType<>(Identifier.fromNamespaceAndPath("cannedmonster", NAME), SpaceData::new, CODEC);

    private SpaceStore() {}

    public static CompoundTag read(MinecraftServer server) {
        CompoundTag result = new CompoundTag();
        result.put("Spaces", data(server).tag().copy());
        return result;
    }

    public static void write(MinecraftServer server, CompoundTag tag) {
        SpaceData data = data(server);
        data.tag = tag.getList("Spaces").orElseGet(ListTag::new).copy();
        data.setDirty();
    }

    public static void saveNow(MinecraftServer server) {
        server.overworld().getDataStorage().saveAndJoin();
    }

    private static SpaceData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static final class SpaceData extends SavedData {
        private ListTag tag = new ListTag();

        private SpaceData() {}

        private ListTag tag() {
            return tag;
        }

        private static SpaceData load(CompoundTag tag) {
            SpaceData data = new SpaceData();
            data.tag = tag.getList("Spaces").orElseGet(ListTag::new).copy();
            return data;
        }

        private CompoundTag saveTag() {
            CompoundTag tag = new CompoundTag();
            tag.put("Spaces", this.tag.copy());
            return tag;
        }
    }
}
