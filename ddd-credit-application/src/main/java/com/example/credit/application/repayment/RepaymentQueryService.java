package com.example.credit.application.repayment;

import com.example.credit.application.repayment.dto.RepaymentDTO;
import com.example.credit.domain.repayment.RepaymentRepository;
import com.example.credit.domain.repayment.RepaymentTransaction;
import com.example.credit.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 还款查询服务。 */
@Service
@RequiredArgsConstructor
public class RepaymentQueryService {

    private final RepaymentRepository repository;

    @Transactional(readOnly = true)
    public RepaymentDTO get(String repayNo) {
        RepaymentTransaction txn = repository.find(repayNo)
                .orElseThrow(() -> new ResourceNotFoundException("还款交易不存在: " + repayNo));
        return RepaymentDTO.from(txn);
    }
}
