package m4;

import java.util.ArrayList;
import java.util.List;

/** Minimal assertion collector: prints every check and the final verdict. */
final class Checks {

    private final List<String> failures = new ArrayList<>();
    private int passed;

    void check(String id, String what, boolean condition, String detail) {
        if (condition) {
            passed++;
            System.out.println("PASS " + id + " " + what + (detail.isEmpty() ? "" : " [" + detail + "]"));
        } else {
            failures.add(id + " " + what + " [" + detail + "]");
            System.out.println("FAIL " + id + " " + what + " [" + detail + "]");
        }
    }

    void equal(String id, String what, Object expected, Object actual) {
        check(id, what, java.util.Objects.equals(expected, actual),
                "expected=" + expected + " actual=" + actual);
    }

    /** Paired counter-check: the property must fail for the wrong input. */
    void counterCheck(String id, String what, boolean wrongCaseHolds) {
        check(id + "-CC", what + " (counter-check: the wrong input is rejected)",
                !wrongCaseHolds, "wrong input accepted=" + wrongCaseHolds);
    }

    int report() {
        System.out.println();
        System.out.println("checks passed=" + passed + " failed=" + failures.size());
        for (String failure : failures) {
            System.out.println("FAILED " + failure);
        }
        return failures.isEmpty() ? 0 : 1;
    }
}
