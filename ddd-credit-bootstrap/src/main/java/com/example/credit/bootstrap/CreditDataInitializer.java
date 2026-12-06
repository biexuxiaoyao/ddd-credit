package com.example.credit.bootstrap;

import com.example.credit.application.customer.CustomerService;
import com.example.credit.infrastructure.acl.BlacklistCheckerAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** 信贷演示数据：客户 + 黑名单（命中布隆过滤器演示）。 */
@Component
@RequiredArgsConstructor
public class CreditDataInitializer implements CommandLineRunner {

    private final CustomerService customerService;
    private final BlacklistCheckerAdapter blacklistCheckerAdapter;

    @Override
    public void run(String... args) {
        if (!customerService.list().isEmpty()) {
            return;
        }
        customerService.save("CU001", "张三", "330102199005201234", "13800000001");
        customerService.save("CU002", "李四", "330102199203034567", "13800000002");
        // 拉黑一个身份证（冒烟验证风控黑名单规则）
        blacklistCheckerAdapter.addToBlacklist("330102198501011234");
    }
}
