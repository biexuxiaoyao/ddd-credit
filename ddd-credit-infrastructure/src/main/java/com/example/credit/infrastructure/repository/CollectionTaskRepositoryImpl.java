package com.example.credit.infrastructure.repository;

import com.example.credit.domain.collection.CollectionStatus;
import com.example.credit.domain.collection.CollectionTask;
import com.example.credit.domain.collection.CollectionTaskRepository;
import com.example.credit.infrastructure.persistence.jpa.CollectionTaskJpaRepository;
import com.example.credit.infrastructure.persistence.po.CollectionTaskPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CollectionTaskRepositoryImpl implements CollectionTaskRepository {

    private final CollectionTaskJpaRepository jpa;

    @Override
    public void save(CollectionTask task) {
        CollectionTaskPO po = jpa.findById(task.getId()).orElseGet(CollectionTaskPO::new);
        po.setTaskNo(task.getId());
        po.setLoanNo(task.getLoanNo());
        po.setCustomerId(task.getCustomerId());
        po.setMaxOverdueDays(task.getMaxOverdueDays());
        po.setLevel(task.getLevel());
        po.setStatus(task.getStatus());
        po.setClosedAt(task.getClosedAt());
        jpa.save(po);
    }

    @Override
    public Optional<CollectionTask> find(String taskNo) {
        return jpa.findById(taskNo).map(this::toDomain);
    }

    @Override
    public Optional<CollectionTask> findOpenByLoan(String loanNo) {
        return jpa.findFirstByLoanNoAndStatus(loanNo, CollectionStatus.OPEN).map(this::toDomain);
    }

    @Override
    public List<CollectionTask> findAll() {
        return jpa.findAll().stream().map(this::toDomain).toList();
    }

    private CollectionTask toDomain(CollectionTaskPO po) {
        return CollectionTask.reconstitute(po.getTaskNo(), po.getLoanNo(), po.getCustomerId(),
                po.getMaxOverdueDays(), po.getLevel(), po.getStatus(), po.getClosedAt());
    }
}
