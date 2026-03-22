package wrathbrasil.repositories.exeptions;

public class UsernameAlreadyExistsException extends RuntimeException {
    public UsernameAlreadyExistsException(String msg) { super(msg); }
}
