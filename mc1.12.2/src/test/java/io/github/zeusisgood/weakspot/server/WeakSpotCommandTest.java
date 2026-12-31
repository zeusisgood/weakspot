package io.github.zeusisgood.weakspot.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.Proxy;
import java.util.Collections;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import org.junit.Test;

/** top 以外は OP だけ。checkPermission がだれにでも許すので、execute の判定が唯一の壁。 */
public class WeakSpotCommandTest {

    private static ICommandSender nonAdmin() {
        return (ICommandSender) Proxy.newProxyInstance(
                WeakSpotCommandTest.class.getClassLoader(),
                new Class<?>[] {ICommandSender.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getName":
                            return "guest";
                        case "canUseCommand":
                            return false;
                        default:
                            return null;
                    }
                });
    }

    @Test
    public void adminSubcommandsAreRefusedForNonAdmin() {
        WeakSpotCommand command = new WeakSpotCommand();
        for (String[] args : new String[][] {{"reload"}, {"reset", "x"}, {"stats", "x"}}) {
            try {
                command.execute(null, nonAdmin(), args);
                fail(args[0]);
            } catch (CommandException e) {
                assertEquals("commands.generic.permission", e.getMessage());
            }
        }
    }

    @Test
    public void usageShowsOnlyEveryoneCommandsForNonAdmin() {
        assertEquals("weakspot.command.usage.everyone", new WeakSpotCommand().getUsage(nonAdmin()));
    }

    @Test
    public void tabCompletionOffersOnlyTopForNonAdmin() {
        assertEquals(Collections.singletonList("top"),
                new WeakSpotCommand().getTabCompletions(null, nonAdmin(), new String[] {""}, null));
    }
}
