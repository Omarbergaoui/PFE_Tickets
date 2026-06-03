package Banking.Flowable_BPMN.Project.Dto;

import java.util.List;
import java.util.Map;


import com.fasterxml.jackson.annotation.JsonInclude;
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ManagerTaskDto(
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
        String managerNotes,
        String completedAt,

        String previousSupervisor,
        String previousSupervisorClaimedAt,
        String previousSupervisorCompletedAt,

        String previousAgent,
        String previousAgentClaimedAt,
        String previousAgentCompletedAt
) {}
