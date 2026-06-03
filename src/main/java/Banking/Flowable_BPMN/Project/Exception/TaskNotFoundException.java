package Banking.Flowable_BPMN.Project.Exception;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(String taskId) {
        super("Tâche introuvable : [" + taskId + "]");
    }
    public TaskNotFoundException(String taskId, String group) {
        super("Tâche [" + taskId + "] introuvable ou inaccessible pour le groupe [" + group + "]");
    }
}
