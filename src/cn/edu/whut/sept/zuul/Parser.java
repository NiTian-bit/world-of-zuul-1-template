package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**本类是解析器类
 * 用scanner读取玩家的一行输入，并将它解析为游戏命令
 * 用{@link CommandWords}判断命令词的合法性
 * 还可以调用{@code showCommands()}方法,通过{@link CommandWords}展示所有命令
 */
public class Parser
{
    /**命令词合法性检验器*/
    private CommandWords commands;

    /** 从标准输入逐行读取玩家命令。 */
    private Scanner reader;

    /**初始化一个命令词检查器和一个输入读取器*/
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }
    /**
     * 显示输入提示符，读取一行输入，解析并存储前两个词
     * 第一个词是命令名，第二个词是可选参数，其余词忽略
     * @return  解析得到的命令：首词缺失或者不合法时命令词为{@code null}；
     * 没有第二个词时自动为{@code null}
     * */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        // 先读完整行，避免缺少第二个词时继续等待下一行。
        inputLine = reader.nextLine();

        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }
    /**
     * 将游戏支持的命令词打印到标准输出
     * */
    public void showCommands()
    {
        commands.showAll();
    }
}
