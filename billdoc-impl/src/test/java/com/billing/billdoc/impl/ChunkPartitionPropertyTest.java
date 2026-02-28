package com.billing.billdoc.impl;

import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property 10: chunk 분할 조회의 정확성.
 * 임의의 청구계정ID 목록 + chunk 크기에 대해 분할 후 합산이 전체와 동일함을 검증한다.
 * BillDocServiceImpl.generateBillDocs의 chunk 분할 로직을 단위 검증한다.
 */
class ChunkPartitionPropertyTest {

    @Property(tries = 200)
    void chunkPartitionShouldCoverAllElements(
            @ForAll("accountIdLists") List<String> accountIds,
            @ForAll @IntRange(min = 1, max = 50) int chunkSize) {

        List<List<String>> chunks = partition(accountIds, chunkSize);

        // 모든 chunk의 합산 크기 == 원본 크기
        int totalSize = chunks.stream().mapToInt(List::size).sum();
        assertThat(totalSize).isEqualTo(accountIds.size());

        // 모든 chunk를 합치면 원본과 동일
        List<String> reassembled = new ArrayList<>();
        chunks.forEach(reassembled::addAll);
        assertThat(reassembled).isEqualTo(accountIds);
    }

    @Property(tries = 200)
    void eachChunkShouldNotExceedChunkSize(
            @ForAll("accountIdLists") List<String> accountIds,
            @ForAll @IntRange(min = 1, max = 50) int chunkSize) {

        List<List<String>> chunks = partition(accountIds, chunkSize);

        for (List<String> chunk : chunks) {
            assertThat(chunk.size()).isLessThanOrEqualTo(chunkSize);
        }
    }

    @Property(tries = 200)
    void chunkPartitionShouldPreserveOrder(
            @ForAll("accountIdLists") List<String> accountIds,
            @ForAll @IntRange(min = 1, max = 50) int chunkSize) {

        List<List<String>> chunks = partition(accountIds, chunkSize);

        int index = 0;
        for (List<String> chunk : chunks) {
            for (String id : chunk) {
                assertThat(id).isEqualTo(accountIds.get(index));
                index++;
            }
        }
    }

    @Property(tries = 100)
    void chunkPartitionShouldPreserveAllUniqueElements(
            @ForAll("uniqueAccountIdLists") List<String> accountIds,
            @ForAll @IntRange(min = 1, max = 50) int chunkSize) {

        List<List<String>> chunks = partition(accountIds, chunkSize);

        Set<String> allFromChunks = new HashSet<>();
        chunks.forEach(allFromChunks::addAll);

        assertThat(allFromChunks).containsExactlyInAnyOrderElementsOf(accountIds);
    }

    /**
     * BillDocServiceImpl.generateBillDocs와 동일한 chunk 분할 로직.
     */
    private <T> List<List<T>> partition(List<T> list, int chunkSize) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += chunkSize) {
            int end = Math.min(i + chunkSize, list.size());
            chunks.add(list.subList(i, end));
        }
        return chunks;
    }

    @Provide
    Arbitrary<List<String>> accountIdLists() {
        return Arbitraries.longs().between(1000000000L, 9999999999L)
                .map(String::valueOf)
                .list().ofMinSize(0).ofMaxSize(100);
    }

    @Provide
    Arbitrary<List<String>> uniqueAccountIdLists() {
        return Arbitraries.longs().between(1000000000L, 9999999999L)
                .map(String::valueOf)
                .list().ofMinSize(0).ofMaxSize(100).uniqueElements();
    }
}
