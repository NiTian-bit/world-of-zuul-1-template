package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/** 将一行玩家输入拆成命令词和可选参数。命令是否受支持由注册表决定。 */
public class Parser {
    /** 逐行读取玩家命令。 */
    private final Scanner reader;
    /** 显示输入提示符。 */
    private final PrintStream output;

    /** 使用标准输入和标准输出创建解析器。 */
    public Parser() {
        this(new Scanner(System.in), System.out);
    }

    /**
     * 使用给定的输入和输出创建解析器，不关闭调用方提供的资源。
     * @param reader 玩家输入
     * @param output 提示符输出
     */
    Parser(Scanner reader, PrintStream output) {
        this.reader = reader;
        this.output = output;
    }

    /**
     * 读取一行，仅保留前两个词；空行生成没有命令词的对象。
     * @return 解析后的命令；输入结束时返回 null
     */
    public Command getCommand() {
        output.print("> ");
        if (!reader.hasNextLine()) {
            return null;
        }
        // 逐行解析，缺少参数时不会读到下一条命令。
        try (Scanner tokenizer = new Scanner(reader.nextLine())) {
            String word = tokenizer.hasNext() ? tokenizer.next() : null;
            String argument = tokenizer.hasNext() ? tokenizer.next() : null;
            return new Command(word, argument);
        }
    }
}
