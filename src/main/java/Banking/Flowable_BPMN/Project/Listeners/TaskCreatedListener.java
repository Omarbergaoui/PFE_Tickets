package Banking.Flowable_BPMN.Project.Listeners;

import Banking.Flowable_BPMN.Project.Configurations.JsonParsingUtils;
import Banking.Flowable_BPMN.Project.Dto.AgentTaskDto;
import Banking.Flowable_BPMN.Project.Exception.UnknownGroupException;
import Banking.Flowable_BPMN.Project.services.TaskSseEmitterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.task.service.delegate.DelegateTask;
import org.flowable.task.service.delegate.TaskListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component("taskCreatedListener")
@RequiredArgsConstructor
@Slf4j
public class TaskCreatedListener implements TaskListener {

    private final TaskSseEmitterService sseEmitterService;
    private final RuntimeService        runtimeService;
    private final JsonParsingUtils      jsonParsingUtils;

    private static final Map<String, String> LEVEL_TO_GROUP = Map.of(
            "AGENT_L1", "agents-l1",
            "AGENT_L2", "agents-l2",
            "AGENT_L3", "agents-l3"
    );


    @Override
    public void notify(DelegateTask delegateTask) {
        String pid = delegateTask.getProcessInstanceId();

        Map<String, Object> vars = runtimeService.getVariables(pid);

        String routingLevel = jsonParsingUtils.toStringSafe(vars.get("currentLevel"));
        if (routingLevel.isBlank()) {
            log.warn("[SSE] currentLevel null pour processId={}", pid);
            return;
        }

        String sseGroup = resolveGroup(routingLevel);

        AgentTaskDto taskDto = buildDto(delegateTask, pid, vars);

        sseEmitterService.notifyGroup(sseGroup, taskDto);
        log.info("[SSE] Ticket pushé → groupe={} | taskId={} | pid={}",
                sseGroup, delegateTask.getId(), pid);
    }


    private AgentTaskDto buildDto(DelegateTask task, String pid, Map<String, Object> vars) {
        return new AgentTaskDto(
                task.getId(),
                task.getName(),
                task.getTaskDefinitionKey(),
                str(vars, "ticketId"),
                jsonParsingUtils.toMap(vars.get("customerData"),"customerData"),
                str(vars, "customerNumber"),
                str(vars, "customerName"),
                str(vars, "description"),
                str(vars, "incidentType"),
                str(vars, "ticketPriority"),
                str(vars, "ticketStatus"),
                str(vars, "createdAt"),
                pid,
                jsonParsingUtils.toListOfMaps(vars.get("escalationHistory"), "escalationHistory"),
                null,
                null,
                null
        );
    }


    private String resolveGroup(String routingLevel) {
        String group = LEVEL_TO_GROUP.get(routingLevel);
        if (group == null) throw new UnknownGroupException(routingLevel);
        return group;
    }

    private String str(Map<String, Object> vars, String key) {
        return jsonParsingUtils.toStringSafe(vars.get(key));
    }
}