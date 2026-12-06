package com.example.credit.application.application;

import com.example.credit.application.application.dto.ApplicationDTO;
import com.example.credit.domain.application.CreditApplication;
import com.example.credit.domain.application.CreditApplicationRepository;
import com.example.credit.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 申请查询服务。 */
@Service
@RequiredArgsConstructor
public class CreditApplicationQueryService {

    private final CreditApplicationRepository repository;

    @Transactional(readOnly = true)
    public ApplicationDTO get(String applicationNo) {
        CreditApplication app = repository.find(applicationNo)
                .orElseThrow(() -> new ResourceNotFoundException("授信申请不存在: " + applicationNo));
        return ApplicationDTO.from(app);
    }
}
