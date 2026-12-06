package com.example.credit.domain.collection;

import java.util.List;
import java.util.Optional;

public interface CollectionTaskRepository {

    void save(CollectionTask task);

    Optional<CollectionTask> find(String taskNo);

    Optional<CollectionTask> findOpenByLoan(String loanNo);

    List<CollectionTask> findAll();
}
