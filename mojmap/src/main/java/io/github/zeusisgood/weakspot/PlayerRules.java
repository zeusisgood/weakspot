package io.github.zeusisgood.weakspot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PlayerRules {

    private PlayerRules() {
    }

    /**
     * クリエイティブでも出す。アドベンチャーと観戦では出さない。
     * mayBuild は通信されずクライアントがゲームモードから決めるので、サーバーの Mod が変えても表示と受付が食い違わないよう、サーバーはゲームモードを見る。
     */
    public static boolean canUse(Player player) {
        if (player instanceof ServerPlayer server) {
            return !server.gameMode.getGameModeForPlayer().isBlockPlacingRestricted();
        }
        return player.getAbilities().mayBuild;
    }
}
