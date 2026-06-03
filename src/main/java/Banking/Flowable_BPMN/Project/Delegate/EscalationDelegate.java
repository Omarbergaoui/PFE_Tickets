package Banking.Flowable_BPMN.Project.Delegate;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Component("escalationDelegate")
public class EscalationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {

        String currentLevel = (String) execution.getVariable("currentLevel");

        String trigger    = resolveTrigger(currentLevel);
        String nextLevel  = resolveNextLevel(currentLevel);

        Map<String, Object> entry = new HashMap<>();
        entry.put("from",      currentLevel);
        entry.put("to",        nextLevel);
        entry.put("trigger",   trigger);
        entry.put("reason",    buildReason(trigger, currentLevel));
        entry.put("date",      LocalDateTime.now().toString());
        if (trigger.equals("MANUAL")){
            entry.put("agent",     execution.getVariable("assignedSupervisor"));
        }
        else{
            String l3 =(String) execution.getVariable("assignedAgentL3");
            if (!l3.isBlank()){
                entry.put("agent",     execution.getVariable("assignedAgentL3"));
            }
            else {
                String l2 = (String) execution.getVariable("assignedAgentL2");
                if (!l2.isBlank()){
                    entry.put("agent",     execution.getVariable("assignedAgentL2"));
                }
                else{
                    String l1 = (String) execution.getVariable("assignedAgentL1");
                    if (!l1.isBlank()){
                        entry.put("agent",     execution.getVariable("assignedAgentL1"));
                    }
                }

            }
        }

        Object value = execution.getVariable("escalationHistory");

        List<Map<String, Object>> history;

        ObjectMapper mapper = new ObjectMapper();

        if (value == null) {
            history = new ArrayList<>();
        }
        else if (value instanceof String) {
            try {
                history = mapper.readValue(
                        (String) value,
                        new TypeReference<List<Map<String, Object>>>() {}
                );
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }
        else {
            history = (List<Map<String, Object>>) value;
        }

        history.add(entry);
        try {
            execution.setVariable(
                    "escalationHistory",
                    mapper.writeValueAsString(history)
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        execution.setVariable("currentLevel", nextLevel);

        log.info("[Escalation] {} → {} | trigger={} | ticket={}",
                currentLevel, nextLevel, trigger, execution.getVariable("ticketId"));
    }

    private String resolveTrigger(String currentLevel) {
        return "SUPERVISOR".equals(currentLevel) ? "MANUAL" : "SLA";
    }

    private String resolveNextLevel(String currentLevel) {
        if (currentLevel == null) return "AGENT_L1";
        return switch (currentLevel) {
            case "SUPERVISOR" -> "MANAGER";
            default           -> "SUPERVISOR";
        };
    }
    private String buildReason(String trigger, String fromLevel) {
        if ("SLA".equals(trigger)) {
            String duration = switch (fromLevel) {
                case "AGENT_L1" -> "30 minutes";
                case "AGENT_L2" -> "20 minutes";
                case "AGENT_L3" -> "10 minutes";
                default   -> "délai imparti";
            };
            return String.format(
                    "SLA dépassé — agent %s n'a pas traité le ticket dans les %s.", fromLevel, duration);
        }
        return "Escalade manuelle — superviseur a transféré le dossier au manager.";
    }

}