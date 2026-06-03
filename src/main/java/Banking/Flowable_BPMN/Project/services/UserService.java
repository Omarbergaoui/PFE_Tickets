package Banking.Flowable_BPMN.Project.services;


import Banking.Flowable_BPMN.Project.Dto.MeDto;
import Banking.Flowable_BPMN.Project.Dto.UpdateMeRequest;
import Banking.Flowable_BPMN.Project.Exception.NotAuthenticatedException;
import Banking.Flowable_BPMN.Project.Exception.UserNotFoundException;
import Banking.Flowable_BPMN.Project.Mapper.UserMapper;
import Banking.Flowable_BPMN.Project.Models.Admin;
import Banking.Flowable_BPMN.Project.Models.Agent;
import Banking.Flowable_BPMN.Project.Models.User;
import Banking.Flowable_BPMN.Project.Repositories.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public MeDto getCurrentUser() {
        String keycloakId = getKeycloakId();
        User user= userRepository.findByKeycloakId(keycloakId).orElseThrow(() -> new UserNotFoundException("User not registered in system"));

        if (user instanceof Agent agent) {
            return userMapper.toMeDto(agent);
        }

        if (user instanceof Admin admin) {
            return userMapper.toMeDto(admin);
        }
        return userMapper.toMeDto(user);
    }

    public void updateCurrentUser(UpdateMeRequest request) {

        String keycloakId = getKeycloakId();
        User user= userRepository.findByKeycloakId(keycloakId).orElseThrow(() -> new UserNotFoundException("User not registered in system"));

        if (request.firstName() != null) {
            user.setFirstName(request.firstName());
        }

        if (request.lastName() != null) {
            user.setLastName(request.lastName());
        }

        if (request.dateOfBirth() != null) {
            user.setDateOfBirth(request.dateOfBirth());
        }

        userRepository.save(user);
    }

    private String getKeycloakId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new NotAuthenticatedException("User not authenticated");
        }
        return jwt.getSubject();
    }
}