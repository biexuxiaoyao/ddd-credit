package com.example.credit.application.collection;

import com.example.credit.application.collection.dto.CollectionTaskDTO;
import com.example.credit.domain.collection.CollectionTask;
import com.example.credit.domain.collection.CollectionTaskRepository;
import com.example.credit.domain.collection.OverdueScanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** 贷后催收应用服务。 */
@Service
@RequiredArgsConstructor
public class CollectionApplicationService {

    private final OverdueScanService overdueScanService;
    private final CollectionTaskRepository taskRepository;

    /** 逾期扫描（生产由调度任务按日触发，此处暴露为管理端点便于演示）。 */
    @Transactional
    public int scan(String asOfDate) {
        return overdueScanService.scan(LocalDate.parse(asOfDate));
    }

    @Transactional(readOnly = true)
    public List<CollectionTaskDTO> listTasks() {
        return taskRepository.findAll().stream().map(CollectionTaskDTO::from).toList();
    }
}
