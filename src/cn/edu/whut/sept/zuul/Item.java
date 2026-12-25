package cn.edu.whut.sept.zuul;

/** 房间内的物品，包含显示描述和以千克为单位的重量。 */
public final class Item {
    /** 显示给玩家的物品描述。 */
    private final String description;
    /** 以千克为单位的物品重量。 */
    private final double weightKg;

    /**
     * 创建物品。
     * @param description 物品描述
     * @param weightKg 以千克为单位的重量
     * @throws IllegalArgumentException 描述为空或重量不是有限非负数
     */
    public Item(String description, double weightKg) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Item description must not be blank.");
        }
        if (!Double.isFinite(weightKg) || weightKg < 0) {
            throw new IllegalArgumentException("Item weight must be finite and nonnegative.");
        }
        this.description = description;
        this.weightKg = weightKg;
    }

    /**
     * 获取物品描述。
     * @return 用于显示的物品描述
     */
    public String getDescription() {
        return description;
    }

    /**
     * 获取物品重量。
     * @return 以千克为单位的重量
     */
    public double getWeightKg() {
        return weightKg;
    }
}
