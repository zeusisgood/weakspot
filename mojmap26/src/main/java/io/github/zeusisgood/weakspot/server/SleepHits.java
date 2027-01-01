// base: ff192acbe062925b5c072626e1e1923a9b19ebd2c32756a29a76cd9c51380562
package io.github.zeusisgood.weakspot.server;

import io.github.zeusisgood.weakspot.common.HitKind;
import io.github.zeusisgood.weakspot.common.SleepTime;
import io.github.zeusisgood.weakspot.config.WeakSpotConfig;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.gamerules.GameRules;

/** 時刻はワールドの全員で共通なので、ほかのプレイヤーの時間も進む。時計の値だけで、作物などは早く動かない。 */
public final class SleepHits {

    private SleepHits() {
    }

    public static void onHit(ServerPlayer player, int streak) {
        ServerLevel world = player.level();
        Optional<Holder<WorldClock>> clock = world.dimensionType().defaultClock();
        if (!HitGate.allowed(player, HitKind.SLEEP)
                || !player.isSleeping() || !world.getGameRules().get(GameRules.ADVANCE_TIME) || clock.isEmpty()
                || !SleepTime.isNight(world.getDefaultClockTime()) || !HitGate.ready(player, HitKind.SLEEP)) {
            return;
        }
        // setTotalTicks が全員に時刻を送る（空の明るさがすぐに変わる）
        world.getServer().clockManager().setTotalTicks(clock.get(),
                SleepTime.advance(world.getDefaultClockTime(), WeakSpotConfig.server.sleep.sleepHitTicks));
        HitGate.accept(player, HitKind.SLEEP, player.getSleepingPos().orElse(player.blockPosition()), streak);
    }
}
