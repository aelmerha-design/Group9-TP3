package guiLessons;
import static org.junit.Assert.*;
import java.nio.file.Files;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import applicationMain.FoundationsMain;
import database.Database;
import entityClasses.Lesson;
import entityClasses.User;

/**
 * this tests Epic 2 search terms.
 */
public class SearchTermTests {

    /** Separate database used by these tests. */
    private static Database database;

    /** Curator who saves the search terms. */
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
                Files.createTempDirectory("search-term-tests").toString());
        database = FoundationsMain.database;
        database.connectToDatabase();
    }

    /**
     * this creates the users and a lesson with no search terms before each test.
     * @throws Exception if lesson creation fails
     */
    @Before
    public void prepareLesson() throws Exception {
        curator = new User();
        curator.setCuratorRole(true);

        contributor = new User();
        contributor.setRole1User(true);
        contributor.setIdUser(1);

        Lesson lesson = new Lesson(0, 1, "JavaFX will not start", "The window does not open", "Add the VM arguments", "");
        lessonId = database.createLesson(lesson);
    }

    /** this tests Lesson.isValidSearchTerms accepts 2 and 40 character terms. */
    @Test
    public void validTerms() {
        assertTrue(Lesson.isValidSearchTerms("UI, " + "t".repeat(40)));
        assertTrue(Lesson.isValidSearchTerms(""));
    }

    /** this tests Lesson.isValidSearchTerms rejects short, long, repeated, and 11 terms. */
    @Test
    public void invalidTerms() {
        assertFalse(Lesson.isValidSearchTerms("J"));
        assertFalse(Lesson.isValidSearchTerms("t".repeat(41)));
        assertFalse(Lesson.isValidSearchTerms("module path, Module Path"));
        assertFalse(Lesson.isValidSearchTerms("a1, a2, a3, a4, a5, a6, a7, a8, a9, a10, a11"));
    }

    /**
     * this tests ModelLessons.saveSearchTerms rejects contributors.
     * @throws Exception if the test fails
     */
    @Test(expected = SecurityException.class)
    public void contributorCannotSave() throws Exception {
        ModelLessons.saveSearchTerms(lessonId, "run configuration", contributor);
    }

    /**
     * this tests ModelLessons.saveSearchTerms and Database.updateSearchTerms.
     * @throws Exception if the test fails
     */
    @Test
    public void curatorSavesTerms() throws Exception {
        assertEquals("", ModelLessons.saveSearchTerms(lessonId, "run configuration", curator));
        assertEquals("run configuration", database.readLesson(lessonId).getSearchTerms());
        assertFalse(ModelLessons.saveSearchTerms(lessonId, "J", curator).isEmpty());
        assertEquals("run configuration", database.readLesson(lessonId).getSearchTerms());
    }

    /**
     * this tests LessonList.searchByKeyword finds a lesson by its search terms.
     * @throws Exception if the test fails
     */
    @Test
    public void searchUsesTerms() throws Exception {
        ModelLessons.saveSearchTerms(lessonId, "run configuration", curator);
        boolean found = false;
        for (Lesson lesson : database.readAllLessons().searchByKeyword("RUN CONFIGURATION").getLessons()) {
            if (lesson.getId() == lessonId) found = true;
        }
        assertTrue(found);
    }

    /**
     * this tests LessonAIService.suggestSearchTerms rejects a blank title.
     * @throws Exception if the test fails
     */
    @Test(expected = IllegalArgumentException.class)
    public void aiRejectsBlankTitle() throws Exception {
        LessonAIService.suggestSearchTerms(" ", "Problem");
    }

    /** this closes the test database. */
    @AfterClass
    public static void closeDatabase() {
        database.closeConnection();
    }
}
