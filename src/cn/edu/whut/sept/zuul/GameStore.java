package cn.edu.whut.sept.zuul;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/** 使用本地 SQLite 数据库保存一个存档及独立的用户设置。 */
final class GameStore {
    /** 本地数据库文件路径。 */
    private final Path file;

    /**
     * 指定数据库文件；首次写入时按需创建表。
     * @param file 数据库文件路径
     */
    GameStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    /**
     * 覆盖单个存档槽，位置和历史在同一条 SQL 中写入。
     * @param roomId 当前房间的固定编号
     * @param history 从栈顶到栈底排列的房间编号
     * @throws SQLException 写入失败
     */
    void save(String roomId, List<String> history) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "INSERT INTO game_save (id, room_id, history) VALUES (1, ?, ?) ON CONFLICT(id) DO UPDATE "
                        + "SET room_id = excluded.room_id, history = excluded.history")) {
            query.setString(1, roomId);
            // 房间编号只由程序定义，不包含逗号。
            query.setString(2, String.join(",", history));
            query.executeUpdate();
        }
    }

    /**
     * 以只读方式读取存档；从未保存时不创建数据库。
     * @return 有存档时返回位置和历史，无存档时返回空值
     * @throws SQLException 读取失败
     */
    Optional<Snapshot> load() throws SQLException {
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try (Connection db = openReadOnly()) {
            if (!hasTable(db, "game_save")) {
                return Optional.empty();
            }
            try (Statement query = db.createStatement(); ResultSet rows = query.executeQuery(
                    "SELECT room_id, history FROM game_save WHERE id = 1")) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                String history = rows.getString("history");
                return Optional.of(new Snapshot(rows.getString("room_id"),
                        history.isEmpty() ? List.of() : List.of(history.split(",", -1))));
            }
        }
    }

    /**
     * 读取是否自动显示物品；没有保存设置时默认关闭。
     * @return 是否自动显示物品
     * @throws SQLException 读取失败
     */
    boolean readAutoItems() throws SQLException {
        if (Files.notExists(file)) {
            return false;
        }
        try (Connection db = openReadOnly()) {
            if (!hasTable(db, "user_settings")) {
                return false;
            }
            try (Statement query = db.createStatement(); ResultSet rows = query.executeQuery(
                    "SELECT auto_items FROM user_settings WHERE id = 1")) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    /**
     * 立即保存物品显示设置，无需另存游戏。
     * @param enabled 是否自动显示物品
     * @throws SQLException 写入失败
     */
    void writeAutoItems(boolean enabled) throws SQLException {
        try (Connection db = open(); PreparedStatement query = db.prepareStatement(
                "INSERT INTO user_settings (id, auto_items) VALUES (1, ?) ON CONFLICT(id) DO UPDATE "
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
        Connection db = DriverManager.getConnection("jdbc:sqlite:" + file.toUri().toASCIIString());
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

    /**
     * 打开现有数据库，只允许读取。
     * @return 调用方负责关闭的连接
     * @throws SQLException 无法打开数据库
     */
    private Connection openReadOnly() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.toUri().toASCIIString() + "?mode=ro");
    }

    /**
     * 检查已有数据库是否含有预期的表，不修改数据库。
     * @param db 已打开的连接
     * @param table 要查找的表名
     * @return 表是否存在
     * @throws SQLException 无法读取表结构
     */
    private boolean hasTable(Connection db, String table) throws SQLException {
        try (PreparedStatement query = db.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            query.setString(1, table);
            try (ResultSet rows = query.executeQuery()) {
                return rows.next();
            }
        }
    }

    /** 为恢复操作分别保存当前位置和回退历史。 */
    static final class Snapshot {
        /** 当前房间编号。 */
        final String roomId;
        /** 从栈顶到栈底的房间编号。 */
        final List<String> history;

        /**
         * 创建不可修改的存档快照。
         * @param roomId 当前房间编号
         * @param history 从栈顶到栈底的历史编号
         */
        private Snapshot(String roomId, List<String> history) {
            this.roomId = roomId;
            this.history = List.copyOf(history);
        }
    }
}
