package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** 保存命令及其处理器，也为帮助信息提供命令列表。 */
final class CommandWords {
    /** 创建空命令表，等待游戏注册处理器。 */
    CommandWords() {}

    /** 按注册顺序保存命令，保证帮助列表顺序稳定。 */
    private final Map<String, Predicate<Command>> handlers = new LinkedHashMap<>();

    /**
     * 注册一个命令。处理器返回 true 表示结束游戏。
     * @param word 命令词
     * @param handler 执行命令的处理器
     */
    void register(String word, Predicate<Command> handler) {
        if (handlers.putIfAbsent(word, handler) != null) {
            throw new IllegalArgumentException("Duplicate command: " + word);
        }
    }

    /**
     * 查找已注册的处理器。
     * @param word 命令词，允许为空
     * @return 对应处理器；未注册时返回 null
     */
    Predicate<Command> find(String word) {
        return handlers.get(word);
    }

    /**
     * 集中生成帮助列表。
     * @return 按注册顺序排列的命令词
     */
    String names() {
        return String.join("  ", handlers.keySet());
    }
}
