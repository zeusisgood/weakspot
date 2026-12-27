package io.github.zeusisgood.weakspot.resources;

import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * 生き物をキーにした表は MapMaker().weakKeys()（同じオブジェクトかで比べる）。WeakHashMap は Entity.equals（entity id）で
 * 比べるので、シングルプレイでクライアントとサーバーのプレイヤーが同じエントリを共有してしまう。
 */
public class EntityMapsTest {

    @Test
    public void mainSourcesHaveNoWeakHashMap() {
        List<Path> bad = new ArrayList<>();
        for (Path source : ResourceFiles.mainSources()) {
            if (ResourceFiles.read(source.toString()).contains("WeakHashMap")) {
                bad.add(source);
            }
        }
        assertTrue("use new MapMaker().weakKeys().makeMap() instead of WeakHashMap: " + bad, bad.isEmpty());
    }
}
