package Banking.Flowable_BPMN.Project.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SupervisorTaskDto(
        String taskId,
        String taskName,
        String taskKey,
        String ticketId,
        Map<String, Object> customerData,
        String customerNumber,
        String customerName,
        String description,
        String incidentType,
        String ticketPriority,
        String status,
        String createdAt,
        String processId,
        List<Map<String, Object>> history,

        String claimedAt,

        String supervisorNotes,
        String completedAt,
        String decision,

        String previousAgent,
        String previousAgentClaimedAt,
        String previousAgentCompletedAt
) {
}
