package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.sql.DriverManager;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** 通过真实命令输入校验注册分派、状态变化和交互输出。 */
class GameTest {
    /** 每项测试使用独立的数据库。 */
    @TempDir
    Path databaseDirectory;
    /** 验证旧命令、未知命令和空输入的行为，并确认新命令出现在帮助中。 */
    @Test
    void dispatchesRegisteredCommandsAndPreservesOriginalBehavior() {
        String output = play("help\n\nxyz\ngo\ngo east\ngo up\nquit now\nquit\nlook", new Random(0));
        containsInOrder(output, "go  quit  help  look  back", "I don't know what you mean...",
                "I don't know what you mean...", "Go where?", "You are in a lecture theater.",
                "There is no door!", "Quit what?", "Thank you for playing.  Good bye.");
        assertFalse(output.contains("lecture notes"), "quit 之后不能继续执行 look");
    }

    /** 验证空房间、多物品及重复查看时的位置。 */
    @Test
    void lookShowsEmptyAndPopulatedRoomsWithoutMoving() {
        String output = play("look\ngo south\nlook extra\nlook\nlook\nback\nlook", new Random(0));
        containsInOrder(output, "There are no items here.", "You are in a computing lab.",
                "Look does not take an argument.", "You are in a computing lab.", "Exits:",
                "spare keyboard (1.2 kg)", "network cable (0.3 kg)",
                "You are in a computing lab.", "spare keyboard (1.2 kg)", "network cable (0.3 kg)",
                "You are outside the main entrance of the university.", "There are no items here.");
    }

    /** 验证单步和多步回退，失败移动及带参数的回退不会消耗历史。 */
    @Test
    void backRetracesSuccessfulMovesOnly() {
        String output = play("back\ngo south\ngo east\ngo up\nback now\nback\nback\nback", new Random(0));
        containsInOrder(output, "There is no previous room.", "You are in a computing lab.",
                "You are in the computing admin office.", "There is no door!",
                "Back does not take an argument.", "You are in a computing lab.",
                "You are outside the main entrance of the university.", "There is no previous room.");
    }

    /** 验证传送与回退的完整路线；固定种子使落点可重现。 */
    @Test
    void backAfterTeleportReturnsToTheDepartureRoom() {
        String output = play("go south\ngo east\ngo north\nlook\nback\nback\nback\nback", new Random(0));
        containsInOrder(output, "You are in the computing admin office.",
                "The teleport room sends you somewhere else!", "You are in the campus pub.",
                "You are in the campus pub.", "You are in the computing admin office.",
                "You are in a computing lab.", "You are outside the main entrance of the university.",
                "There is no previous room.");
    }

    /** 用指定抽签下标复现两次传送，再通过临时数据库验证跨会话回退。 */
    @Test
    void savesSecondTeleportLandingAndRestoresRouteWithoutDrawingAgain() {
        Random draws = new Random(0) {
            private int draw;

            @Override
            public int nextInt(int bound) {
                assertEquals(4, bound);
                assertTrue(draw < 2, "只有进入传送室时才抽签");
                return draw++ == 0 ? 0 : 3;
            }
        };
        containsInOrder(play("go south\ngo east\ngo north\nback\ngo north\nsave\nquit", draws),
                "The teleport room sends you somewhere else!", "outside the main entrance",
                "computing admin office", "The teleport room sends you somewhere else!",
                "computing lab", "Game saved.");
        String restored = play("load\nback\nback\nback\nback\nquit", new Random(0) {
            @Override
            public int nextInt(int bound) {
                throw new AssertionError("读档和回退不应重新抽签");
            }
        });
        containsInOrder(restored, "Game loaded.", "computing lab", "computing admin office",
                "computing lab", "outside the main entrance", "There is no previous room.");
    }

    /** 验证输入结束时正常退出。 */
    @Test
    void exitsAtEndOfInput() {
        assertTrue(play("", new Random(0)).contains("Thank you for playing.  Good bye."));
    }

    /** 验证跨实例存档、覆盖、设置和回退顺序。 */
    @Test
    void restoresLatestSaveAndIndependentSettingAcrossSessions() {
        containsInOrder(play("go west\nsave\nback\ngo south\ngo east\nsave\nautoitems on\nquit", new Random(0)),
                "Game saved.", "Game saved.", "Auto items: on");
        containsInOrder(play("autoitems\nload\nback\nback\nback\nautoitems off\nquit", new Random(0)),
                "Auto items: on", "Game loaded.", "computing admin office", "computing lab",
                "spare keyboard", "outside the main entrance", "There is no previous room.", "Auto items: off");
        String thirdSession = play("autoitems\nload\nback\nquit", new Random(0));
        containsInOrder(thirdSession, "Auto items: off", "Game loaded.", "computing admin office", "computing lab");
        assertFalse(thirdSession.contains("spare keyboard"));
    }

    /** 验证没有存档和存档引用未知房间时保留当前状态。 */
    @Test
    void missingOrIncompatibleSaveDoesNotReplacePosition() throws Exception {
        containsInOrder(play("load\nquit", new Random(0)), "No saved game.", "Good bye.");
        new GameStore(databaseDirectory.resolve("game.db")).save("lab", java.util.List.of("unknown"));
        containsInOrder(play("go west\nload\nlook\nback\nquit", new Random(0)),
                "campus pub", "Saved game refers to an unknown room.", "campus pub", "outside the main entrance");
    }

    /** 首次只查看设置和读档不会创建数据库。 */
    @Test
    void readOnlyCommandsDoNotCreateDatabase() {
        containsInOrder(play("autoitems\nload\nquit", new Random(0)), "Auto items: off", "No saved game.");
        assertTrue(Files.notExists(databaseDirectory.resolve("game.db")));
    }

    /** 无效存档、读档和设置参数应得到提示，且不创建数据库。 */
    @Test
    void invalidPersistenceCommandsLeaveDatabaseUntouched() {
        containsInOrder(play("save extra\nload extra\nautoitems maybe\nautoitems\nquit", new Random(0)),
                "Usage: save", "Usage: load", "Usage: autoitems [on|off]", "Auto items: off");
        assertTrue(Files.notExists(databaseDirectory.resolve("game.db")));
    }

    /** 用旧版 SQL 表直接生成样例，验证无需迁移，并保留重复访问的房间。 */
    @Test
    void restoresLegacyDatabaseWithRepeatedRooms() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + databaseDirectory.resolve("game.db"));
             var sql = db.createStatement()) {
            sql.executeUpdate("CREATE TABLE game_save (id INTEGER PRIMARY KEY, room_id TEXT, history TEXT)");
            sql.executeUpdate("INSERT INTO game_save VALUES (1, 'lab', 'outside,pub,outside')");
            sql.executeUpdate("CREATE TABLE user_settings (id INTEGER PRIMARY KEY, auto_items INTEGER)");
            sql.executeUpdate("INSERT INTO user_settings VALUES (1, 1)");
        }
        containsInOrder(play("autoitems\nload\nback\nback\nback\nback\nquit", new Random(0)),
                "Auto items: on", "Game loaded.", "computing lab", "spare keyboard", "outside the main entrance",
                "campus pub", "outside the main entrance", "There is no previous room.");
    }

    /**
     * 执行脚本化输入并返回终端文本。
     * @param input 每行一条命令
     * @param random 用于传送的随机数生成器
     * @return 捕获到的游戏输出
     */
    private String play(String input, Random random) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(input);
             PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new Game(scanner, output, random, new GameStore(databaseDirectory.resolve("game.db"))).play();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /**
     * 验证提示与房间名称按命令执行顺序出现。
     * @param output 游戏输出
     * @param fragments 依次应出现的片段
     */
    private static void containsInOrder(String output, String... fragments) {
        int position = 0;
        for (String fragment : fragments) {
            int found = output.indexOf(fragment, position);
            assertTrue(found >= 0, () -> "未找到预期输出：" + fragment + "\n" + output);
            position = found + fragment.length();
        }
    }
}
