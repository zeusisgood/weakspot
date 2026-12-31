package io.github.zeusisgood.weakspot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.GameType;

public final class PlayerRules {

    private PlayerRules() {
    }

    /**
     * クリエイティブでも出す。アドベンチャーと観戦では出さない。
     * allowEdit は通信されずクライアントがゲームモードから決めるので、サーバーの Mod が変えても表示と受付が食い違わないよう、サーバーはゲームモードを見る。
     */
    public static boolean canUse(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            GameType mode = ((EntityPlayerMP) player).interactionManager.getGameType();
            return mode != GameType.ADVENTURE && mode != GameType.SPECTATOR;
        }
        return player.capabilities.allowEdit;
    }
}
