package com.example.credit.domain.creditline;

import com.example.credit.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 授信额度聚合测试：占用/释放/幂等/守卫。 */
class CreditLineTest {

    private CreditLine line() {
        return CreditLine.open("CU001", Money.ofYuan("200000"));
    }

    @Test
    void 提款占用额度() {
        CreditLine line = line();
        line.occupy("LN-1", Money.ofYuan("50000"));
        assertEquals(Money.ofYuan("50000"), line.getUsed());
        assertEquals(Money.ofYuan("150000"), line.available());
    }

    @Test
    void 可用额度不足拒绝占用() {
        CreditLine line = line();
        assertThrows(InsufficientCreditException.class, () -> line.occupy("LN-1", Money.ofYuan("200001")));
    }

    @Test
    void 占用为增量语义_同一借据可多次累加() {
        CreditLine line = line();
        line.occupy("LN-1", Money.ofYuan("50000"));
        line.occupy("LN-1", Money.ofYuan("20000"));
        assertEquals(Money.ofYuan("70000"), line.getUsed());
        assertEquals(Money.ofYuan("70000"), line.getOccupations().get(0).getAmount());
    }

    @Test
    void 还款释放额度() {
        CreditLine line = line();
        line.occupy("LN-1", Money.ofYuan("50000"));
        line.release("LN-1", Money.ofYuan("30000"));
        assertEquals(Money.ofYuan("20000"), line.getUsed());
        assertEquals(Money.ofYuan("180000"), line.available());
    }

    @Test
    void 释放超额占用被拒绝() {
        CreditLine line = line();
        line.occupy("LN-1", Money.ofYuan("50000"));
        assertThrows(com.example.credit.domain.shared.DomainException.class,
                () -> line.release("LN-1", Money.ofYuan("60000")));
    }

    @Test
    void 冻结状态不可占用() {
        CreditLine line = line();
        line.freeze();
        assertThrows(com.example.credit.domain.shared.DomainException.class,
                () -> line.occupy("LN-1", Money.ofYuan("1")));
        line.unfreeze();
        line.occupy("LN-1", Money.ofYuan("1"));
        assertEquals(Money.ofYuan("1"), line.getUsed());
    }

    @Test
    void 有占用时不能关闭授信() {
        CreditLine line = line();
        line.occupy("LN-1", Money.ofYuan("50000"));
        assertThrows(com.example.credit.domain.shared.DomainException.class, line::close);
    }
}
