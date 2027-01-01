package io.github.zeusisgood.weakspot;

import io.github.zeusisgood.weakspot.config.SyncedSettings;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

/**
 * 右クリックで何もしないアイテム（ツルハシ・斧・剣・棒・インゴットなど）を持っていても、手が空いているとみなす。
 * 何もしないかは、アイテムのクラス（Item より下の親を含む）が右クリックの処理を上書きしていないかで、自動で見分ける
 * （Mod のアイテムにも効く）。クライアントとサーバーで同じ判定を使う。
 * 26.3 のバニラで確かめた: Item.use / useOn そのものが部品で動く（食べ物・飲み物、防具の付け替え、盾、槍、
 * 斧・シャベル・クワのブロックの変換）ので、クラスを上書きしていないアイテムも部品で見分ける（usesComponent）。
 */
public final class HeldItems {

    /** 26.3 は動いているときも Mojang の名前。onItemUseFirst は NeoForge が足したもの。 */
    private static final Set<String> RIGHT_CLICK_METHODS = new HashSet<>(Arrays.asList(
            "useOn", "use", "interactLivingEntity", "onItemUseFirst"));

    private static final Map<Class<?>, Boolean> DOES_NOTHING = new ConcurrentHashMap<>();

    private HeldItems() {
    }

    /** ブロック（成長・収穫・機械）の弱点の判定。 */
    public static boolean isFree(ItemStack stack, SyncedSettings settings) {
        if (stack.isEmpty()) {
            return true;
        }
        if (!settings.heldItemsCountAsEmptyHand) {
            return false;
        }
        Item item = stack.getItem();
        if (item instanceof BlockItem || usesComponent(stack)
                || settings.heldItemExcludes.contains(BuiltInRegistries.ITEM.getKey(item).toString())) {
            return false;
        }
        return DOES_NOTHING.computeIfAbsent(item.getClass(), HeldItems::doesNothing);
    }

    /** Item.use / useOn が部品で何かする（26.3 の Item.use・useOn と同じ条件）。 */
    static boolean usesComponent(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return stack.has(DataComponents.CONSUMABLE) || equippable != null && equippable.swappable()
                || stack.has(DataComponents.BLOCKS_ATTACKS) || stack.has(DataComponents.KINETIC_WEAPON)
                || stack.has(DataComponents.BLOCK_TRANSFORMER);
    }

    /** isFree に加えて、その動物が反応するアイテム（餌など）を外す。 */
    public static boolean isFreeFor(ItemStack stack, Entity entity, SyncedSettings settings) {
        if (stack.isEmpty()) {
            return true;
        }
        if (!isFree(stack, settings)) {
            return false;
        }
        if (entity instanceof Animal animal && animal.isFood(stack)) {
            return false;
        }
        if (entity instanceof Wolf && stack.is(Items.BONE)) {
            return false;
        }
        if (entity instanceof MushroomCow && stack.is(Items.BOWL)) {
            return false;
        }
        return !(entity instanceof AbstractHorse && (stack.is(Items.WHEAT) || stack.is(Items.SUGAR)));
    }

    /** Item より下の親を含む。 */
    static boolean doesNothing(Class<?> type) {
        try {
            for (Class<?> c = type; c != null && c != Item.class; c = c.getSuperclass()) {
                for (Method method : c.getDeclaredMethods()) {
                    if (RIGHT_CLICK_METHODS.contains(method.getName())) {
                        return false;
                    }
                }
            }
            return true;
        } catch (LinkageError | SecurityException e) {
            // 読めないクラス（反対側にしかないクラスを使っているなど）は、何かするものとして扱う
            return false;
        }
    }
}
