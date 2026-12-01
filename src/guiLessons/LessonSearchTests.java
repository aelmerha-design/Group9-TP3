package guiLessons;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;
import entityClasses.Lesson;
import entityClasses.LessonList;

/**
 * Tests keyword matching in LessonList.searchByKeyword.
 * 
 */

public class LessonSearchTests {
	
	private LessonList lessons;
	
	
	/** Create two lessons without using the database. */
	
	@Before
	
	public void setUp() {
	 lessons = new LessonList();
	 lessons.addLesson(new Lesson(1, 1, "Database connection", "The server rejected the login",
			 "Reset the credentials", "Check configuration before submission"));
	 
	 lessons.addLesson(new Lesson(2, 2, "Team meetings", "Tasks were unclear",
			 "Assign responsibilities", "Discuss progress weekly."));
}
	/** Check if a keyword in the title returns the matching lesson */
	@Test
	public void searchTitle() {
		LessonList results = lessons.searchByKeyword("Database");
		
		assertEquals(1, results.getLessons().size());
		assertNotNull(results.getLesson(1));
	}
	
	
	/** Checks matching in problem, solution and experience fields. */
	@Test
	public void searchLessonDetails() {
	 for (String keyword : new String[] {
		 "rejected", "credentials" , "submission" }) {
		  LessonList results = lessons.searchByKeyword(keyword);
		  assertEquals(1, results.getLessons().size());
		  assertNotNull(results.getLesson(1));
	 }
	}
	 
	 /** Check if an unmatched keyword returns an empty result. */
	 @Test
	 public void searchNoMatches() {
		 assertTrue(lessons.searchByKeyword("happy").getLessons().isEmpty());
	 }
	 
	 @Test
	 public void searchEmptyKeyword() {
		 assertEquals(2, lessons.searchByKeyword("").getLessons().size());
	 }
	 
	 @Test
	 public void searchDoesNotChangeOriginalList() {
		 LessonList results = lessons.searchByKeyword("Database");
		 results.removeLesson(1);
		 
		 assertEquals(2, lessons.getLessons().size());
		 assertNotNull(lessons.getLesson(1));
		 assertNotNull(lessons.getLesson(2));
	 }
	 
	 /** check matching with uppercase text and spaces */
	 @Test
	 public void searchIgnoreCaseAndSpaces() {
		 LessonList results = lessons.searchByKeyword(" DATABASE ");
		 assertEquals(1, results.getLessons().size());
		 assertNotNull(results.getLesson(1));
	 }
	 }
	
	 
	 
		 
	
