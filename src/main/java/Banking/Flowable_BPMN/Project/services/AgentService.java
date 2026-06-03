package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Configurations.JsonParsingUtils;
import Banking.Flowable_BPMN.Project.Dto.AgentTaskDto;
import Banking.Flowable_BPMN.Project.Dto.TaskCompleteDto;
import Banking.Flowable_BPMN.Project.Exception.TaskNotFoundException;
import Banking.Flowable_BPMN.Project.Exception.UnauthorizedAgentException;
import Banking.Flowable_BPMN.Project.Exception.UnknownGroupException;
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
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;
    private final JsonParsingUtils jsonParsingUtils;
    private final KpiSseEmitterService kpiSseEmitterService;
    private final TicketKpiService ticketKpiService;

    private static final Map<String, String> GROUP_PREFIX = Map.of(
            "agents-l1", "L1",
            "agents-l2", "L2",
            "agents-l3", "L3"
    );


    public List<AgentTaskDto> listTasksByGroup(int page, int size, String group) {
        validateGroup(group);
        return taskService.createTaskQuery()
                .taskCandidateGroup(group)
                .orderByTaskCreateTime().asc()
                .listPage(page * size, size)
                .stream()
                .map(this::toAgentDtoFromActive)
                .collect(Collectors.toList());
    }

    public String claimTask(String taskId, String agentId, String group) {
        validateGroup(group);

        Task task = findActiveTask(taskId, group);
        String pid    = task.getProcessInstanceId();
        String prefix = GROUP_PREFIX.get(group);

        taskService.claim(taskId, agentId);
        runtimeService.setVariables(pid, buildClaimVariables(agentId, prefix));
        kpiSseEmitterService.notifyAllStatus(ticketKpiService);

        log.info("[Agent] {} a pris la tâche {} ({})", agentId, taskId, group);
        return "Tâche réclamée avec succès";
    }

    public String completeAgentTask(String taskId, TaskCompleteDto dto, String group) {
        validateGroup(group);

        String prefix = GROUP_PREFIX.get(group);
        Task   task   = findAssignedTask(taskId, dto.agentId());

        verifyAssignment(task.getProcessInstanceId(), dto.agentId(), taskId, prefix);
        taskService.complete(taskId, buildCompleteVariables(dto.agentNotes(), prefix));

        log.info("[Agent] Tâche {} complétée par {} ({})", taskId, dto.agentId(), group);
        return "Tâche complétée avec succès";
    }

    public List<AgentTaskDto> getAssignedTasks(String agentId, int page, int size) {
        return taskService.createTaskQuery()
                .taskAssignee(agentId)
                .active()
                .orderByTaskCreateTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toAgentDtoFromActive)
                .collect(Collectors.toList());
    }

    public List<AgentTaskDto> getCompletedTasks(String agentId, int page, int size) {
        return historyService.createHistoricTaskInstanceQuery()
                .taskAssignee(agentId)
                .finished()
                .orderByHistoricTaskInstanceEndTime().desc()
                .listPage(page * size, size)
                .stream()
                .map(this::toAgentDtoFromHistory)
                .collect(Collectors.toList());
    }


    private void validateGroup(String group) {
        if (!GROUP_PREFIX.containsKey(group)) {
            throw new UnknownGroupException(group);
        }
    }

    private void verifyAssignment(String pid, String agentId, String taskId, String prefix) {
        String assignedAgent = (String) runtimeService.getVariable(pid, "assignedAgent" + prefix);
        if (!agentId.equals(assignedAgent)) {
            throw new UnauthorizedAgentException(agentId, taskId);
        }
    }


    private Task findActiveTask(String taskId, String group) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskCandidateGroup(group)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotFoundException(taskId, group));
    }

    private Task findAssignedTask(String taskId, String agentId) {
        return Optional.ofNullable(
                taskService.createTaskQuery()
                        .taskId(taskId)
                        .taskCandidateOrAssigned(agentId)
                        .singleResult()
        ).orElseThrow(() -> new TaskNotFoundException(taskId));
    }


    private Map<String, Object> buildClaimVariables(String agentId, String prefix) {
        return Map.of(
                "assignedAgent" + prefix,     agentId,
                "claimed"       + prefix + "At", LocalDateTime.now().toString(),
                "ticketStatus",               "IN_PROGRESS"
        );
    }

    private Map<String, Object> buildCompleteVariables(String notes, String prefix) {
        return Map.of(
                "agent" + prefix + "Notes",       notes,
                "agent" + prefix + "CompletedAt", LocalDateTime.now().toString()
        );
    }


    private AgentTaskDto toAgentDtoFromActive(Task task) {
        Map<String, Object> vars = runtimeService.getVariables(task.getProcessInstanceId());
        return buildDto(task.getId(), task.getName(),
                task.getTaskDefinitionKey(), task.getProcessInstanceId(), vars);
    }

    private AgentTaskDto toAgentDtoFromHistory(HistoricTaskInstance task) {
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

    private AgentTaskDto buildDto(String id, String name, String defKey, String pid, Map<String, Object> vars) {
        String prefix       = resolvePrefix(vars);
        String claimedAt     = prefix != null ? str(vars, "claimed"       + prefix + "At") : null;
        String agentNotes    = prefix != null ? str(vars, "agent"         + prefix + "Notes")       : null;
        String completedAt   = prefix != null ? str(vars, "agent"         + prefix + "CompletedAt") : null;

        return new AgentTaskDto(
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
                claimedAt,
                agentNotes,
                completedAt
        );
    }

    private String resolvePrefix(Map<String, Object> vars) {
        return GROUP_PREFIX.values().stream()
                .filter(prefix -> vars.containsKey("assignedAgent" + prefix)
                        && vars.get("assignedAgent" + prefix) != null)
                .findFirst()
                .orElse(null);
    }

    private String str(Map<String, Object> vars, String key) {
        return jsonParsingUtils.toStringSafe(vars.get(key));
    }
}