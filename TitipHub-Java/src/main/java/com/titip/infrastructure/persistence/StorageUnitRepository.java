package com.titip.infrastructure.persistence;

import com.titip.domain.model.StorageUnit;

import java.util.List;

public interface StorageUnitRepository {
    List<StorageUnit> loadAll();

    void saveAll(List<StorageUnit> units);

    void update(StorageUnit unit);
}
