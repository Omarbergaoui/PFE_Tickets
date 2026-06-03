package Banking.Flowable_BPMN.Project.Exception;


public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String userNotRegisteredInSystem) {
    }
}
