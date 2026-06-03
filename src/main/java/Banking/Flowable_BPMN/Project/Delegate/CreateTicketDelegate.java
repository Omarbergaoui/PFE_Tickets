package Banking.Flowable_BPMN.Project.Delegate;

import Banking.Flowable_BPMN.Project.Enum.IncidentType;
import Banking.Flowable_BPMN.Project.Enum.TicketPriority;
import Banking.Flowable_BPMN.Project.services.IncidentClassificationService;
import Banking.Flowable_BPMN.Project.services.KpiSseEmitterService;
import Banking.Flowable_BPMN.Project.services.TicketKpiService;
import lombok.RequiredArgsConstructor;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;
import java.time.LocalDateTime;
import java.util.UUID;

@Component("createTicketDelegate")
@RequiredArgsConstructor
@Slf4j
public class CreateTicketDelegate implements JavaDelegate {

    private final IncidentClassificationService classificationService;
    private final KpiSseEmitterService kpiSseEmitterService;
    private final TicketKpiService ticketKpiService;

    @Override
    public void execute(DelegateExecution execution) {

        String clientId = (String) execution.getVariable("customerNumber");

        String type = (String) execution.getVariable("type");

        IncidentType incidentType = classificationService.classify(type);
        TicketPriority ticketPriority = classificationService.determinePriority(incidentType);

        String ticketId = "INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        execution.setVariable("ticketId", ticketId);

        execution.setVariable("incidentType",  incidentType.name());

        execution.setVariable("ticketPriority",ticketPriority.name());

        execution.setVariable("ticketStatus", "OPEN");

        execution.setVariable("createdAt", LocalDateTime.now().toString());

        kpiSseEmitterService.notifyAll(ticketKpiService);
        kpiSseEmitterService.notifyAllStatus(ticketKpiService);
        kpiSseEmitterService.notifyAllPriority(ticketKpiService);

        log.info(
                "[TICKET CREATED] clientId={} incidentType={}",
                clientId,
                incidentType
        );
    }
}