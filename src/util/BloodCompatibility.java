package util;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Central place for ABO/Rh compatibility rules. */
public final class BloodCompatibility {
    public static final List<String> ALL_GROUPS =
            Arrays.asList("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    /** recipient group -> donor groups that can be given, exact match first. */
    private static final Map<String, List<String>> SUITABLE = new HashMap<>();

    static {
        SUITABLE.put("O-",  Arrays.asList("O-"));
        SUITABLE.put("O+",  Arrays.asList("O+", "O-"));
        SUITABLE.put("A-",  Arrays.asList("A-", "O-"));
        SUITABLE.put("A+",  Arrays.asList("A+", "A-", "O+", "O-"));
        SUITABLE.put("B-",  Arrays.asList("B-", "O-"));
        SUITABLE.put("B+",  Arrays.asList("B+", "B-", "O+", "O-"));
        SUITABLE.put("AB-", Arrays.asList("AB-", "A-", "B-", "O-"));
        SUITABLE.put("AB+", Arrays.asList("AB+", "AB-", "A+", "A-", "B+", "B-", "O+", "O-"));
    }

    private BloodCompatibility() { }

    public static boolean isValidGroup(String group) {
        return group != null && SUITABLE.containsKey(group.trim().toUpperCase());
    }

    public static String normalize(String group) {
        return group == null ? "" : group.trim().toUpperCase();
    }

    /** Groups usable for the recipient, exact group first. */
    public static List<String> suitableDonorGroups(String recipientGroup) {
        return SUITABLE.getOrDefault(normalize(recipientGroup), List.of());
    }

    public static boolean canReceive(String recipientGroup, String donorGroup) {
        return suitableDonorGroups(recipientGroup).contains(normalize(donorGroup));
    }
}
