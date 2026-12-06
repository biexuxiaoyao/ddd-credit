package com.example.credit.infrastructure.acl;

import com.example.credit.application.concurrence.CacheStore;
import com.example.credit.application.concurrence.CacheTtls;
import com.example.credit.application.concurrence.SimpleBloomFilter;
import com.example.credit.application.concurrence.SingleflightLoader;
import com.example.credit.domain.risk.RiskContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 黑名单检查适配器——【缓存三大问题】在同一个业务场景的完整实战：
 *
 * 请求链：布隆过滤器（防穿透）→ 缓存（Singleflight 防击穿 + TTL 抖动防雪崩）→ 精确库。
 *
 * ① 穿透：海量不存在的身份证查黑名单 → 布隆过滤器"一定不存在"直接拒绝，99% 恶意流量到不了缓存/DB；
 * ② 击穿：命中布隆的热点 key 过期瞬间 → Singleflight 合并回源，一个线程查库其余共享；
 * ③ 雪崩：批量 key 同时过期 → TTL 加 0~30% 随机抖动打散；
 * 附：黑名单新增时写布隆+清缓存（双删思想：DB 先落，缓存即删，下次读回源）。
 */
@Slf4j
@Component
public class BlacklistCheckerAdapter implements RiskContext.BlacklistChecker {

    /** 精确黑名单库（模拟 DB 表；生产为 Redis Set/DB 唯一表） */
    private final Set<String> blacklistStore = ConcurrentHashMap.newKeySet();
    /** 布隆过滤器（防穿透） */
    private final SimpleBloomFilter bloomFilter = new SimpleBloomFilter(100_000, 0.01);
    /** 缓存（防击穿中的共享层） */
    private final CacheStore cacheStore;
    /** 请求合并（防击穿） */
    private final SingleflightLoader<String, String> singleflightLoader = new SingleflightLoader<>();

    public BlacklistCheckerAdapter(CacheStore cacheStore) {
        this.cacheStore = cacheStore;
    }

    /** 黑名单管理入口（供风控运营与演示种子数据使用）。 */
    public void addToBlacklist(String idCard) {
        blacklistStore.add(idCard);
        bloomFilter.add(idCard);
        cacheStore.evict("blacklist:" + idCard); // 先更库再删缓存
        log.info("黑名单新增 idCard={}（布隆过滤器与缓存已同步）", idCard);
    }

    @Override
    public boolean contains(String idCard) {
        // 第一层：布隆过滤器——"一定不存在"直接短路（防穿透）
        if (!bloomFilter.mightContain(idCard)) {
            return false;
        }
        // 第二层：缓存 + Singleflight 请求合并（防击穿）
        String cached = singleflightLoader.load(idCard, () ->
                cacheStore.get("blacklist:" + idCard).orElse(null));
        if ("1".equals(cached)) {
            return true;
        }
        if ("0".equals(cached)) {
            return false;
        }
        // 第三层：精确查询（模拟 DB）+ 空值缓存 + TTL 抖动（防雪崩）
        boolean hit = blacklistStore.contains(idCard);
        cacheStore.put("blacklist:" + idCard, hit ? "1" : "0", CacheTtls.withJitter(Duration.ofMinutes(5)));
        return hit;
    }
}
