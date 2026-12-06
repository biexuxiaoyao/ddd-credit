package com.example.credit.infrastructure.ai;

import com.example.credit.domain.collection.script.CollectionScriptDraft;
import com.example.credit.domain.collection.script.CollectionScriptDraftRepository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 内存版催收话术仓储（教学演示用）。
 *
 * 生产替换为 JPA 实现即可，领域层与用例代码不需要改——这就是仓储接口的价值。
 * 真实生产必须落库并保留审批留痕（生成模型、审批人、驳回原因）。
 */
public class InMemoryCollectionScriptDraftRepository implements CollectionScriptDraftRepository {

    private final ConcurrentMap<String, CollectionScriptDraft> store = new ConcurrentHashMap<>();

    @Override
    public void save(CollectionScriptDraft draft) {
        store.put(draft.getId(), draft);
    }

    @Override
    public Optional<CollectionScriptDraft> find(String id) {
        return Optional.ofNullable(store.get(id));
    }
}
