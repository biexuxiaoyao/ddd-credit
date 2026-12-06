package com.example.credit.application.creditline;

import com.example.credit.application.creditline.dto.CreditLineDTO;
import com.example.credit.domain.creditline.CreditLine;
import com.example.credit.domain.creditline.CreditLineRepository;
import com.example.credit.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 额度查询服务。 */
@Service
@RequiredArgsConstructor
public class CreditLineQueryService {

    private final CreditLineRepository repository;

    @Transactional(readOnly = true)
    public CreditLineDTO get(String customerId) {
        CreditLine line = repository.find(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("授信不存在: " + customerId));
        return CreditLineDTO.from(line);
    }
}
