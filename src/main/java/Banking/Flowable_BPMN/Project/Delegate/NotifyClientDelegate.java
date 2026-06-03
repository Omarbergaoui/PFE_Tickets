package Banking.Flowable_BPMN.Project.Delegate;


import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Component("notifyClientDelegate")
public class NotifyClientDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {

        String clientId = (String) execution.getVariable("clientId");
        execution.setVariable("ticketStatus", "RESOLVED");

        System.out.println("📩 Notification envoyée au client : " + clientId);
    }
}