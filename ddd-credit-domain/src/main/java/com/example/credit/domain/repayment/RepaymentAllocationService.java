package com.example.credit.domain.repayment;

import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.shared.DomainException;

import java.time.LocalDate;
import java.util.List;

/**
 * 还款分摊领域服务：协调"还款交易 ↔ 借据"两个聚合完成一次还款。
 * 跨聚合协作是领域服务的教科书场景；分摊规则本身在 Loan.allocate（聚合行为），
 * 服务只负责把两个聚合的动作绑定成一个事务步骤。
 */
public class RepaymentAllocationService {

    private final LoanRepositoryAdapter loanRepository;

    public RepaymentAllocationService(LoanRepositoryAdapter loanRepository) {
        this.loanRepository = loanRepository;
    }

    public interface LoanRepositoryAdapter {
        Loan load(String loanNo);

        void save(Loan loan);
    }

    /** 分摊结果：借据快照 + 分配明细（供事件携带客户信息）。 */
    public record AllocateResult(Loan loan, List<AllocationItem> allocations) {
    }

    public AllocateResult allocate(RepaymentTransaction transaction, LocalDate asOf) {
        Loan loan = loanRepository.load(transaction.getLoanNo());
        List<AllocationItem> allocations = loan.allocate(transaction.getAmount(), asOf);
        loanRepository.save(loan);
        return new AllocateResult(loan, allocations);
    }

    public Loan restore(RepaymentTransaction transaction) {
        if (transaction.getAllocations().isEmpty()) {
            throw new DomainException("还款交易没有分配明细，无法冲正");
        }
        Loan loan = loanRepository.load(transaction.getLoanNo());
        loan.restore(transaction.getAllocations());
        loanRepository.save(loan);
        return loan;
    }
}
