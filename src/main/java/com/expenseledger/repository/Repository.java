package com.expenseledger.repository;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract following the Repository pattern.
 *
 * @param <T>  entity type
 * @param <ID> identifier type
 */
public interface Repository<T, ID> {
    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean deleteById(ID id);
}
