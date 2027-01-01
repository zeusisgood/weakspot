package io.github.zeusisgood.weakspot.server;

import io.github.zeusisgood.weakspot.WeakSpotMod;
import io.github.zeusisgood.weakspot.common.MiningStats;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ワールドに保存し（dimensions/minecraft/overworld/data/weakspot/leaderboard.dat）、オフラインの人も名前と数で並べられるようにする。プレイヤーの累計（ServerStats）から、
 * ログイン・ログアウト・的当ての終わり・順位を見る直前に写す。
 */
@EventBusSubscriber(modid = WeakSpotMod.MODID)
public final class Leaderboard extends SavedData {

    private static final Logger LOGGER = LoggerFactory.getLogger(WeakSpotMod.MODID);

    private static final SavedDataType<Leaderboard> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(WeakSpotMod.MODID, "leaderboard"), Leaderboard::new,
            CompoundTag.CODEC.xmap(Leaderboard::load, board -> board.save(new CompoundTag())));

    public enum Category {
        MINING, COMBO, TARGET, TOTAL;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Category byKey(String key) {
            for (Category c : values()) {
                if (c.key().equalsIgnoreCase(key)) {
                    return c;
                }
            }
            return null;
        }
    }

    public static final class Entry {
        public final UUID id;
        public String name = "";
        final long[] values = new long[Category.values().length];

        Entry(UUID id) {
            this.id = id;
        }

        public long value(Category category) {
            return values[category.ordinal()];
        }
    }

    private final Map<UUID, Entry> entries = new HashMap<>();

    private Leaderboard() {
    }

    /** オーバーワールドの保存データから読む（なければ 1.21.1 までのファイル、それもなければ作る）。 */
    static Leaderboard get(MinecraftServer server) {
        SavedDataStorage storage = server.overworld().getDataStorage();
        Leaderboard board = storage.get(TYPE);
        if (board == null) {
            board = readLegacy(server);
            if (board == null) {
                return storage.computeIfAbsent(TYPE);
            }
            // set が dirty にするので、次の保存で新しい場所へ書く。古いファイルは残す（前の版に戻したときのため）
            storage.set(TYPE, board);
        }
        return board;
    }

    /**
     * 1.21.1 までの場所（ワールド直下の data/weakspot_leaderboard.dat）。バニラのワールドの変換（DimensionStorageFileFix）は
     * バニラのファイルしか動かさないので、ここに残っている。読めなければ null（起動は止めない）。
     */
    private static Leaderboard readLegacy(MinecraftServer server) {
        Path file = server.getWorldPath(LevelResource.DATA).resolve("weakspot_leaderboard.dat");
        if (!Files.exists(file)) {
            return null;
        }
        try {
            Leaderboard board = load(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data"));
            LOGGER.info("Loaded the leaderboard from the old file {}", file);
            return board;
        } catch (Exception e) {
            LOGGER.error("Could not read the old leaderboard {}", file, e);
            return null;
        }
    }

    static void update(ServerPlayer player) {
        Leaderboard board = get(player.level().getServer());
        Entry entry = board.entries.computeIfAbsent(player.getUUID(), Entry::new);
        MiningStats total = ServerStats.total(player);
        entry.name = player.getName().getString();
        entry.values[Category.MINING.ordinal()] = total.hits;
        entry.values[Category.COMBO.ordinal()] = total.maxStreak;
        entry.values[Category.TARGET.ordinal()] = total.targetBest;
        entry.values[Category.TOTAL.ordinal()] = total.totalHits();
        board.setDirty();
    }

    /** オンラインの全員を写してから並べる。0 の人は除き、同じ数は名前の順。 */
    static List<Entry> ranking(MinecraftServer server, Category category) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
        }
        List<Entry> list = new ArrayList<>();
        for (Entry entry : get(server).entries.values()) {
            if (entry.value(category) > 0) {
                list.add(entry);
            }
        }
        list.sort(Comparator.comparingLong((Entry e) -> -e.value(category)).thenComparing(e -> e.name));
        return list;
    }

    /** だれもいなければ 0。写す前に読む（的当ての「1 位を更新」の判定）。 */
    static long best(MinecraftServer server, Category category) {
        long best = 0;
        for (Entry entry : get(server).entries.values()) {
            best = Math.max(best, entry.value(category));
        }
        return best;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player);
        }
    }

    private static Leaderboard load(CompoundTag nbt) {
        Leaderboard board = new Leaderboard();
        ListTag list = nbt.getListOrEmpty("players");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            UUID id = tag.read("id", UUIDUtil.CODEC).orElse(null);
            if (id == null) {
                continue;
            }
            Entry entry = new Entry(id);
            entry.name = tag.getStringOr("name", "");
            for (Category c : Category.values()) {
                entry.values[c.ordinal()] = tag.getLongOr(c.key(), 0L);
            }
            board.entries.put(entry.id, entry);
        }
        return board;
    }

    private CompoundTag save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (Entry entry : entries.values()) {
            CompoundTag tag = new CompoundTag();
            tag.store("id", UUIDUtil.CODEC, entry.id);
            tag.putString("name", entry.name);
            for (Category c : Category.values()) {
                tag.putLong(c.key(), entry.value(c));
            }
            list.add(tag);
        }
        nbt.put("players", list);
        return nbt;
    }
}
