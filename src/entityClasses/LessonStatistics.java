package entityClasses;
import java.util.List;

/*******
 * <p> Title: LessonStatistics Class. </p>
 * 
 * <p> LessonStatistics provides statistical summaries 
 * of time and effort data from multiple lessons learned. </p>
 * 
 * <p> Supports the Curator's responsibility to merge experience 
 * information from multiple lesson instances. </p>
 * 
 * @author Landon Price
 */


public class LessonStatistics {
	/** The number of lesson instances */
	private final int instanceCount;
	/** The total time in hours across all instances */
	private final double totalTime;
	/** The total effort in person-hours across all instances */
	private final double totalEffort;
	/** The average time in hours */
	private final double averageTime;
	/** The average effort in person-hours */
	private final double averageEffort;
	
	/**
	 * Creates a summary containing the calculated statistics
	 * 
	 * @param count the number of lesson instances
	 * @param time total in hours
	 * @param effort total in person-hours
	 */
	private LessonStatistics(int count, double time, double effort) {
		this.instanceCount = count;
		this.totalTime = time;
		this.totalEffort = effort;
		this.averageTime = time / count;
		this.averageEffort = effort / count;
	}
	
	/**
	 * Combines time and effort information from two or more 
	 * lesson instances.
	 * 
	 * Validates the supplied lessons before calculating
	 * statistical summaries. The original records are
	 * not modified during aggregation.
	 * 
	 * @param lessons instances to aggregate
	 * @return calculated statistics including total
	 * 		   and average time and effort
	 * @throws IllegalArgumentException if the subset
	 * 		   is null, contains fewer than two instances, or
	 * 		   contains negative or non-finite data
	 */
	public static LessonStatistics summarize(List<Lesson> lessons) {
		if (lessons == null || lessons.size() < 2) {
			// Reject any subset with less than two instances, including null subsets.
			throw new IllegalArgumentException("At least two lesson instances are required.");
		}
		
		double totalTime = 0;
		double totalEffort = 0;
		
		for (Lesson lesson : lessons) {
			// Reject null instances, as they cannot provide a proper calculation.
			if (lesson == null) {
				throw new IllegalArgumentException("Lesson instances cannot be null.");
			}
			
			double time = lesson.getTimeHours();
			double effort = lesson.getEffortHours();
			
			// Reject infinite, NaN, or negative values, as they cannot provide a proper calculation.
			if (!Double.isFinite(time) || !Double.isFinite(effort) || time < 0 || effort < 0) {
				throw new IllegalArgumentException("Time and effort must be finite and non-negative.");
			}
			
			totalTime += time;
			totalEffort += effort;
		}
		
		// It's not realistic, but it's technically possible for the total to overflow.
		if (!Double.isFinite(totalTime) || !Double.isFinite(totalEffort)) {
			throw new IllegalArgumentException("Aggregated values exceed the supported range.");
		}
		
		return new LessonStatistics(lessons.size(), totalTime, totalEffort);
	}
	
	/** @return number of lesson instances */
	public int getInstanceCount() {
		return instanceCount;
	}
	
	/** @return total time in hours */
	public double getTotalTime() {
		return totalTime;
	}
	
	/** @return total effort in person-hours */
	public double getTotalEffort() {
		return totalEffort;
	}
	
	/** @return average time in hours */
	public double getAverageTime() {
		return averageTime;
	}
	
	/** @return average effort in person-hours */
	public double getAverageEffort() {
		return averageEffort;
	}
}
