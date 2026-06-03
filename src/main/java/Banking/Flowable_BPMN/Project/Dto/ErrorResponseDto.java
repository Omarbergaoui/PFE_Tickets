package Banking.Flowable_BPMN.Project.Dto;

import java.time.LocalDateTime;

public record ErrorResponseDto(

        String code,

        String message,

        int status,

        String path,

        LocalDateTime timestamp

) {
}