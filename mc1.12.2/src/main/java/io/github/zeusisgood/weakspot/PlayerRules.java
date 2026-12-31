package io.github.zeusisgood.weakspot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

public final class PlayerRules {

    private PlayerRules() {
    }

    /**
     * クリエイティブでも出す。アドベンチャーと観戦では出さない。
     * allowEdit は通信されずクライアントがゲームモードから決めるので、サーバーの Mod が変えても表示と受付が食い違わないよう、サーバーはゲームモードを見る。
     */
    public static boolean canUse(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            return !((EntityPlayerMP) player).interactionManager.getGameType().isAdventure();
        }
        return player.capabilities.allowEdit;
    }
}
