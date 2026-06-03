package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Dto.PriorityKpiDto;
import Banking.Flowable_BPMN.Project.Dto.TicketKpiDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.HistoryService;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TicketKpiService {

    private final HistoryService historyService;

    public TicketKpiDto getTicketKpi(String period) {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime currentStart  = getPeriodStart(now, period, 0);
        LocalDateTime previousStart = getPeriodStart(now, period, -1);
        LocalDateTime previousEnd   = currentStart;

        long current = historyService.createHistoricProcessInstanceQuery()
                .variableExists("ticketId")
                .startedAfter(toDate(currentStart))
                .startedBefore(toDate(now))
                .count();

        long previous = historyService.createHistoricProcessInstanceQuery()
                .variableExists("ticketId")
                .startedAfter(toDate(previousStart))
                .startedBefore(toDate(previousEnd))
                .count();

        long delta    = current - previous;
        double pct    = previous != 0 ? (delta * 100.0 / previous) : (current > 0 ? 100.0 : 0.0);
        boolean up    = delta >= 0;
        String trend  = String.format("%s%.1f%%", up ? "+" : "", pct);

        log.debug("[KPI] period={} current={} previous={} trend={}", period, current, previous, trend);

        return new TicketKpiDto(
                current,
                previous,
                delta,
                trend,
                up,
                period,
                buildPeriodLabel(period),
                Instant.now()
        );
    }

    public long countByStatusAndPeriod(String status, String period) {
        LocalDateTime now          = LocalDateTime.now();
        LocalDateTime currentStart = getPeriodStart(now, period, 0);

        if ("CLOSED".equals(status)) {
            return historyService.createHistoricProcessInstanceQuery()
                    .variableValueEquals("ticketStatus", "CLOSED")
                    .startedAfter(toDate(currentStart))
                    .startedBefore(toDate(now))
                    .count();
        }
        return historyService.createHistoricProcessInstanceQuery()
                .variableValueEquals("ticketStatus", status)
                .startedAfter(toDate(currentStart))
                .startedBefore(toDate(now))
                .unfinished()
                .count();
    }


    private LocalDateTime getPeriodStart(LocalDateTime ref, String period, int offset) {
        return switch (period) {
            case "day"   -> ref.toLocalDate().plusDays(offset).atStartOfDay();
            case "week"  -> ref.toLocalDate()
                    .with(DayOfWeek.MONDAY)
                    .plusWeeks(offset)
                    .atStartOfDay();
            case "month" -> ref.withDayOfMonth(1).toLocalDate()
                    .plusMonths(offset)
                    .atStartOfDay();
            case "year"  -> LocalDate.of(ref.getYear() + offset, 1, 1).atStartOfDay();
            default      -> throw new IllegalArgumentException("Période invalide : " + period);
        };
    }

    private String buildPeriodLabel(String period) {
        return switch (period) {
            case "day"   -> "Aujourd'hui vs Hier";
            case "week"  -> "Cette semaine vs Semaine dernière";
            case "month" -> "Ce mois vs Mois dernier";
            case "year"  -> "Cette année vs Année dernière";
            default      -> "";
        };
    }

    public PriorityKpiDto getPriorityKpi() {
        List<String> priorities = List.of("CRITICAL", "HIGH", "MEDIUM", "LOW");

        List<PriorityKpiDto.PriorityEntry> entries = priorities.stream()
                .map(p -> {
                    long count = historyService.createHistoricProcessInstanceQuery()
                            .variableValueEquals("ticketPriority", p)
                            .count();
                    return new PriorityKpiDto.PriorityEntry(p, count);
                })
                .toList();

        return new PriorityKpiDto(entries, Instant.now());
    }

    private Date toDate(LocalDateTime ldt) {
        return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
    }
}