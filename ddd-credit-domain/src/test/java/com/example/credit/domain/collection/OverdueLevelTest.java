package com.example.credit.domain.collection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 五级分类测试。 */
class OverdueLevelTest {

    @Test
    void 按逾期天数分类() {
        assertEquals(OverdueLevel.NORMAL, OverdueLevel.classify(0));
        assertEquals(OverdueLevel.SPECIAL_MENTION, OverdueLevel.classify(30));
        assertEquals(OverdueLevel.SPECIAL_MENTION, OverdueLevel.classify(90));
        assertEquals(OverdueLevel.SUBSTANDARD, OverdueLevel.classify(120));
        assertEquals(OverdueLevel.DOUBTFUL, OverdueLevel.classify(200));
        assertEquals(OverdueLevel.LOSS, OverdueLevel.classify(400));
    }
}
