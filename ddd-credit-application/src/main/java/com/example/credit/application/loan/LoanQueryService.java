package com.example.credit.application.loan;

import com.example.credit.application.loan.dto.LoanDTO;
import com.example.credit.domain.loan.Loan;
import com.example.credit.domain.loan.LoanRepository;
import com.example.credit.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 借据查询服务。 */
@Service
@RequiredArgsConstructor
public class LoanQueryService {

    private final LoanRepository loanRepository;

    @Transactional(readOnly = true)
    public LoanDTO get(String loanNo) {
        Loan loan = loanRepository.find(loanNo)
                .orElseThrow(() -> new ResourceNotFoundException("借据不存在: " + loanNo));
        return LoanDTO.from(loan, LocalDate.now());
    }
}
