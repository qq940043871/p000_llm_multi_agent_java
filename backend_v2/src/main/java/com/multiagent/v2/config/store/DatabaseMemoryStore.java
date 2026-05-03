package com.multiagent.v2.config.store;

import cn.hutool.json.JSONUtil;
import com.multiagent.v2.entity.MemoryStoreEntity;
import com.multiagent.v2.repository.MemoryStoreRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class DatabaseMemoryStore {

    private final MemoryStoreRepository repository;

    public DatabaseMemoryStore(MemoryStoreRepository repository) {
        this.repository = repository;
    }

    // 暂时禁用 Store 接口实现，当前项目不使用
    // public void putItem(Object item) {
    //     // 待实现
    // }
    //
    // public Optional<Object> getItem(List<String> namespace, String key) {
    //     return Optional.empty();
    // }
    //
    // public List<Object> searchItems(List<String> namespace, Map<String, Object> filter) {
    //     return Collections.emptyList();
    // }
    //
    // public boolean deleteItem(List<String> namespace, String key) {
    //     return false;
    // }
    //
    // public boolean isEmpty() {
    //     return true;
    // }

    private Optional<MemoryStoreEntity> findByNamespaceAndKey(List<String> namespace, String key) {
        String part0 = namespace.size() > 0 ? namespace.get(0) : null;
        String part1 = namespace.size() > 1 ? namespace.get(1) : null;
        String part2 = namespace.size() > 2 ? namespace.get(2) : null;
        return repository.findByNamespaceAndKey(part0, part1, part2, key);
    }

    private List<MemoryStoreEntity> findByNamespace(List<String> namespace) {
        String part0 = namespace.size() > 0 ? namespace.get(0) : null;
        String part1 = namespace.size() > 1 ? namespace.get(1) : null;
        String part2 = namespace.size() > 2 ? namespace.get(2) : null;
        return repository.findByNamespace(part0, part1, part2);
    }
}