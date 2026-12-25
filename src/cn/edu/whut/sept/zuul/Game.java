package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 构建 World of Zuul 的房间地图，维护玩家位置并执行各项命令。
 * @author Michael Kölling and David J. Barnes
 */
public class Game {
    /** 读取并拆分玩家输入。 */
    private final Parser parser;
    /** 输出游戏说明、状态和错误提示。 */
    private final PrintStream output;
    /** 集中保存可调用的命令及其处理器。 */
    private final CommandWords commands = new CommandWords();
    /** 栈顶是最近一次成功移动之前的房间。 */
    private final Deque<Room> history = new ArrayDeque<>();
    /** 玩家当前所在的房间。 */
    private Room currentRoom;
    /** 本地存档和设置的数据库。 */
    private final GameStore store;
    /** 稳定编号与本次启动创建的房间之间的对应关系。 */
    private Map<String, Room> rooms;
    /** 进入房间或回退时是否自动显示物品。 */
    private boolean autoItems;

    /** 使用标准输入输出及随机数生成器启动新游戏。 */
    public Game() {
        this(new Scanner(System.in), System.out, new Random(), new GameStore(Path.of("zuul.db")));
    }

    /**
     * 初始化游戏，可提供固定输入或随机数生成器以重复验证游戏行为。
     * @param input 命令输入
     * @param output 游戏输出
     * @param random 选择传送目的地的随机数生成器
     * @param store 本地数据库
     */
    Game(Scanner input, PrintStream output, Random random, GameStore store) {
        this.output = output;
        this.store = store;
        parser = new Parser(input, output);
        createRooms(random);
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::printHelp);
        commands.register("look", this::look);
        commands.register("back", this::back);
        commands.register("save", this::save);
        commands.register("load", this::load);
        commands.register("autoitems", this::setAutoItems);
        try {
            autoItems = store.readAutoItems();
        } catch (SQLException failure) {
            databaseError(failure);
        }
    }

    /**
     * 保留原版地图，增加样例物品和行政办公室北面的传送室。
     * @param random 用于传送室的随机数生成器
     */
    private void createRooms(Random random) {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");
        Room portal = new TeleportRoom("in a teleport room", List.of(outside, theater, pub, lab), random);

        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);
        office.setExit("north", portal);

        lab.addItem(new Item("spare keyboard", 1.2));
        lab.addItem(new Item("network cable", 0.3));
        theater.addItem(new Item("lecture notes", 0.2));
        rooms = Map.of("outside", outside, "theater", theater, "pub", pub, "lab", lab, "office", office);
        currentRoom = outside;
    }

    /** 显示欢迎语并处理输入，直到执行退出命令或输入结束。 */
    public void play() {
        printWelcome();
        Command command;
        while ((command = parser.getCommand()) != null && !processCommand(command)) {
            // 读取和执行在循环条件中完成，退出后不读取剩余输入。
        }
        output.println("Thank you for playing.  Good bye.");
    }

    /** 显示欢迎提示和起点信息。 */
    private void printWelcome() {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("World of Zuul is a new, incredibly boring adventure game.");
        output.println("Type 'help' if you need help.");
        output.println();
        showRoom(autoItems);
    }

    /**
     * 查找并执行命令；空命令和未注册命令会得到同样的提示。
     * @param command 待读取的命令
     * @return 游戏需要退出时返回 true
     */
    boolean processCommand(Command command) {
        Predicate<Command> handler = commands.find(command.getCommandWord());
        if (handler == null) {
            output.println("I don't know what you mean...");
            return false;
        }
        return handler.test(command);
    }

    /**
     * 打印帮助及所有已注册的命令。
     * @param command 帮助命令
     * @return false，继续游戏
     */
    private boolean printHelp(Command command) {
        output.println("You are lost. You are alone. You wander");
        output.println("around at the university.");
        output.println();
        output.println("Your command words are:");
        output.println(commands.names());
        output.println("Use save, load, or autoitems on/off. Use autoitems to show the current setting.");
        return false;
    }

    /**
     * 沿给定方向移动；进入传送室和到达落点合计为一次移动。
     * @param command 第二个词给出出口方向
     * @return false，继续游戏
     */
    private boolean goRoom(Command command) {
        if (!command.hasSecondWord()) {
            output.println("Go where?");
            return false;
        }
        Room nextRoom = currentRoom.getExit(command.getSecondWord());
        if (nextRoom == null) {
            output.println("There is no door!");
            return false;
        }

        Room arrival = nextRoom.onEnter();
        // 只记录成功移动的出发点，传送室不会成为历史中的中转站。
        history.push(currentRoom);
        currentRoom = arrival;
        if (arrival != nextRoom) {
            output.println("The teleport room sends you somewhere else!");
        }
        showRoom(autoItems);
        return false;
    }

    /**
     * 查看当前位置、出口和物品，不改变游戏状态。
     * @param command 查看命令，不接受第二个词
     * @return false，继续游戏
     */
    private boolean look(Command command) {
        if (command.hasSecondWord()) {
            output.println("Look does not take an argument.");
            return false;
        }
        showRoom(true);
        return false;
    }

    /**
     * 显示房间描述，并按需要列出物品。
     * @param includeItems 是否显示物品
     */
    private void showRoom(boolean includeItems) {
        output.println(currentRoom.getLongDescription());
        if (!includeItems) {
            return;
        }
        List<Item> items = currentRoom.getItems();
        if (items.isEmpty()) {
            output.println("There are no items here.");
        } else {
            output.println("Items:");
            for (Item item : items) {
                output.println("- " + item.getDescription() + " (" + item.getWeightKg() + " kg)");
            }
        }
    }

    /**
     * 回到栈顶的历史房间；回退本身不重复记录或触发进入效果。
     * @param command 回退命令，不接受第二个词
     * @return false，继续游戏
     */
    private boolean back(Command command) {
        if (command.hasSecondWord()) {
            output.println("Back does not take an argument.");
        } else if (history.isEmpty()) {
            output.println("There is no previous room.");
        } else {
            currentRoom = history.pop();
            showRoom(autoItems);
        }
        return false;
    }

    /**
     * 保存当前位置和完整回退历史，覆盖原存档。
     * @param command 不带参数的存档命令
     * @return false，继续游戏
     */
    private boolean save(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: save");
            return false;
        }
        try {
            store.save(roomId(currentRoom), history.stream().map(this::roomId).collect(Collectors.toList()));
            output.println("Game saved.");
        } catch (SQLException failure) {
            databaseError(failure);
        }
        return false;
    }

    /**
     * 根据当前地图恢复存档；验证所有编号后才替换状态。
     * @param command 不带参数的读档命令
     * @return false，继续游戏
     */
    private boolean load(Command command) {
        if (command.hasSecondWord()) {
            output.println("Usage: load");
            return false;
        }
        try {
            GameStore.Snapshot saved = store.load().orElse(null);
            if (saved == null) {
                output.println("No saved game.");
            } else if (!rooms.containsKey(saved.roomId) || !rooms.keySet().containsAll(saved.history)) {
                output.println("Saved game refers to an unknown room.");
            } else {
                currentRoom = rooms.get(saved.roomId);
                history.clear();
                saved.history.forEach(id -> history.addLast(rooms.get(id)));
                output.println("Game loaded.");
                showRoom(autoItems);
            }
        } catch (SQLException failure) {
            databaseError(failure);
        }
        return false;
    }

    /**
     * 查询或持久化自动显示物品的开关；写入成功后才修改当前设置。
     * @param command 可选参数为 on 或 off
     * @return false，继续游戏
     */
    private boolean setAutoItems(Command command) {
        String value = command.getSecondWord();
        if (value != null) {
            if (!value.equals("on") && !value.equals("off")) {
                output.println("Usage: autoitems [on|off]");
                return false;
            }
            boolean enabled = value.equals("on");
            try {
                store.writeAutoItems(enabled);
                autoItems = enabled;
            } catch (SQLException failure) {
                databaseError(failure);
                return false;
            }
        }
        output.println("Auto items: " + (autoItems ? "on" : "off"));
        return false;
    }

    /**
     * 查找普通房间的固定编号。
     * @param room 当前位置或历史房间
     * @return 用于存档的房间编号
     */
    private String roomId(Room room) {
        return rooms.entrySet().stream().filter(entry -> entry.getValue() == room)
                .findFirst().orElseThrow().getKey();
    }

    /**
     * 告知玩家数据库操作失败，游戏仍可继续。
     * @param failure 数据库返回的异常
     */
    private void databaseError(SQLException failure) {
        output.println("Database operation failed: " + failure.getMessage());
    }

    /**
     * 处理退出请求。
     * @param command 退出命令
     * @return 无参数时返回 true，否则提示继续游戏
     */
    private boolean quit(Command command) {
        if (command.hasSecondWord()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
