package cn.edu.whut.sept.zuul;

/**
 * World of Zuul 游戏的启动入口。
 */
public class Main {
    /** 启动逻辑由静态方法提供，无需创建实例。 */
    private Main() {}

    /**
     * 创建游戏对象并启动游戏循环。
     *
     * @param args 命令行参数，当前版本不使用
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}
