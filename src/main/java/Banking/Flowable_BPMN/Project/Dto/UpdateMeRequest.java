package Banking.Flowable_BPMN.Project.Dto;

import java.time.LocalDate;

public record UpdateMeRequest(
        String firstName,
        String lastName,
        LocalDate dateOfBirth
) {}