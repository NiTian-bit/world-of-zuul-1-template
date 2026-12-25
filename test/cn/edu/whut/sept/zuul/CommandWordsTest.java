package cn.edu.whut.sept.zuul;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 验证命令注册扩展点及重复注册的处理规则。 */
class CommandWordsTest {
    /** 注册的新命令同时出现在帮助列表，且可以通过命令词执行。 */
    @Test
    void registeredCommandIsListedAndDispatchable() {
        CommandWords commands = new CommandWords();
        commands.register("help", command -> false);
        commands.register("inspect", Command::hasSecondWord);
        assertEquals("help  inspect", commands.names());
        assertTrue(commands.find("inspect").test(new Command("inspect", "room")));
        assertFalse(commands.find("inspect").test(new Command("inspect", null)));
        assertNull(commands.find("unknown"));
    }

    /** 重复注册应报错，且不能覆盖原处理器。 */
    @Test
    void duplicateRegistrationPreservesOriginalHandler() {
        CommandWords commands = new CommandWords();
        Predicate<Command> original = command -> true;
        commands.register("quit", original);
        assertThrows(IllegalArgumentException.class, () -> commands.register("quit", command -> false));
        assertSame(original, commands.find("quit"));
    }
}
