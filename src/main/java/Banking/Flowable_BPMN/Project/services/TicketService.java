package Banking.Flowable_BPMN.Project.services;

import Banking.Flowable_BPMN.Project.Dto.TicketRequestDTO;
import lombok.RequiredArgsConstructor;
import org.flowable.engine.RuntimeService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final RuntimeService runtimeService;

    public String startProcess(TicketRequestDTO req) {

        Map<String, Object> vars = new HashMap<>();
        vars.put("customerData", req.variables());
        vars.put("description",    req.description());
        vars.put("type",    req.ticketType().name());
        vars.put("customerName",   req.customerName());
        vars.put("customerNumber",     req.customerId());

        return runtimeService.startProcessInstanceByKey("genericTicketProcess", vars).getId();
    }
}