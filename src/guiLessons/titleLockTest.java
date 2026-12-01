package guiLessons;

import java.nio.file.Files;
import java.sql.SQLException;
import applicationMain.FoundationsMain;
import database.Database;
import entityClasses.Lesson;
import entityClasses.User;

/*******
 * <p> Title: titleLockTest </p>
 * <p> Description: this tests who can lock a lesson title </p>
 * @author Ahmad El-Merhaby
 */
public class titleLockTest {

    private static int numPassed = 0;
    private static int numFailed = 0;

    /*******
     * <p> Method: main(String[] args) </p>
     * <p> Description: this will run the title lock tests using a separate database </p>
     * @param args unused command-line arguments
     * @throws Exception if the test setup or a database operation fails
     */
    public static void main(String[] args) throws Exception {
        // H2 uses the home folder so this one points it to a temporary folder to protect the existing lessons
        System.setProperty("user.home", Files.createTempDirectory("title-lock-test").toString());

        Database d = FoundationsMain.database;
        d.connectToDatabase();

        try {
            User contributor = new User();
            contributor.setIdUser(1);
            contributor.setRole1User(true);

            User curator = new User();
            curator.setCuratorRole(true);

            Lesson lesson = new Lesson(0, 1, "Title", "Problem", "Solution", "");
            int iD = d.createLesson(lesson);

            System.out.println("Title Lock Testing Automation");
            performTestCase(1, "Contributor cannot lock their lesson title",
                    testTitleLock(d, iD, contributor, false));
            performTestCase(2, "Curator can lock a lesson title",
                    testTitleLock(d, iD, curator, true));

            System.out.println("\nNumber of tests passed: " + numPassed);
            System.out.println("Number of tests failed: " + numFailed);
        } finally {
            d.closeConnection();
        }
    }

    /*******
     * <p> Method: testTitleLock(Database database, int lessonId, User user, boolean shouldLock) </p>
     * <p> Description: this checks the permission decision as well as the saved title lock </p>
     * @param db the test database
     * @param iD the lesson to lock
     * @param user the user requesting the lock
     * @param shouldLock whether the request should succeed
     * @return true if the request and saved lock match the expected result
     * @throws SQLException if the database operation fails
     */
    private static boolean testTitleLock(Database db, int iD, User user,
            boolean shouldLock) throws SQLException {
        boolean allowed = true;
        try {
            ModelLessons.toggleLock(iD, ModelLessons.LessonField.TITLE, user);
        } catch (SecurityException expected) {
            allowed = false;
        }

        // this reads the saved lesson to make sure that the request had the expected effect
        Lesson saved = db.readLesson(iD);
        return allowed == shouldLock && saved.isTitleLocked() == shouldLock;
    }

    /*******
     * <p> Method: performTestCase(int testCase, String description, boolean passed) </p>
     * <p> Description: Prints the result and updates the test totals. </p>
     * @param tC the test number
     * @param d the behavior being tested
     * @param p whether the test passed
     */
    private static void performTestCase(int tC, String d, boolean p) {
        if (p) {
            numPassed++;
            System.out.println("PASS-Test " + tC + "-" + d);
        } else {
            numFailed++;
            System.out.println("FAIL-Test " + tC + "-" + d);
        }
    }
}