package model;

/** Emergency request: always processed first. */
public class EmergencyRequest extends Request {
    private static final long serialVersionUID = 1L;

    public EmergencyRequest(String id, Hospital h, String group, int units) {
        super(id, h, group, units);
    }

    @Override
    public int getPriority() { return 0; }

    @Override
    public String getType() { return "EMERGENCY"; }
}
