package cn.edu.whut.sept.zuul;

/**
 * CommandWords类
 * 表示一个命令集操作器，保存游戏支持的命令词
 * 可用于判别命令词是否合法，可展示出游戏支持的所有命令词
 * */
public class CommandWords
{
    /** 游戏支持的命令词，按帮助信息中的显示顺序排列。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /**
     * 创建一个命令集操作器，暂时无参空方法
     * */
    public CommandWords()
    {
        // nothing to do at the moment...
    }

    /**
     * 判断某命令词是否被游戏支持，
     * @param aString 需要被判别的字符串
     * @return  命令词合法则返回true,否则返回false
     * */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            // 由已知的命令词调用 equals，输入为 null 时也能安全比较。
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /**
     * 在标准输出中，打印游戏支持的所有命令词
     * 打印格式为：命令词 命令词......
     * */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
