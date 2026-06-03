package Banking.Flowable_BPMN.Project.Dto;

import java.time.Instant;

public record TicketKpiDto(
        long currentCount,
        long previousCount,
        long delta,
        String trend,
        boolean trendUp,
        String period,
        String periodLabel,
        Instant computedAt
) {}