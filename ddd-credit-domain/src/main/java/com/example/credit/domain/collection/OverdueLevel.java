package com.example.credit.domain.collection;

/**
 * 五级分类（简化口径，按最大逾期天数）：
 * 正常(0) / 关注(1-90) / 次级(91-180) / 可疑(181-365) / 损失(>365)。
 * 真实业务还需结合担保物价值、借款人经营状况等综合认定。
 */
public enum OverdueLevel {

    NORMAL("正常", 0, 0),
    SPECIAL_MENTION("关注", 1, 90),
    SUBSTANDARD("次级", 91, 180),
    DOUBTFUL("可疑", 181, 365),
    LOSS("损失", 366, Integer.MAX_VALUE);

    private final String description;
    private final int minDays;
    private final int maxDays;

    OverdueLevel(String description, int minDays, int maxDays) {
        this.description = description;
        this.minDays = minDays;
        this.maxDays = maxDays;
    }

    public String getDescription() {
        return description;
    }

    public static OverdueLevel classify(int overdueDays) {
        for (OverdueLevel level : values()) {
            if (overdueDays >= level.minDays && overdueDays <= level.maxDays) {
                return level;
            }
        }
        return LOSS;
    }
}
