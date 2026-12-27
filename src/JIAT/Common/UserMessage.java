package JIAT.Common;

/** A problem that can be shown to the person using the app exactly as written. */
public class UserMessage extends Exception {

    public UserMessage(String message) {
        super(message);
    }

    public UserMessage(String message, Throwable cause) {
        super(message, cause);
    }
}
