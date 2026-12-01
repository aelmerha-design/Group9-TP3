package entityClasses;
import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;

/*******
 * <p> Title: LessonStatisticsTest Class. </p>
 * 
 * <p> LessonStatisticsTest performs 10 automated checks
 * to ensure that time and effort data is properly merged,
 * even in the event that a lesson instance or its fields
 * are invalid. </p>
 * 
 * <p> Each test method fulfills requirements specified in
 * the TP3 Testing Requirements and TP3 Testing Details
 * and Rationale documents.</p>
 * 
 * @author Landon Price
 */

public class LessonStatisticsTest {
	/** A dummy lesson for aggregation testing */
	private Lesson lesson1;
	/** A dummy lesson for aggregation testing */
	private Lesson lesson2;
	/** A dummy lesson for aggregation testing */
	private Lesson lesson3;
	
	/**
	 * Initializes three independent lesson instances with
	 * known time and effort data before each test.
	 * 
	 * <p> Fresh instances ensure that changes made during one test
	 * do not affect the results of other tests. </p>
	 */
	@Before
	public void setup() {
		lesson1 = new Lesson(
				1, 1, "Lesson A", "Problem", "Solution", "");
		lesson2 = new Lesson(
				2, 1, "Lesson B", "Problem", "Solution", "");
		lesson3 = new Lesson(
				3, 1, "Lesson C", "Problem", "Solution", "");
		
		lesson1.setTimeHours(4);
		lesson1.setEffortHours(6);
		
		lesson2.setTimeHours(8);
		lesson2.setEffortHours(12);
		
		lesson3.setTimeHours(6);
		lesson3.setEffortHours(9);
	}
	
	/**
     * Verifies that two instances produce correct
     * total and average time and effort statistics.
     * 
     * Requirements: 1.1, 2.1, 2.2, 2.3, 2.4
     */
    @Test
    public void combineTwoInstances() {
        LessonStatistics stats =
            LessonStatistics.summarize(
                List.of(lesson1, lesson2)
            );

        assertEquals(12, stats.getTotalTime(), 0.0001);
        assertEquals(18, stats.getTotalEffort(), 0.0001);
        assertEquals(6, stats.getAverageTime(), 0.0001);
        assertEquals(9, stats.getAverageEffort(), 0.0001);
    }
	
	/**
     * Verifies that aggregation works with more
     * than two lesson instances.
     * 
     * Requirements: 1.1, 2.1, 2.2, 2.3, 2.4
     */
    @Test
    public void combineThreeInstances() {
        LessonStatistics stats =
            LessonStatistics.summarize(
                List.of(lesson1, lesson2, lesson3)
            );

        assertEquals(18, stats.getTotalTime(), 0.0001);
        assertEquals(27, stats.getTotalEffort(), 0.0001);
        assertEquals(6, stats.getAverageTime(), 0.0001);
        assertEquals(9, stats.getAverageEffort(), 0.0001);
    }

    /**
     * Verifies that zero values are accepted and 
     * included correctly in the statistical calculations.
     *
     * Requirements: 1.1, 2.1, 2.2, 2.3, 2.4.
     */
    @Test
    public void combineZeroValues() {
        lesson1.setTimeHours(0);
        lesson1.setEffortHours(0);

        lesson2.setTimeHours(4);
        lesson2.setEffortHours(6);

        LessonStatistics stats =
            LessonStatistics.summarize(List.of(lesson1, lesson2));

        assertEquals(4, stats.getTotalTime(), 0.0001);
        assertEquals(6, stats.getTotalEffort(), 0.0001);
        assertEquals(2, stats.getAverageTime(), 0.0001);
        assertEquals(3, stats.getAverageEffort(), 0.0001);
    }

    /**
     * Verifies that aggregation produces consistent results
     * without modifying the original lesson records.
     *
     * Requirements: 3.1, 3.2.
     */
    @Test
    public void preserveOriginalData() {

        // Repeated aggregation should produce identical results.
        LessonStatistics first =
            LessonStatistics.summarize(List.of(lesson1, lesson2));

        LessonStatistics second =
            LessonStatistics.summarize(List.of(lesson1, lesson2));

        assertEquals(first.getTotalTime(),
                     second.getTotalTime(), 0.0001);
        assertEquals(first.getTotalEffort(),
                     second.getTotalEffort(), 0.0001);
        assertEquals(first.getAverageTime(),
                     second.getAverageTime(), 0.0001);
        assertEquals(first.getAverageEffort(),
                     second.getAverageEffort(), 0.0001);

        // Aggregation must not overwrite original experience field.
        assertEquals(4, lesson1.getTimeHours(), 0.0001);
        assertEquals(6, lesson1.getEffortHours(), 0.0001);
        assertEquals(8, lesson2.getTimeHours(), 0.0001);
        assertEquals(12, lesson2.getEffortHours(), 0.0001);
    }

    /**
     * Verifies that a null subset is rejected.
     *
     * Requirement: 1.2.
     */
    @Test
    public void rejectNullInput() {
        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(null)
        );
    }

    /**
     * Verifies that an empty subset is rejected.
     *
     * Requirement: 1.2.
     */
    @Test
    public void rejectEmptyInput() {
        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(List.of())
        );
    }

    /**
     * Verifies that fewer than two instances are rejected.
     *
     * Requirement: 1.3.
     */
    @Test
    public void rejectSingleInstance() {
        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(List.of(lesson1))
        );
    }

    /**
     * Verifies that a subset containing a null
     * lesson instance is rejected.
     *
     * Requirement: 1.2.
     */
    @Test
    public void rejectNullInstance() {
        List<Lesson> lessons =
            new ArrayList<>(Arrays.asList(
                lesson1, lesson2, null
            ));

        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(lessons)
        );
    }

    /**
     * Verifies that negative time measurements are rejected.
     *
     * Requirement: 1.4.
     */
    @Test
    public void rejectNegativeTime() {
        lesson2.setTimeHours(-2);

        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(List.of(lesson1, lesson2))
        );
    }

    /**
     * Verifies that negative effort measurements are rejected.
     *
     * Requirement: 1.4.
     */
    @Test
    public void rejectNegativeEffort() {
        lesson2.setTimeHours(2);
        lesson2.setEffortHours(-8);

        assertThrows(IllegalArgumentException.class, () ->
            LessonStatistics.summarize(List.of(lesson1, lesson2))
        );
    }
}
