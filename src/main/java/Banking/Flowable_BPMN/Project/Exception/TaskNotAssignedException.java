package Banking.Flowable_BPMN.Project.Exception;

public class TaskNotAssignedException extends RuntimeException {
    public TaskNotAssignedException(String taskId, String supervisorId) {
    }
}
