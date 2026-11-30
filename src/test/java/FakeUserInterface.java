import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class FakeUserInterface implements UserInterface {
    private final String username;
    private final List<String> sentMessages = new ArrayList<>();
    private ActionType lastCallbackPrefix;
    private List<String> lastButtonTexts;
    private String lastContext;

    public FakeUserInterface(String username) {
        this.username = username;
    }

    @Override
    public void sendMessage(String message) {
        sentMessages.add(message);
    }

    @Override
    public void sendMessageWithButtons(String message, List<String> buttonTexts, ActionType action, String context) {
        sentMessages.add(message);
        this.lastButtonTexts = buttonTexts;
        this.lastCallbackPrefix = action;
        this.lastContext = context;
    }

    @Override
    public String getUsername() {
        return username;
    }

    public List<String> getSentMessages() { return sentMessages; }

    public String getLastMessage() {
        return sentMessages.isEmpty() ? null : sentMessages.get(sentMessages.size() - 1);
    }

    public boolean hasMessageContaining(String substring) {
        return sentMessages.stream().anyMatch(m -> m.contains(substring));
    }

    public void clear() {
        sentMessages.clear();
        lastButtonTexts = null;
        lastCallbackPrefix = null;
        lastContext = null;
    }

    public ActionType getLastCallbackPrefix() { return lastCallbackPrefix; }
    public List<String> getLastButtonTexts() { return lastButtonTexts; }
}