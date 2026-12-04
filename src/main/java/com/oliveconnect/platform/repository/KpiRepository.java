package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Kpi;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface KpiRepository extends MongoRepository<Kpi, String> {
}
