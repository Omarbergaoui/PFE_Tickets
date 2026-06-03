package Banking.Flowable_BPMN.Project.Delegate;

import Banking.Flowable_BPMN.Project.Enum.TicketType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;


@Component("routingDelegate")
@RequiredArgsConstructor
@Slf4j
public class RoutingDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {

        String ticketTypeStr = (String) execution.getVariable("type");

        TicketType ticketType = TicketType.valueOf(ticketTypeStr);

        String routingLevel = switch (ticketType) {

            case CARD_RENEWAL, ATM_INCIDENT -> "AGENT_L1";

            case DOUBLE_TRANSACTION -> "AGENT_L2";

            case ACCOUNT_BLOCKED -> "AGENT_L3";
        };

        execution.setVariable("routingLevel", routingLevel);
        execution.setVariable("currentLevel", routingLevel);

        log.info("[ROUTING] ticketType={} → routingLevel={}",
                ticketType,
                routingLevel);
    }
}
