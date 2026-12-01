package entityClasses;
import java.util.function.Predicate;

public class LessonValidationTest {
	
	public static void main(String[] args) {
        testRequiredField("Title", Lesson::isValidTitle, 100);
        testRequiredField("Problem", Lesson::isValidProblem, 2000);
        testRequiredField("Solution", Lesson::isValidSolution, 2000);

        check(Lesson.isValidExperience(""), "Experience: empty");
        check(Lesson.isValidExperience(null), "Experience: null");
        check(Lesson.isValidExperience("a".repeat(1999)), "Experience: below limit");
        check(Lesson.isValidExperience("a".repeat(2000)), "Experience: at limit");
        check(!Lesson.isValidExperience("a".repeat(2001)), "Experience: above limit");
    }

    private static void testRequiredField(String field, Predicate<String> isValid, int limit) {
        check(isValid.test("a"), field + ": one character");
        check(isValid.test("a".repeat(limit - 1)), field + ": below limit");
        check(isValid.test("a".repeat(limit)), field + ": at limit");
        check(!isValid.test("a".repeat(limit + 1)), field + ": above limit");
        check(!isValid.test(""), field + ": empty");
        check(!isValid.test("   "), field + ": spaces only");
        check(!isValid.test(null), field + ": null");
    }

    private static void check(boolean passed, String testName) {
        if (passed) {
            System.out.println("PASS - " + testName);
        } else {
            System.out.println("FAIL - " + testName);
        }
    }
}
