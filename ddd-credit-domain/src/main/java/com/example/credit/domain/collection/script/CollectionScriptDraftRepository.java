package com.example.credit.domain.collection.script;

import java.util.Optional;

/** 催收话术草稿仓储：领域层定义能力，基础设施层决定存储方式（本案例为内存实现）。 */
public interface CollectionScriptDraftRepository {

    void save(CollectionScriptDraft draft);

    Optional<CollectionScriptDraft> find(String id);
}
