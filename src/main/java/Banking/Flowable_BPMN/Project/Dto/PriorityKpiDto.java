package Banking.Flowable_BPMN.Project.Dto;


import java.time.Instant;
import java.util.List;

public record PriorityKpiDto(
        List<PriorityEntry> priorities,
        Instant timestamp
) {
    public record PriorityEntry(String name, long value) {}
}