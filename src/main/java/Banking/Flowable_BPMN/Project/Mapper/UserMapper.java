package Banking.Flowable_BPMN.Project.Mapper;

import Banking.Flowable_BPMN.Project.Dto.MeDto;
import Banking.Flowable_BPMN.Project.Models.Admin;
import Banking.Flowable_BPMN.Project.Models.Agent;
import Banking.Flowable_BPMN.Project.Models.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "role", expression = "java(mapRole(user))")
    MeDto toMeDto(User user);

    default String mapRole(User user) {
        if (user instanceof Admin) return "ADMIN";
        if (user instanceof Agent) return "AGENT";
        return "USER";
    }

    default MeDto toMeDto(Agent agent) {
        return new MeDto(
                agent.getUserName(),
                agent.getFirstName(),
                agent.getLastName(),
                agent.getEmail(),
                agent.getPhoneNumber(),
                "AGENT",
                agent.getAgency(),
                agent.getPosition().name(),
                null,
                null
        );
    }

    default MeDto toMeDto(Admin admin) {
        return new MeDto(
                admin.getUserName(),
                admin.getFirstName(),
                admin.getLastName(),
                admin.getEmail(),
                admin.getPhoneNumber(),
                "ADMIN",
                null,
                null,
                admin.getDepartment().name(),
                admin.getSuperAdmin()
        );
    }
}
