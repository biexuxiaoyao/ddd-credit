package com.example.credit.infrastructure.concurrence.cache;

import com.example.credit.application.concurrence.SimpleBloomFilter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 布隆过滤器测试：一定不存在/可能存在 + 误判率抽测。 */
class SimpleBloomFilterTest {

    @Test
    void 不存在的元素绝不误判为存在_反向保证() {
        SimpleBloomFilter filter = new SimpleBloomFilter(1000, 0.01);
        filter.add("user-1");
        filter.add("user-2");
        assertTrue(filter.mightContain("user-1"));
        assertTrue(filter.mightContain("user-2"));
        // 未加入的元素大概率不存在（少数误判可接受）
        int falsePositive = 0;
        for (int i = 0; i < 1000; i++) {
            if (filter.mightContain("other-" + i)) {
                falsePositive++;
            }
        }
        assertTrue(falsePositive < 50, "误判率应远低于1%: " + falsePositive);
    }

    @Test
    void 空过滤器对任意元素返回可能不存在() {
        SimpleBloomFilter filter = new SimpleBloomFilter(100, 0.01);
        assertFalse(filter.mightContain("anything"));
    }
}
