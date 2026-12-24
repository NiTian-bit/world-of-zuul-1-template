package cn.edu.whut.sept.zuul;
/**
 * Command命令类
 * 表示一条解析后的游戏命令，保存命令词和可选的第二个词
 *
 * */
public class Command
{
    /** 解析出的命令词；未识别时为 null。 */
    private String commandWord;
    /** 输入中的第二个词；未提供时为 null。 */
    private String secondWord;
    /**
     * 创建一个解析后的命令对象，保存解析器传入的命令词和可选的第二个词
     * @param firstWord 命令词
     * @param secondWord 可选的第二个词
     * */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }
    /**
     * 获取命令词
     * @return 命令词；没有就返回null
     * */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 获取可选的第二个词
     * @return 第二个词，没有就返回null
     * */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断解析器是否没有识别出有效命令
     * @return 命令词为null时返回true,否则返回false
     * */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 判断是否有第二个词
     * @return  第二个词存在返回true,否则返回false
     * */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
