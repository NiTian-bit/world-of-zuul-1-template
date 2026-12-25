package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 验证房间的物品集合。 */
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
    }

    /** 验证非法描述和重量不会进入物品模型。 */
    @Test
    void rejectsInvalidItems() {
        assertThrows(IllegalArgumentException.class, () -> new Item(" ", 1));
        assertThrows(IllegalArgumentException.class, () -> new Item("cable", -1));
        assertThrows(IllegalArgumentException.class, () -> new Item("cable", Double.NaN));
    }

}
