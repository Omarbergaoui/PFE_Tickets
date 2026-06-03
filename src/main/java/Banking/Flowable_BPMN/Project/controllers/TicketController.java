package Banking.Flowable_BPMN.Project.controllers;

import Banking.Flowable_BPMN.Project.Dto.CreateTicketResponse;
import Banking.Flowable_BPMN.Project.Dto.TicketRequestDTO;
import Banking.Flowable_BPMN.Project.services.TicketService;
import lombok.RequiredArgsConstructor;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final RuntimeService runtimeService;
    private final HistoryService historyService;


    @PostMapping("/new")
    public ResponseEntity<CreateTicketResponse> createTicket(@RequestBody TicketRequestDTO req) {
        String processId = ticketService.startProcess(req);
        return ResponseEntity.ok(new CreateTicketResponse("Ticket créé avec succès", processId));
    }

    @GetMapping("/status/{processInstanceId}")
    public ResponseEntity<Map<String, Object>> status(@PathVariable String processInstanceId) {
        Map<String, Object> variables = runtimeService.getVariables(processInstanceId);
        if (variables == null || variables.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Object> response = new HashMap<>(variables);
        response.put("processInstanceId", processInstanceId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/finished/{processInstanceId}")
    public ResponseEntity<Map<String, Object>> finishedProcess(@PathVariable String processInstanceId) {
        HistoricProcessInstance process = historyService
                .createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .finished()
                .singleResult();

        if (process == null) {
            return ResponseEntity.notFound().build();
        }

        List<HistoricVariableInstance> variables = historyService
                .createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .list();

        Map<String, Object> response = new HashMap<>();

        for (HistoricVariableInstance variable : variables) {
            response.put(
                    variable.getVariableName(),
                    variable.getValue()
            );
        }

        response.put("processInstanceId", process.getId());
        response.put("startTime", process.getStartTime());
        response.put("endTime", process.getEndTime());
        response.put("duration", process.getDurationInMillis());
        return ResponseEntity.ok(response);
    }
}