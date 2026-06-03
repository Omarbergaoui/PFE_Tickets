package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Configurations.JsonParsingUtils;
import Banking.Flowable_BPMN.Project.Dto.SupervisorDecisionDto;
import Banking.Flowable_BPMN.Project.Dto.SupervisorTaskDto;
import Banking.Flowable_BPMN.Project.Exception.InvalidDecisionException;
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
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupervisorService {

    private final RuntimeService       runtimeService;
    private final TaskService          taskService;
    private final HistoryService       historyService;
    private final JsonParsingUtils     jsonParsingUtils;
    private final KpiSseEmitterService kpiSseEmitterService;
    private final TicketKpiService     ticketKpiService;

    private static final String        SUPERVISOR_GROUP    = "supervisors";
    private static final Set<String>   VALID_DECISIONS     = Set.of("APPROVE", "ESCALATE");

    public List<SupervisorTaskDto> getTasks(int page, int size) {
        return taskService.createTaskQuery()
                .taskCandidateGroup(SUPERVISOR_GROUP)
                .orderByTaskCreateTime().asc()
                .listPage(page * size, size)
                .stream()
                .map(this::toSupervisorDtoFromActive)
                .collect(Collectors.toList());
    }

    public String claimTask(String taskId, String supervisorId) {
        Task   task = findCandidateTask(taskId);
        String pid  = task.getProcessInstanceId();

        taskService.claim(taskId, supervisorId);
        runtimeService.setVariables(pid, buildClaimVariables(supervisorId));
        kpiSseEmitterService.notifyAllStatus(ticketKpiService);

        log.info("[Supervisor] {} a pris la tâche {}", supervisorId, taskId);
        return "Tâche réclamée avec succès";
    }

    public String completeTask(String taskId, SupervisorDecisionDto dto) {
        validateDecision(dto.decision());

        Task   task = findAssignedTask(taskId, dto.supervisorId());
        String pid  = task.getProcessInstanceId();

        taskService.complete(taskId, buildCompleteVariables(dto));

        log.info("[Supervisor] {} a {} la tâche {}", dto.supervisorId(), dto.decision(), taskId);
        return "Tâche complétée — décision : " + dto.decision();
    }

    public List<SupervisorTaskDto> getAssignedTasks(String supervisorId, int page, int size) {
        return taskService.createTaskQuery()
                .taskAssignee(supervisorId)
                .active()
                .orderByTaskCreateTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toSupervisorDtoFromActive)
                .collect(Collectors.toList());
    }

    public List<SupervisorTaskDto> getCompletedTasks(String supervisorId, int page, int size) {
        return historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(supervisorId)
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toSupervisorDtoFromHistory)
                .collect(Collectors.toList());
    }


    private void validateDecision(String decision) {
        if (!VALID_DECISIONS.contains(decision)) {
            throw new InvalidDecisionException(decision);
        }
    }


    private Task findCandidateTask(String taskId) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskCandidateGroup(SUPERVISOR_GROUP)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotFoundException(taskId, SUPERVISOR_GROUP));
    }

    private Task findAssignedTask(String taskId, String supervisorId) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskAssignee(supervisorId)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotAssignedException(taskId, supervisorId));
    }


    private Map<String, Object> buildClaimVariables(String supervisorId) {
        return Map.of(
                "assignedSupervisor",  supervisorId,
                "claimedSupervisorAt", LocalDateTime.now().toString(),
                "ticketStatus",        "IN_PROGRESS"
        );
    }

    private Map<String, Object> buildCompleteVariables(SupervisorDecisionDto dto) {
        return Map.of(
                "supervisorDecision",    dto.decision(),
                "supervisorNotes",       dto.notes() != null ? dto.notes() : "",
                "supervisorCompletedAt", LocalDateTime.now().toString(),
                "currentLevel",          "SUPERVISOR"
        );
    }


    private SupervisorTaskDto toSupervisorDtoFromActive(Task task) {
        Map<String, Object> vars = runtimeService.getVariables(task.getProcessInstanceId());
        return buildDto(task.getId(), task.getName(),
                task.getTaskDefinitionKey(), task.getProcessInstanceId(), vars);
    }

    private SupervisorTaskDto toSupervisorDtoFromHistory(HistoricTaskInstance task) {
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

    private SupervisorTaskDto buildDto(String id, String name, String defKey, String pid, Map<String, Object> vars) {
        String previousAgent            = resolvePreviousAgent(vars);
        String previousAgentCompletedAt = resolvePreviousDate(vars);
        String previousAgentClaimedAt = resolvePreviousClaimed(vars);
            return new SupervisorTaskDto(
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

                    str(vars, "claimedSupervisorAt"),
                    str(vars, "supervisorNotes"),
                    str(vars, "supervisorCompletedAt"),
                    str(vars, "supervisorDecision"),
                    previousAgent,
                    previousAgentClaimedAt,
                    previousAgentCompletedAt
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

    private String resolvePreviousDate(Map<String, Object> vars) {
        return List.of("agentL3CompletedAt", "agentL2CompletedAt", "agentL1CompletedAt")
                .stream()
                .map(key -> str(vars, key))
                .filter(v -> !v.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String resolvePreviousClaimed(Map<String, Object> vars) {
        return List.of("claimedL3At", "claimedL2At", "claimedL1At")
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