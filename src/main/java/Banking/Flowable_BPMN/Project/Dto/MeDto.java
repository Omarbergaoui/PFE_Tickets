package Banking.Flowable_BPMN.Project.Dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MeDto(
        String userName,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,

        String role,

        String agency,
        String position,

        String department,
        Boolean superAdmin
) {
}
