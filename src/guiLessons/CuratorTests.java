package guiLessons;
import static org.junit.Assert.*;
import java.nio.file.Files;
import java.util.List;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import applicationMain.FoundationsMain;
import database.Database;
import entityClasses.Lesson;
import entityClasses.User;

/**
 * Tests Epic 3 curator saving permissions, stastics, visibility, and Epic 6
 *  lesson and field locking.
 * 
 */
public class CuratorTests {

    /** Separate database used by these tests. */
    private static Database database;

    /** Curator requesting visibility and lock changes. */
    private User curator;

    /** Contributor who owns the test lesson. */
    private User contributor;

    /** ID of the lesson created before each test. */
    private int lessonId;

    /**
     * this opens the test database.
     * @throws Exception if setup fails
     */
    @BeforeClass
    public static void openDatabase() throws Exception {
        // Keep test lessons separate from the application's saved lessons.
        System.setProperty("user.home",
                Files.createTempDirectory("curator-tests").toString());

        database = FoundationsMain.database;
        database.connectToDatabase();
    }

    /**
     * this creates the users and an unlocked lesson before each test.
     * @throws Exception if lesson creation fails
     */
    @Before
    public void prepareLesson() throws Exception {
        curator = new User();
        curator.setRole2User(true);

        contributor = new User();
        contributor.setRole1User(true);
        contributor.setIdUser(1);

        Lesson lesson = new Lesson(0, 1, "Title", "Problem", "Solution", "");
        lessonId = database.createLesson(lesson);
    }

    /** this tests User's mapping between Role2 and the curator role. */
    @Test
    public void role2IsCurator() {
        assertTrue(curator.getCuratorRole());

        curator.setCuratorRole(false);
        assertFalse(curator.getNewRole2());

        curator.setCuratorRole(true);
        assertTrue(curator.getNewRole2());
    }

    /**
     * this tests ModelLessons.readLessons for curator and contributor access.
     * @throws Exception if reading fails
     */
    @Test
    public void curatorReadsLessons() throws Exception {
        Lesson other = new Lesson(0, 2, "Other title", "Problem", "Solution", "");
        int otherId = database.createLesson(other);

        boolean foundOther = false;
        for (Lesson lesson : ModelLessons.readLessons(curator).getLessons()) {
            if (lesson.getId() == otherId) {
                foundOther = true;
            }
        }
        assertTrue(foundOther);

        for (Lesson lesson : ModelLessons.readLessons(contributor).getLessons()) {
            assertEquals(1, lesson.getOwnerId());
        }
    }

    /**
     * this tests ModelLessons.toggleLock for all four fields and denied requests.
     * @throws Exception if a database operation fails
     */
    @Test
    public void fieldLocks() throws Exception {
        for (ModelLessons.LessonField field : ModelLessons.LessonField.values()) {
            ModelLessons.toggleLock(lessonId, field, curator);
        }

        Lesson saved = database.readLesson(lessonId);
        assertTrue(saved.isTitleLocked());
        assertTrue(saved.isProblemLocked());
        assertTrue(saved.isSolutionLocked());
        assertTrue(saved.isExperienceLocked());

        for (ModelLessons.LessonField field : ModelLessons.LessonField.values()) {
            assertThrows(SecurityException.class, () ->
                    ModelLessons.toggleLock(lessonId, field, contributor));
        }

        for (ModelLessons.LessonField field : ModelLessons.LessonField.values()) {
            ModelLessons.toggleLock(lessonId, field, curator);
        }
        assertFalse(database.readLesson(lessonId).hasAnyLock());
    }

    /**
     * this tests whole-lesson locking and contributor edit/delete protection.
     * @throws Exception if a database operation fails
     */
    @Test
    public void wholeLessonLock() throws Exception {
        ModelLessons.setLessonsLocked(List.of(lessonId), true, curator);
        assertTrue(database.readLesson(lessonId).isLocked());

        Lesson changed = database.readLesson(lessonId);
        changed.setTitle("Changed title");

        assertThrows(SecurityException.class, () ->
                ModelLessons.updateLesson(changed, contributor));
        assertEquals("Title", database.readLesson(lessonId).getTitle());

        assertThrows(SecurityException.class, () ->
                ModelLessons.deleteLesson(lessonId, contributor));
        assertNotNull(database.readLesson(lessonId));

        ModelLessons.setLessonsLocked(List.of(lessonId), false, curator);

        assertThrows(SecurityException.class, () ->
                ModelLessons.setLessonsLocked(List.of(lessonId), true, contributor));
        assertFalse(database.readLesson(lessonId).isLocked());

        assertTrue(ModelLessons.deleteLesson(lessonId, contributor));
        assertNull(database.readLesson(lessonId));
    }

    /**
     * this tests edits to locked and unlocked fields and deletion with a field lock.
     * @throws Exception if a database operation fails
     */
    @Test
    public void contributorFieldEdits() throws Exception {
        ModelLessons.toggleLock(lessonId, ModelLessons.LessonField.TITLE, curator);

        Lesson lockedEdit = database.readLesson(lessonId);
        lockedEdit.setTitle("Changed title");
        assertThrows(SecurityException.class, () ->
                ModelLessons.updateLesson(lockedEdit, contributor));

        Lesson unlockedEdit = database.readLesson(lessonId);
        unlockedEdit.setProblem("Updated problem");
        assertTrue(ModelLessons.updateLesson(unlockedEdit, contributor));

        Lesson saved = database.readLesson(lessonId);
        assertEquals("Title", saved.getTitle());
        assertEquals("Updated problem", saved.getProblem());
        assertTrue(saved.isTitleLocked());

        assertThrows(SecurityException.class, () ->
                ModelLessons.deleteLesson(lessonId, contributor));

        ModelLessons.toggleLock(lessonId, ModelLessons.LessonField.TITLE, curator);
        assertTrue(ModelLessons.deleteLesson(lessonId, contributor));
    }

    /**
     * this tests saved statistics, visibility changes, and contributor access.
     * @throws Exception if a database operation fails
     */
    @Test
    public void statisticsVisibility() throws Exception {
        // for this, example results stand in for the calculations owned by Epic 4.
        assertTrue(database.updateLessonStatistics(lessonId, 4, 8));

        Lesson saved = database.readLesson(lessonId);
        assertEquals("", ModelLessons.statisticsText(saved, contributor));

        saved = ModelLessons.setStatsVisible(lessonId, true, curator);
        assertTrue(saved.isStatsVisible());
        assertEquals(4, saved.getCombinedTimeHours(), 0.001);
        assertEquals(8, saved.getCombinedEffortHours(), 0.001);
        assertEquals("Combined time: 4.0 hours | Combined effort: 8.0 person-hours",
                ModelLessons.statisticsText(saved, contributor));

        User otherContributor = new User();
        otherContributor.setIdUser(2);
        assertEquals("", ModelLessons.statisticsText(saved, otherContributor));

        assertThrows(SecurityException.class, () ->
                ModelLessons.setStatsVisible(lessonId, false, contributor));
        assertTrue(database.readLesson(lessonId).isStatsVisible());

        saved = ModelLessons.setStatsVisible(lessonId, false, curator);
        assertFalse(saved.isStatsVisible());
        assertEquals("", ModelLessons.statisticsText(saved, contributor));
        assertFalse(ModelLessons.statisticsText(saved, curator).isEmpty());
    }
    
    /** Tests Epic 3 saving revised lesson text as a curator
     * @throws Exception if a database operation fails
     */
    @Test 
    public void curatorUpdatesAnotherUsersLesson() throws Exception {
    	curator.setIdUser(2);
    	
    	Lesson changed = database.readLesson(lessonId);
    	changed.setProblem("The database settings were incorrect.");
    	
    	assertTrue(ModelLessons.updateLesson(changed, curator));
    	Lesson saved = database.readLesson(lessonId);
    	assertEquals("The database settings were incorrect.", saved.getProblem());
    	assertEquals(1, saved.getOwnerId());
    	assertEquals("Title", saved.getTitle());
    	assertEquals("Solution", saved.getSolution());
    }
    
    /**
     * Tests that contributors cannot update another users lesson
     * @throws Exception if a database operation fails
     */
      @Test
      public void contributorCannotUpdateAnotherUsersLesson() throws Exception {
    	  User otherContributor = new User();
    	  otherContributor.setRole1User(true);
    	  otherContributor.setIdUser(2);
    	  
    	  Lesson changed = database.readLesson(lessonId);
    	  changed.setProblem("Unauthorized change");
    	  
    	assertThrows(SecurityException.class, ()->
    	  ModelLessons.updateLesson(changed, otherContributor));
    	
    	assertEquals("Problem", database.readLesson(lessonId).getProblem());
      }
      
    	  
    
    	
    

    /** this closes the test database. */
    @AfterClass
    public static void closeDatabase() {
        database.closeConnection();
    }
}