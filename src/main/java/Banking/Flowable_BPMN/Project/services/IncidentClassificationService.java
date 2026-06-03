package Banking.Flowable_BPMN.Project.services;
import Banking.Flowable_BPMN.Project.Enum.IncidentType;
import Banking.Flowable_BPMN.Project.Enum.TicketPriority;
import Banking.Flowable_BPMN.Project.Enum.TicketType;
import org.springframework.stereotype.Service;

@Service
public class IncidentClassificationService {

    public IncidentType classify(String type) {

        TicketType ticketType = parseType(type);

        return switch (ticketType) {
            case CARD_RENEWAL    -> IncidentType.BASIC;
            case ATM_INCIDENT    -> IncidentType.TECHNICAL;
            case DOUBLE_TRANSACTION -> IncidentType.TECHNICAL;
            case ACCOUNT_BLOCKED -> IncidentType.ADVANCED;
            default              -> IncidentType.BASIC;
        };
    }

    public TicketPriority determinePriority(IncidentType incidentType) {
        return switch (incidentType) {
            case ADVANCED -> TicketPriority.HIGH;
            case TECHNICAL -> TicketPriority.MEDIUM;
            default -> TicketPriority.LOW;
        };
    }

    private TicketType parseType(String type) {
        try {
            return TicketType.valueOf(type);
        } catch (Exception e) {
            return null;
        }
    }
}