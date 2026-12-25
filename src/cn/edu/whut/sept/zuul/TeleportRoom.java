package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Objects;
import java.util.Random;

/** 进入时从给定的普通房间中随机选择一个作为落点。 */
final class TeleportRoom extends Room {
    /** 传送时可选的普通房间。 */
    private final List<Room> destinations;
    /** 用来抽取候选房间的随机数生成器。 */
    private final Random random;

    /**
     * 创建传送室并保存一份独立的候选落点列表。
     * @param description 传送室的描述
     * @param destinations 非空的普通房间列表
     * @param random 用于选择落点的随机数生成器
     * @throws IllegalArgumentException 没有候选或候选包含传送室
     */
    TeleportRoom(String description, List<Room> destinations, Random random) {
        super(description);
        this.destinations = List.copyOf(destinations);
        if (this.destinations.isEmpty()
                || this.destinations.stream().anyMatch(TeleportRoom.class::isInstance)) {
            throw new IllegalArgumentException("Teleport destinations must be ordinary rooms.");
        }
        this.random = Objects.requireNonNull(random);
    }

    /**
     * 每次进入时重新抽取一个目的房间。
     * @return 随机选中的普通房间
     */
    @Override
    Room onEnter() {
        return destinations.get(random.nextInt(destinations.size()));
    }
}
