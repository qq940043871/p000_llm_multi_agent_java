package com.multiagent.v2.repository;

import com.multiagent.v2.entity.MemoryStoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemoryStoreRepository extends JpaRepository<MemoryStoreEntity, Long> {

    @Query("SELECT m FROM MemoryStoreEntity m WHERE " +
           "(:part0 IS NULL OR m.namespacePart0 = :part0) AND " +
           "(:part1 IS NULL OR m.namespacePart1 = :part1) AND " +
           "(:part2 IS NULL OR m.namespacePart2 = :part2) AND " +
           "m.memoryKey = :key")
    Optional<MemoryStoreEntity> findByNamespaceAndKey(
            @Param("part0") String part0,
            @Param("part1") String part1,
            @Param("part2") String part2,
            @Param("key") String key
    );

    @Query("SELECT m FROM MemoryStoreEntity m WHERE " +
           "(:part0 IS NULL OR m.namespacePart0 = :part0) AND " +
           "(:part1 IS NULL OR m.namespacePart1 = :part1) AND " +
           "(:part2 IS NULL OR m.namespacePart2 = :part2)")
    List<MemoryStoreEntity> findByNamespace(
            @Param("part0") String part0,
            @Param("part1") String part1,
            @Param("part2") String part2
    );

    @Query("DELETE FROM MemoryStoreEntity m WHERE " +
           "(:part0 IS NULL OR m.namespacePart0 = :part0) AND " +
           "(:part1 IS NULL OR m.namespacePart1 = :part1) AND " +
           "(:part2 IS NULL OR m.namespacePart2 = :part2) AND " +
           "m.memoryKey = :key")
    void deleteByNamespaceAndKey(
            @Param("part0") String part0,
            @Param("part1") String part1,
            @Param("part2") String part2,
            @Param("key") String key
    );
}
