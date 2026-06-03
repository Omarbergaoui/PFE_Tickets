package Banking.Flowable_BPMN.Project.Dto;

import Banking.Flowable_BPMN.Project.Enum.TicketType;

import java.util.Map;

public record TicketRequestDTO(
        String description,

        String customerName,

        String customerId,

        TicketType ticketType,

        Map<String, Object> variables
) {
}
