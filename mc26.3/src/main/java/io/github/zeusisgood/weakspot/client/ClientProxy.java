package io.github.zeusisgood.weakspot.client;

import io.github.zeusisgood.weakspot.CommonProxy;
import io.github.zeusisgood.weakspot.WeakSpotMod;
import io.github.zeusisgood.weakspot.common.HitKind;
import io.github.zeusisgood.weakspot.common.MiningStats;
import io.github.zeusisgood.weakspot.config.SyncedSettings;
import io.github.zeusisgood.weakspot.network.MarkerMessage.MarkerData;
import io.github.zeusisgood.weakspot.network.TargetMessage;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** パケットのハンドラーはメインのスレッドで呼ばれる。execute は同じスレッドならその場で動くので、1.12.2 と形を揃えているだけ。 */
public class ClientProxy extends CommonProxy {

    /** 操作設定の見出しは key.category.weakspot.main。 */
    static final KeyMapping.Category KEYS = new KeyMapping.Category(Identifier.fromNamespaceAndPath(WeakSpotMod.MODID, "main"));

    @Override
    public void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(RegisterRenderPipelinesEvent.class, Draw::registerPipelines);
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(KEYS);
            StatsKeyHandler.register(event);
            ToggleKeyHandler.register(event);
        });
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class,
                event -> BugCommand.register(event.getDispatcher()));
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> WeakSpotGuiFactory.createConfigGui(parent));
    }

    @Override
    public void onOtherPlayerHit(BlockPos pos, int streak, boolean miss) {
        Minecraft.getInstance().execute(() -> {
            if (miss) {
                HitSounds.playOtherMiss(pos);
            } else {
                HitSounds.playOther(pos, streak);
            }
        });
    }

    @Override
    public SyncedSettings clientSettings() {
        return ClientSettings.get();
    }

    @Override
    public void onSettingsReceived(SyncedSettings settings) {
        Minecraft.getInstance().execute(() -> ClientSettings.receive(settings));
    }

    @Override
    public void onStatsReceived(MiningStats session, MiningStats total, List<String> topNames, List<Long> topScores) {
        Minecraft.getInstance().execute(() -> {
            TargetRecords.receive(total.targetBest, total.targetRounds, topNames, topScores);
            StatsScreen.receive(session, total);
        });
    }

    @Override
    public void onOtherMarker(int playerEntityId, MarkerData marker) {
        Minecraft.getInstance().execute(() -> OtherMarkers.receive(playerEntityId, marker));
    }

    @Override
    public void onAnimalState(int entityId, int mask, float[] progress) {
        Minecraft.getInstance().execute(() -> AnimalStates.receive(entityId, mask, progress));
    }

    @Override
    public void onOtherCombo(int entityId, int count) {
        Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && entityId == mc.player.getId()) {
                // 自分の ID はサーバーの数での直し
                OwnHits.correctStreak(count);
                return;
            }
            OtherCombos.receive(entityId, count);
        });
    }

    @Override
    public void onMachineState(BlockPos pos, float progress, float fuel) {
        Minecraft.getInstance().execute(
                () -> MachineBars.receive(pos, progress, fuel, ClientWeakSpotHandler.clientTick));
    }

    @Override
    public void onFishingState(boolean waiting, float progress) {
        Minecraft.getInstance().execute(() -> FishingSpot.receive(waiting, progress));
    }

    @Override
    public boolean animalWeakSpotActive(int entityId) {
        return AnimalStates.isActive(entityId);
    }

    @Override
    public boolean isKindEnabled(HitKind kind) {
        return KindSwitches.isEnabled(kind);
    }

    @Override
    public void onMilestone(int type, int kindId, long milestone) {
        Minecraft.getInstance().execute(() -> MilestoneEffects.show(type, kindId, milestone));
    }

    @Override
    public void onTarget(TargetMessage message) {
        Minecraft.getInstance().execute(() -> TargetPlay.receive(message));
    }

    @Override
    public void onOtherTarget(int entityId, int hits) {
        Minecraft.getInstance().execute(() -> OtherCombos.receiveTarget(entityId, hits));
    }
}
