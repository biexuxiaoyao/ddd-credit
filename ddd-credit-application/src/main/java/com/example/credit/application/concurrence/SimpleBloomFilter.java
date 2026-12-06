package com.example.credit.application.concurrence;

import java.util.BitSet;

/**
 * 简易布隆过滤器——【缓存穿透】治理：
 * 判定"可能存在"（有误判率）或"一定不存在"（无误判）。不存在的 key 直接拒绝，
 * 请求根本不会打到缓存与数据库。
 *
 * 原理：m 位 BitSet + k 个哈希函数；加入时置位 k 个位，查询时全为 1 才"可能存在"。
 * 参数推导：m = -n·ln(p)/(ln2)²，k = m/n·ln2。
 * 生产替代：Guava BloomFilter / RedisBloom 模块。
 */
public class SimpleBloomFilter {

    private final BitSet bits;
    private final int numBits;
    private final int numHashFunctions;

    public SimpleBloomFilter(int expectedInsertions, double fpp) {
        double m = -expectedInsertions * Math.log(fpp) / (Math.log(2) * Math.log(2));
        this.numBits = Math.max(64, (int) Math.ceil(m));
        this.numHashFunctions = Math.max(1, (int) Math.round((double) numBits / expectedInsertions * Math.log(2)));
        this.bits = new BitSet(numBits);
    }

    public void add(String value) {
        forEachIndex(value, idx -> bits.set(idx));
    }

    public boolean mightContain(String value) {
        boolean[] allSet = {true};
        forEachIndex(value, idx -> {
            if (!bits.get(idx)) {
                allSet[0] = false;
            }
        });
        return allSet[0];
    }

    private void forEachIndex(String value, java.util.function.IntConsumer consumer) {
        int h = value.hashCode();
        long h1 = Integer.toUnsignedLong(h);
        long h2 = Integer.toUnsignedLong(Integer.rotateLeft(h, 16)) | 1;
        for (int i = 0; i < numHashFunctions; i++) {
            long combined = h1 + i * h2;
            combined ^= (combined >>> 32);
            consumer.accept(Math.floorMod((int) combined, numBits));
        }
    }
}
