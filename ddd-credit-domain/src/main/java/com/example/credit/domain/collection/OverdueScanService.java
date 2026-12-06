package com.example.credit.domain.collection;

import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.loan.LoanStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 贷后逾期扫描领域服务：
 * 扫描还款中的借据 → 逾期者建/升级催收任务（同一借据幂等：只存在一个未结案任务）。
 * 定时触发由调度层完成（生产用 XXL-Job/Elastic-Job 分片，见高并发手册批处理章节）。
 */
public class OverdueScanService {

    private final LoanRepository loanRepository;
    private final CollectionTaskRepository taskRepository;
    private final AtomicLong taskSeq = new AtomicLong();

    public OverdueScanService(LoanRepository loanRepository, CollectionTaskRepository taskRepository) {
        this.loanRepository = loanRepository;
        this.taskRepository = taskRepository;
    }

    public int scan(LocalDate asOf) {
        List<Loan> loans = loanRepository.findByStatus(LoanStatus.DISBURSED);
        int created = 0;
        for (Loan loan : loans) {
            if (!loan.isOverdue(asOf)) {
                continue;
            }
            int overdueDays = loan.maxOverdueDays(asOf);
            CollectionTask task = taskRepository.findOpenByLoan(loan.getId()).orElse(null);
            if (task == null) {
                task = new CollectionTask("CT-" + taskSeq.incrementAndGet(), loan.getId(),
                        loan.getCustomerId(), overdueDays, OverdueLevel.classify(overdueDays));
                taskRepository.save(task);
                created++;
            } else {
                task.escalate(overdueDays);
                taskRepository.save(task);
            }
        }
        return created;
    }
}
