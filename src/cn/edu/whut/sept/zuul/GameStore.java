package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/** 使用本地 SQLite 数据库保存一个存档及独立的用户设置。 */
final class GameStore {
    /** 本地数据库的 JDBC 地址。 */
    private final String url;

    /**
     * 指定数据库文件；读写时按需创建表。
     * @param file 数据库文件路径
     */
    GameStore(Path file) {
        url = "jdbc:sqlite:" + file.toAbsolutePath();
    }

    /**
     * 覆盖单个存档槽，位置和历史在同一条 SQL 中写入。
     * @param roomId 当前房间的固定编号
     * @param history 从栈顶到栈底排列的房间编号
     * @throws SQLException 写入失败
     */
    void save(String roomId, List<String> history) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "INSERT INTO game_save VALUES (1, ?, ?) ON CONFLICT(id) DO UPDATE "
                        + "SET room_id = excluded.room_id, history = excluded.history")) {
            query.setString(1, roomId);
            // 房间编号只由程序定义，不包含逗号。
            query.setString(2, String.join(",", history));
            query.executeUpdate();
        }
    }

    /**
     * 读取存档；没有保存过时返回空列表。
     * @return 当前房间编号在首位，其后是从栈顶到栈底的历史编号
     * @throws SQLException 读取失败
     */
    List<String> load() throws SQLException {
        try (Connection db = open(); Statement query = db.createStatement();
             ResultSet rows = query.executeQuery("SELECT room_id, history FROM game_save WHERE id = 1")) {
            if (!rows.next()) {
                return List.of();
            }
            String roomId = rows.getString(1);
            String history = rows.getString(2);
            return history.isEmpty() ? List.of(roomId) : List.of((roomId + "," + history).split(",", -1));
        }
    }

    /**
     * 读取是否自动显示物品；没有保存设置时默认关闭。
     * @return 是否自动显示物品
     * @throws SQLException 读取失败
     */
    boolean readAutoItems() throws SQLException {
        try (Connection db = open(); Statement query = db.createStatement();
             ResultSet rows = query.executeQuery("SELECT auto_items FROM user_settings WHERE id = 1")) {
            return rows.next() && rows.getBoolean(1);
        }
    }

    /**
     * 立即保存物品显示设置，无需另存游戏。
     * @param enabled 是否自动显示物品
     * @throws SQLException 写入失败
     */
    void writeAutoItems(boolean enabled) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "INSERT INTO user_settings VALUES (1, ?) ON CONFLICT(id) DO UPDATE "
                        + "SET auto_items = excluded.auto_items")) {
            query.setBoolean(1, enabled);
            query.executeUpdate();
        }
    }

    /**
     * 打开数据库并确保表存在。初始化失败时释放连接。
     * @return 调用方负责关闭的数据库连接
     * @throws SQLException 打开或初始化失败
     */
    private Connection open() throws SQLException {
        Connection db = DriverManager.getConnection(url);
        try (Statement query = db.createStatement()) {
            query.executeUpdate("CREATE TABLE IF NOT EXISTS game_save ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1), room_id TEXT NOT NULL, history TEXT NOT NULL)");
            query.executeUpdate("CREATE TABLE IF NOT EXISTS user_settings ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1), auto_items INTEGER NOT NULL CHECK (auto_items IN (0, 1)))");
        } catch (SQLException failure) {
            try {
                db.close();
            } catch (SQLException closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
        return db;
    }
}
