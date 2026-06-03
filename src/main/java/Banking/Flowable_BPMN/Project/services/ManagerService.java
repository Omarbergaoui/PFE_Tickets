package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Configurations.JsonParsingUtils;
import Banking.Flowable_BPMN.Project.Dto.ManagerTaskDto;
import Banking.Flowable_BPMN.Project.Dto.TaskCompleteDto;
import Banking.Flowable_BPMN.Project.Exception.TaskNotAssignedException;
import Banking.Flowable_BPMN.Project.Exception.TaskNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.flowable.task.api.history.HistoricTaskInstance;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ManagerService {

    private final RuntimeService       runtimeService;
    private final TaskService          taskService;
    private final HistoryService       historyService;
    private final JsonParsingUtils     jsonParsingUtils;
    private final KpiSseEmitterService kpiSseEmitterService;
    private final TicketKpiService     ticketKpiService;

    private static final String MANAGER_GROUP = "managers";


    public List<ManagerTaskDto> getTasks(int page, int size) {
        return taskService.createTaskQuery()
                .taskCandidateGroup(MANAGER_GROUP)
                .orderByTaskCreateTime().asc()
                .listPage(page * size, size)
                .stream()
                .map(this::toManagerDtoFromActive)
                .collect(Collectors.toList());
    }

    public String claimTask(String taskId, String managerId) {
        Task   task = findCandidateTask(taskId);
        String pid  = task.getProcessInstanceId();

        taskService.claim(taskId, managerId);
        runtimeService.setVariables(pid, buildClaimVariables(managerId));
        kpiSseEmitterService.notifyAllStatus(ticketKpiService);

        log.info("[Manager] {} a pris la tâche {}", managerId, taskId);
        return "Tâche réclamée avec succès";
    }

    public String completeTask(String taskId, TaskCompleteDto dto) {
        Task   task = findAssignedTask(taskId, dto.agentId());
        String pid  = task.getProcessInstanceId();

        taskService.complete(taskId, buildCompleteVariables(dto));

        log.info("[Manager] {} a complété la tâche {} (ticket={})",
                dto.agentId(), taskId, runtimeService.getVariable(pid, "ticketId"));
        return "Tâche complétée";
    }

    public List<ManagerTaskDto> getAssignedTasks(String managerId, int page, int size) {
        return taskService.createTaskQuery()
                .taskAssignee(managerId)
                .active()
                .orderByTaskCreateTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toManagerDtoFromActive)
                .collect(Collectors.toList());
    }

    public List<ManagerTaskDto> getCompletedTasks(String managerId, int page, int size) {
        return historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(managerId)
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toManagerDtoFromHistory)
                .collect(Collectors.toList());
    }


    private Task findCandidateTask(String taskId) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskCandidateGroup(MANAGER_GROUP)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotFoundException(taskId, MANAGER_GROUP));
    }

    private Task findAssignedTask(String taskId, String managerId) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskAssignee(managerId)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotAssignedException(taskId, managerId));
    }


    private Map<String, Object> buildClaimVariables(String managerId) {
        return Map.of(
                "assignedManager",  managerId,
                "claimedManagerAt", LocalDateTime.now().toString(),
                "ticketStatus",     "IN_PROGRESS"
        );
    }

    private Map<String, Object> buildCompleteVariables(TaskCompleteDto dto) {
        return Map.of(
                "managerNotes",       dto.agentNotes() != null ? dto.agentNotes() : "",
                "managerCompletedAt", LocalDateTime.now().toString(),
                "currentLevel",       "MANAGER"
        );
    }


    private ManagerTaskDto toManagerDtoFromActive(Task task) {
        Map<String, Object> vars = runtimeService.getVariables(task.getProcessInstanceId());
        return buildDto(task.getId(), task.getName(),
                task.getTaskDefinitionKey(), task.getProcessInstanceId(), vars);
    }

    private ManagerTaskDto toManagerDtoFromHistory(HistoricTaskInstance task) {
        Map<String, Object> vars = historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(task.getProcessInstanceId())
                .list()
                .stream()
                .collect(Collectors.toMap(
                        HistoricVariableInstance::getVariableName,
                        v -> v.getValue() != null ? v.getValue() : "",
                        (a, b) -> a
                ));
        return buildDto(task.getId(), task.getName(),
                task.getTaskDefinitionKey(), task.getProcessInstanceId(), vars);
    }

    private ManagerTaskDto buildDto(String id, String name, String defKey,
                                    String pid, Map<String, Object> vars) {
        return new ManagerTaskDto(
                id, name, defKey,
                str(vars, "ticketId"),
                jsonParsingUtils.toMap       (vars.get("customerData"),      "customerData"),
                str(vars, "customerNumber"),
                str(vars, "customerName"),
                str(vars, "description"),
                str(vars, "incidentType"),
                str(vars, "ticketPriority"),
                str(vars, "ticketStatus"),
                str(vars, "createdAt"),
                pid,
                jsonParsingUtils.toListOfMaps(vars.get("escalationHistory"), "escalationHistory"),

                // Manager-specific
                str(vars, "claimedManagerAt"),
                str(vars, "managerNotes"),
                str(vars, "managerCompletedAt"),

                // Previous level: Supervisor
                str(vars, "assignedSupervisor"),
                str(vars, "claimedSupervisorAt"),
                str(vars, "supervisorCompletedAt"),

                // Previous agent: highest L level found
                resolvePreviousAgent(vars),
                resolvePreviousAgentClaimedAt(vars),
                resolvePreviousAgentCompletedAt(vars)
        );
    }


    private String resolvePreviousAgent(Map<String, Object> vars) {
        return List.of("assignedAgentL3", "assignedAgentL2", "assignedAgentL1")
                .stream()
                .map(key -> str(vars, key))
                .filter(v -> !v.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String resolvePreviousAgentClaimedAt(Map<String, Object> vars) {
        return List.of("claimedL3At", "claimedL2At", "claimedL1At")
                .stream()
                .map(key -> str(vars, key))
                .filter(v -> !v.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String resolvePreviousAgentCompletedAt(Map<String, Object> vars) {
        return List.of("agentL3CompletedAt", "agentL2CompletedAt", "agentL1CompletedAt")
                .stream()
                .map(key -> str(vars, key))
                .filter(v -> !v.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String str(Map<String, Object> vars, String key) {
        return jsonParsingUtils.toStringSafe(vars.get(key));
    }
}