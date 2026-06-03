package Banking.Flowable_BPMN.Project.Repositories;
import Banking.Flowable_BPMN.Project.Models.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    Optional<Admin> findByEmail(String email);
    Optional<Admin> findByKeycloakId(String keycloakId);
}