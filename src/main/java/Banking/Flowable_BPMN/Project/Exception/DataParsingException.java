package Banking.Flowable_BPMN.Project.Exception;

public class DataParsingException extends RuntimeException {
    public DataParsingException(String field, Throwable cause) {
        super("Échec du parsing du champ [" + field + "] : " + cause.getMessage());
    }
}