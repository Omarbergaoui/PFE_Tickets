package Banking.Flowable_BPMN.Project.Models;

import Banking.Flowable_BPMN.Project.Enum.AgentGroup;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@DiscriminatorValue("AGENT")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Agent extends User {

    private String agency;

    @Enumerated(EnumType.STRING)
    private AgentGroup position;
}
