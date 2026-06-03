package Banking.Flowable_BPMN.Project.Repositories;


import Banking.Flowable_BPMN.Project.Models.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Optional<Agent> findByEmail(String email);

    Optional<Agent> findByKeycloakId(String keycloakId);
}