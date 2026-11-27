package model;

/** Routine request: processed after emergencies. */
public class RoutineRequest extends Request {
    private static final long serialVersionUID = 1L;

    public RoutineRequest(String id, Hospital h, String group, int units) {
        super(id, h, group, units);
    }

    @Override
    public int getPriority() { return 1; }

    @Override
    public String getType() { return "ROUTINE"; }
}
