package Banking.Flowable_BPMN.Project.Exception;

public class UnauthorizedAgentException extends RuntimeException {
    public UnauthorizedAgentException(String agentId, String taskId) {
    }
}
