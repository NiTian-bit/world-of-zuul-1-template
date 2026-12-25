package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.HashMap;

/**
 *房间类
 * 表示游戏地图中的一个房间，保存各方向通往的房间，并保存本房间的描述和物品
 * */
public class Room
{
    /** 创建房间时传入的简短描述。 */
    private final String description;
    /** 出口表：键是方向，值是该方向通往的房间。 */
    private final HashMap<String, Room> exits;
    /** 按放入顺序保存房间里的物品。 */
    private final List<Item> items = new ArrayList<>();
    /**
     * 创建一个带有指定描述的房间，新房间没有出口
     *
     * @param description 房间的简短描述
     * */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
    }

    /**
     * 设置每个方向出口通往的房间
     * 如果该方向已经有出口通往的房间，则替换原来的目标房间
     * 这是单向设置，并不会在目标房间对象中自动添加返回的出口
     * @param direction 从当前房间出发的方向，比如east
     * @param neighbor 沿该方向到达的房间
     * */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 获取创建房间时保存的简短描述
     * @return 创建房间时保存的房间描述，不包含出口信息
     * */
    public String getShortDescription()
    {
        return description;
    }
    /**
     * 获取对房间的完整描述，包含出口信息
     * @return 房间的完整描述，第一行是当前房间的描述，第二行列出出口方向
     * */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }
    /**
     * 将房间设有出口的方向拼成一行文字
     * @return 以Exits: 开头的出口列表；没有出口时只返回Exits：
     * */
    private String getExitString()
    {
        String returnString = "Exits:";
        // 出口列表只展示方向，不展示目标房间。
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }
    /**
     * 获取某方向上的目标房间
     * @param  direction 要查询的出口方向，比如east
     * @return 该方向上的出口房间；该方向上没有出口房间时返回null
     * */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }

    /**
     * 放入一件物品。房间没有物品数量上限。
     * @param item 要放入的物品
     */
    public void addItem(Item item) {
        items.add(Objects.requireNonNull(item));
    }

    /**
     * 获取按放入顺序排列的物品。
     * @return 房间物品列表的不可修改副本
     */
    public List<Item> getItems() {
        return List.copyOf(items);
    }

    /**
     * 处理进入房间的效果；普通房间直接作为落点。
     * @return 玩家实际到达的房间
     */
    Room onEnter() {
        return this;
    }
}
