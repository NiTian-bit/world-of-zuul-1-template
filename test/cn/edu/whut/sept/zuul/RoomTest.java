package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 验证房间的物品集合与传送规则。 */
class RoomTest {
    /** 验证相同描述的物品可以共存，读取列表不会暴露房间内部集合。 */
    @Test
    void keepsAllItemsWithoutExposingRoomInventory() {
        Room room = new Room("test room");
        assertTrue(room.getItems().isEmpty());
        Item first = new Item("cable", 0.3);
        Item second = new Item("cable", 0.4);
        room.addItem(first);
        List<Item> snapshot = room.getItems();
        room.addItem(second);
        assertEquals(List.of(first), snapshot);
        assertEquals(List.of(first, second), room.getItems());
        assertThrows(UnsupportedOperationException.class, () -> room.getItems().clear());
        assertSame(room, room.onEnter());
    }

    /** 验证非法描述和重量不会进入物品模型。 */
    @Test
    void rejectsInvalidItems() {
        assertThrows(IllegalArgumentException.class, () -> new Item(" ", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item("cable", -1));
        assertThrows(IllegalArgumentException.class, () -> new Item("cable", Double.NaN));
    }

    /** 验证每次进入都重新选择，且落点来自构造时提供的候选。 */
    @Test
    void teleportSelectsAgainOnEveryEntry() {
        Room first = new Room("first destination");
        Room second = new Room("second destination");
        List<Room> candidates = new ArrayList<>(List.of(first, second));
        TeleportRoom portal = new TeleportRoom("portal", candidates, new Random(0) {
            private int draws;

            /**
             * 依次返回两个不同的有效位置。
             * @param bound 候选数量
             * @return 本次选择的候选下标
             */
            @Override
            public int nextInt(int bound) {
                assertEquals(2, bound);
                return draws++;
            }
        });
        candidates.clear();
        assertSame(first, portal.onEnter());
        assertSame(second, portal.onEnter());
    }

    /** 验证传送室既不能没有候选，也不能把另一个传送室作为落点。 */
    @Test
    void teleportRequiresOrdinaryDestinations() {
        Random random = new Random(0);
        assertThrows(IllegalArgumentException.class, () -> new TeleportRoom("empty", List.of(), random));
        Room portal = new TeleportRoom("portal", List.of(new Room("destination")), random);
        assertThrows(IllegalArgumentException.class, () -> new TeleportRoom("chain", List.of(portal), random));
    }

    /** 重复配置同一房间时应报错，避免该房间获得额外抽签机会。 */
    @Test
    void teleportRejectsDuplicateDestinations() {
        Room destination = new Room("destination");
        assertThrows(IllegalArgumentException.class,
                () -> new TeleportRoom("portal", List.of(destination, destination), new Random(0)));
    }
}
