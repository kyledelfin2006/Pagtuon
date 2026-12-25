package com.pagtuon.scenario;

import java.util.List;
import org.springframework.data.repository.Repository;

interface HintUsageRepository extends Repository<HintUsage, Long> {

    HintUsage save(HintUsage usage);

    /** In the order they were revealed. */
    List<HintUsage> findByUserIdAndScenarioIdOrderById(long userId, String scenarioId);
}
