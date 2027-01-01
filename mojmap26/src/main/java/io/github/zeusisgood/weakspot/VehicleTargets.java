// base: 507240b718b7fb87a2a91d0930ba0ff3c42b3509dd18c4e25496fa794d06abe3
package io.github.zeusisgood.weakspot;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.minecart.Minecart;

/** 馬系・豚は視線の向きに進むので、弱点は照準の真上か真下だけ。 */
public final class VehicleTargets {

    public enum Kind {
        /** 馬系とラクダ（鞍つきで、自分が操っている）、豚・ストライダー（棒で操っている）。 */
        STEERED,
        /** トロッコ（人が乗るもの）、ボート（チェスト付き・いかだを含む。自分が操っている）。 */
        FREE
    }

    private VehicleTargets() {
    }

    /** 対象でなければ null。 */
    public static Kind kind(Player player) {
        Entity vehicle = player.getVehicle();
        if (vehicle instanceof AbstractHorse horse && !(vehicle instanceof Llama)) {
            return horse.isSaddled() && horse.getControllingPassenger() == player ? Kind.STEERED : null;
        }
        if (vehicle instanceof Pig || vehicle instanceof Strider) {
            return vehicle.getControllingPassenger() == player ? Kind.STEERED : null;
        }
        if (vehicle instanceof Minecart) {
            return Kind.FREE;
        }
        if (vehicle instanceof Boat) {
            return vehicle.getControllingPassenger() == player ? Kind.FREE : null;
        }
        return null;
    }

    /** 騎射・食事でも使う。 */
    public static boolean isSteeredByLook(Player player) {
        return kind(player) == Kind.STEERED;
    }
}
