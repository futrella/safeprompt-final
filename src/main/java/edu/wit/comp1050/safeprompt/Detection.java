package edu.wit.comp1050.safeprompt;

//One piece of private information found in a prompt
public class Detection {

    private String type;        // "SSN", "PHONE", "CARD", "EMAIL" or "CUSTOM"
    private String text;        // the exact text that was found
    private String risk;        // "HIGH" or "MEDIUM"
    private boolean accepted;   // true = remove it, false = the user said it's a false alarm

    public Detection(String type, String text, String risk) {
        this.type = type;
        this.text = text;
        this.risk = risk;
        this.accepted = true;
    }

    public String getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public String getRisk() {
        return risk;
    }

    public boolean isAccepted() {
        return accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    //What replaces this text in the safe prompt, for example [EMAIL]
    public String getPlaceholder() {
        return "[" + type + "]";
    }

    @Override
    public String toString() {
        return risk + "  " + type + ": " + text;
    }
}
