package database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import entityClasses.User;
import entityClasses.Lesson;
import entityClasses.LessonList;

/*******
 * <p> Title: Database Class. </p>
 * 
 * <p> Description: This is an in-memory database built on H2.  Detailed documentation of H2 can
 * be found at https://www.h2database.com/html/main.html (Click on "PDF (2MB)" on the l3ft side
 * of the page under the heading "Reference" for a PDF of 438 pages.)  This class leverages H2
 * and provides numerous special supporting methods.
 * </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Lynn Robert Carter
 * 
 * @version 2.00		2025-04-29 Updated and expanded from the version produce by Pravalika 
 * 							Mukkiri and Ishwarya Hidkimath Basavaraj
 * @version 2.01		2025-12-17 Minor updates for Spring 2026
 */

/*
 * The Database class is responsible for establishing and managing the connection to the database,
 * and performing operations such as user registration, login validation, handling invitation 
 * codes, and numerous other database related functions.
 */
public class Database {

	// JDBC driver name and database URL 
	static final String JDBC_DRIVER = "org.h2.Driver";   
	static final String DB_URL = "jdbc:h2:~/TP2Database";  

	//  Database credentials 
	static final String USER = "sa"; 
	static final String PASS = ""; 

	//  Shared variables used within this class
	private Connection connection = null;		// Singleton to access the database 
	private Statement statement = null;			// The H2 Statement is used to construct queries
	
	// These are the easily accessible attributes of the currently logged-in user
	// This is only useful for single user applications
	private String currentUsername;
	private String currentPassword;
	private String currentFirstName;
	private String currentMiddleName;
	private String currentLastName;
	private String currentPreferredFirstName;
	private String currentEmailAddress;
	private boolean currentAdminRole;
	private boolean currentNewRole1;
	private boolean currentNewRole2;
	private boolean currentNewRole3;
	private int currentUserId;

	/*******
	 * <p> Method: Database </p>
	 * 
	 * <p> Description: The default constructor used to establish this singleton object.</p>
	 * 
	 */
	
	public Database () {
		
	}
	
	
/*******
 * <p> Method: connectToDatabase </p>
 * 
 * <p> Description: Used to establish the in-memory instance of the H2 database from secondary
 *		storage.</p>
 *
 * @throws SQLException when the DriverManager is unable to establish a connection
 * 
 */
	public void connectToDatabase() throws SQLException {
		try {
			Class.forName(JDBC_DRIVER); // Load the JDBC driver
			connection = DriverManager.getConnection(DB_URL, USER, PASS);
			statement = connection.createStatement(); 
			// You can use this command to clear the database and restart from fresh.
			//statement.execute("DROP ALL OBJECTS");

			createTables();  // Create the necessary tables if they don't exist
		} catch (ClassNotFoundException e) {
			System.err.println("JDBC Driver not found: " + e.getMessage());
		}
	}

	
/*******
 * <p> Method: createTables </p>
 * 
 * <p> Description: Used to create new instances of the two database tables used by this class.</p>
 * 
 */
	private void createTables() throws SQLException {
		// Create the user database
		String userTable = "CREATE TABLE IF NOT EXISTS userDB ("
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				+ "userName VARCHAR(255) UNIQUE, "
				+ "password VARCHAR(255), "
				+ "firstName VARCHAR(255), "
				+ "middleName VARCHAR(255), "
				+ "lastName VARCHAR (255), "
				+ "preferredFirstName VARCHAR(255), "
				+ "emailAddress VARCHAR(255), "
				+ "adminRole BOOL DEFAULT FALSE, "
				+ "newRole1 BOOL DEFAULT FALSE, "
				+ "newRole2 BOOL DEFAULT FALSE, "
				+ "newRole3 BOOL DEFAULT FALSE, "
		        + "oneTimePasscode VARCHAR(255))";

		statement.execute(userTable);
		statement.execute("ALTER TABLE userDB ADD COLUMN IF NOT EXISTS "
		        + "oneTimePasscode VARCHAR(255)");
		statement.execute("ALTER TABLE userDB ADD COLUMN IF NOT EXISTS "
		        + "newRole3 BOOL DEFAULT FALSE");
		
		// Create the invitation codes table
	    String invitationCodesTable = "CREATE TABLE IF NOT EXISTS InvitationCodes ("
	            + "code VARCHAR(10) PRIMARY KEY, "
	    		+ "emailAddress VARCHAR(255), "
	            + "role VARCHAR(10), "
	    		+ "invTime BIGINT)";
	    statement.execute(invitationCodesTable);
	    statement.execute("ALTER TABLE InvitationCodes ADD COLUMN IF NOT EXISTS "
	            + "invTime BIGINT DEFAULT 0");
	   // create the table only when needed so that the startup preserves the saved lessons
	    String lessonTable = "CREATE TABLE IF NOT EXISTS lessons ("
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				+ "ownerId INT, "
				+ "title VARCHAR(100) NOT NULL, "
				+ "problem VARCHAR(2000) NOT NULL, "
				+ "solution VARCHAR(2000) NOT NULL, "
				+ "experience VARCHAR(2000), "
				+ "locked BOOLEAN DEFAULT FALSE NOT NULL, "
				+ "titleLocked BOOLEAN DEFAULT FALSE NOT NULL, "
				+ "problemLocked BOOLEAN DEFAULT FALSE NOT NULL, "
				+ "solutionLocked BOOLEAN DEFAULT FALSE NOT NULL, "
				+ "experienceLocked BOOLEAN DEFAULT FALSE NOT NULL)";
	    statement.execute(lessonTable);
	    // Add the statistics fields without removing existing lessons.
	    statement.execute("ALTER TABLE lessons ADD COLUMN IF NOT EXISTS "
	            + "timeHours DOUBLE DEFAULT 0 NOT NULL");
	    statement.execute("ALTER TABLE lessons ADD COLUMN IF NOT EXISTS "
	            + "effortHours DOUBLE DEFAULT 0 NOT NULL");
	    statement.execute("ALTER TABLE lessons ADD COLUMN IF NOT EXISTS "
	            + "combinedTimeHours DOUBLE DEFAULT 0 NOT NULL");
	    statement.execute("ALTER TABLE lessons ADD COLUMN IF NOT EXISTS "
	            + "combinedEffortHours DOUBLE DEFAULT 0 NOT NULL");
	    statement.execute("ALTER TABLE lessons ADD COLUMN IF NOT EXISTS "
	            + "statsVisible BOOLEAN DEFAULT FALSE NOT NULL");
	    // each experience is saved as its own row so new ones do not replace old ones
	    String experienceTable = "CREATE TABLE IF NOT EXISTS experiences ("
				+ "id INT AUTO_INCREMENT PRIMARY KEY, "
				+ "lessonId INT NOT NULL, "
				+ "text VARCHAR(2000) NOT NULL)";
	    statement.execute(experienceTable);
	}


/*******
 * <p> Method: isDatabaseEmpty </p>
 * 
 * <p> Description: If the user database has no rows, true is returned, else false.</p>
 * 
 * @return true if the database is empty, else it returns false
 * 
 */
	public boolean isDatabaseEmpty() {
		String query = "SELECT COUNT(*) AS count FROM userDB";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count") == 0;
			}
		}  catch (SQLException e) {
	        return false;
	    }
		return true;
	}
	
	
/*******
 * <p> Method: getNumberOfUsers </p>
 * 
 * <p> Description: Returns an integer .of the number of users currently in the user database. </p>
 * 
 * @return the number of user records in the database.
 * 
 */
	public int getNumberOfUsers() {
		String query = "SELECT COUNT(*) AS count FROM userDB";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count");
			}
		} catch (SQLException e) {
	        return 0;
	    }
		return 0;
	}

/*******
 * <p> Method: register(User user) </p>
 * 
 * <p> Description: Creates a new row in the database using the user parameter. </p>
 * 
 * @throws SQLException when there is an issue creating the SQL command or executing it.
 * 
 * @param user specifies a user object to be added to the database.
 * 
 */
	public void register(User user) throws SQLException {
		String insertUser = "INSERT INTO userDB (userName, password, firstName, middleName, "
				+ "lastName, preferredFirstName, emailAddress, adminRole, newRole1, newRole2, newRole3) "
				+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement pstmt = connection.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
			currentUsername = user.getUserName();
			pstmt.setString(1, currentUsername);
			
			currentPassword = user.getPassword();
			pstmt.setString(2, currentPassword);
			
			currentFirstName = user.getFirstName();
			pstmt.setString(3, currentFirstName);
			
			currentMiddleName = user.getMiddleName();			
			pstmt.setString(4, currentMiddleName);
			
			currentLastName = user.getLastName();
			pstmt.setString(5, currentLastName);
			
			currentPreferredFirstName = user.getPreferredFirstName();
			pstmt.setString(6, currentPreferredFirstName);
			
			currentEmailAddress = user.getEmailAddress();
			pstmt.setString(7, currentEmailAddress);
			
			currentAdminRole = user.getAdminRole();
			pstmt.setBoolean(8, currentAdminRole);
			
			currentNewRole1 = user.getNewRole1();
			pstmt.setBoolean(9, currentNewRole1);
			
			currentNewRole2 = user.getNewRole2();
			pstmt.setBoolean(10, currentNewRole2);
			
			currentNewRole3 = user.getNewRole3();
			pstmt.setBoolean(11, currentNewRole3);
			
			pstmt.executeUpdate();

			try (ResultSet keys = pstmt.getGeneratedKeys()) {
				if (!keys.next()) {
					throw new SQLException("No user ID was generated.");
				}
				user.setIdUser(keys.getInt(1));
			}
		}
		
	}
	
/*******
 *  <p> Method: List getUserList() </p>
 *  
 *  <P> Description: Generate an List of Strings, one for each user in the database,
 *  starting with {@code <Select User>} at the start of the list </p>
 *  
 *  @return a list of userNames found in the database.
 */
	public List<String> getUserList () {
		List<String> userList = new ArrayList<String>();
		userList.add("<Select a User>");
		String query = "SELECT userName FROM userDB";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			ResultSet rs = pstmt.executeQuery();
			while (rs.next()) {
				userList.add(rs.getString("userName"));
			}
		} catch (SQLException e) {
	        return null;
	    }
//		System.out.println(userList);
		return userList;
	}


	
	
/*******
* <p> Method: void deleteUser(String username) </p>
*
* <p> Description: Delete the selected user from the database.</p>
*
* @param username is the username of the account to delete
*/
	public void deleteUser(String username) {
		String query = "DELETE FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
			pstmt.executeUpdate();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
/*******
* <p> Method: String getUserDetailsList() </p>
*
* <p> Description: List the username, name, email address, and roles for each user in the database.</p>
*
* @return the details of the users in the database
*/
	public String getUserDetailsList() {
		String users = "";
		String query = "SELECT userName, firstName, middleName, lastName, "
				+ "emailAddress, adminRole, newRole1, newRole2, newRole3 FROM userDB";

		try (PreparedStatement pstmt = connection.prepareStatement(query);
				ResultSet rs = pstmt.executeQuery()) {
			while (rs.next()) {
				String roles = "";
				if (rs.getBoolean("adminRole"))
					roles = "Admin";
				if (rs.getBoolean("newRole1"))
					roles += (roles.isEmpty() ? "" : ", ") + "Editor";
				if (rs.getBoolean("newRole2"))
					roles += (roles.isEmpty() ? "" : ", ") + "Curator";
				if (rs.getBoolean("newRole3"))
					roles += (roles.isEmpty() ? "" : ", ") + "Viewer";

				users += "Username: " + rs.getString("userName")
						+ "\nName: " + rs.getString("firstName") + " "
						+ rs.getString("middleName") + " "
						+ rs.getString("lastName")
						+ "\nEmail: " + rs.getString("emailAddress")
						+ "\nRoles: " + roles + "\n\n";
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

		if (users.isEmpty())
			return "No users found.";

		return users;
	}

/*******
* <p> Method: String getCurrentUserId() </p>
*
* <p> Description: A simple getter for the user's ID.</p>
*
* @return the non-null integer ID of the current user.
*/
	public int getCurrentUserId() {
		return currentUserId;
	}
	
	
	
/*******
 * <p> Method: boolean loginAdmin(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * 		is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Admin role.
 * 
 * @return true if the specified user has been logged in as an Admin else false.
 * 
 */
	public boolean loginAdmin(User user){
		// Validates an admin user's login credentials so the user can login in as an Admin.
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "adminRole = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();	// If a row is returned, rs.next() will return true		
		} catch  (SQLException e) {
	        e.printStackTrace();
	    }
		return false;
	}
	
	
	public void setOneTimePasscode(String username, String passcode) {
		String query = "UPDATE userDB SET oneTimePasscode = ? WHERE userName = ?";
		
		try(PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, passcode);
			pstmt.setString(2, username);
			pstmt.executeUpdate();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		
	
	}
	
	public String getOneTimePasscode(String username) {
		String query = "SELECT oneTimePasscode FROM userDB WHERE userName = ?";
		
		try(PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
			ResultSet rs = pstmt.executeQuery();
			
			if(rs.next()) {
				return rs.getString("oneTimePasscode");
			}
			}
		 catch (SQLException e) {
			e.printStackTrace();
		}
		
		return "";
	}
		
	
	
    public void delOneTimePasscode(String username) {
    	setOneTimePasscode(username, "");
}
    
    
    
    
    public void updatePassword(String username, String password) {
    	String query = "UPDATE userDB SET password = ? WHERE userName = ?";
    	
    	try(PreparedStatement pstmt = connection.prepareStatement(query)) {
    		pstmt.setString(1, password);
    		pstmt.setString(2, username);
    		pstmt.executeUpdate();
    		currentPassword = password;
    		
    	} catch (SQLException e) {
    		e.printStackTrace();
    		
    	}
    }
    
	
	
/*******
 * <p> Method: boolean loginRole1(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * 		is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Student role.
 * 
 * @return true if the specified user has been logged in as an Student else false.
 * 
 */
	public boolean loginRole1(User user) {
		// Validates a student user's login credentials.
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "newRole1 = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}

	/*******
	 * <p> Method: boolean loginRole2(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username, password, and role
	 * 		is the same as a row in the table for the username, password, and role. </p>
	 * 
	 * @param user specifies the specific user that should be logged in playing the Reviewer role.
	 * 
	 * @return true if the specified user has been logged in as an Student else false.
	 * 
	 */
	// Validates a reviewer user's login credentials.
	public boolean loginRole2(User user) {
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "newRole2 = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}
	
	/*******
	 * <p> Method: boolean loginRole3(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username, password, and role
	 * 		is the same as a row in the table for the username, password, and role. </p>
	 * 
	 * @param user specifies the specific user that should be logged in playing the Viewer role.
	 * 
	 * @return true if the specified user has been logged in as an Student else false.
	 * 
	 */
	// Validates a viewer user's login credentials.
	public boolean loginRole3(User user) {
		String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
				+ "newRole3 = TRUE";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, user.getUserName());
			pstmt.setString(2, user.getPassword());
			ResultSet rs = pstmt.executeQuery();
			return rs.next();
		} catch  (SQLException e) {
		       e.printStackTrace();
		}
		return false;
	}
	
	
	/*******
	 * <p> Method: boolean doesUserExist(User user) </p>
	 * 
	 * <p> Description: Check to see that a user with the specified username is  in the table. </p>
	 * 
	 * @param userName specifies the specific user that we want to determine if it is in the table.
	 * 
	 * @return true if the specified user is in the table else false.
	 * 
	 */
	// Checks if a user already exists in the database based on their userName.
	public boolean doesUserExist(String userName) {
	    String query = "SELECT COUNT(*) FROM userDB WHERE userName = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        
	        pstmt.setString(1, userName);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            // If the count is greater than 0, the user exists
	            return rs.getInt(1) > 0;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return false; // If an error occurs, assume user doesn't exist
	}

	
	/*******
	 * <p> Method: int getNumberOfRoles(User user) </p>
	 * 
	 * <p> Description: Determine the number of roles a specified user plays. </p>
	 * 
	 * @param user specifies the specific user that we want to determine if it is in the table.
	 * 
	 * @return the number of roles this user plays (0 - 5).
	 * 
	 */	
	// Get the number of roles that this user plays
	public int getNumberOfRoles (User user) {
		int numberOfRoles = 0;
		if (user.getAdminRole()) numberOfRoles++;
		if (user.getNewRole1()) numberOfRoles++;
		if (user.getNewRole2()) numberOfRoles++;
		if (user.getNewRole3()) numberOfRoles++;
		return numberOfRoles;
	}	

	
	/*******
	 * <p> Method: String generateInvitationCode(String emailAddress, String role) </p>
	 * 
	 * <p> Description: Given an email address and a roles, this method establishes and invitation
	 * code and adds a record to the InvitationCodes table.  When the invitation code is used, the
	 * stored email address is used to establish the new user and the record is removed from the
	 * table.</p>
	 * 
	 * @param emailAddress specifies the email address for this new user.
	 * 
	 * @param role specified the role that this new user will play.
	 * 
	 * @return the code of six characters so the new user can use it to securely setup an account.
	 * 
	 */
	// Generates a new invitation code and inserts it into the database.
	public String generateInvitationCode(String emailAddress, String role) {
	    String code = UUID.randomUUID().toString().substring(0, 6); // Generate a random 6-character code
	    String query = "INSERT INTO InvitationCodes (code, emailaddress, role, invTime) VALUES (?, ?, ?, ?)";

	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        pstmt.setString(2, emailAddress);
	        pstmt.setString(3, role);
	        pstmt.setLong(4,  System.currentTimeMillis());
	        pstmt.executeUpdate();
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return code;
	}

	
	// Remove invitations when their five-minute deadline has passed
	private void removeExpiredInvitations() {
		String query = "DELETE FROM InvitationCodes WHERE invTime <= ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setLong(1, System.currentTimeMillis() - 300000);
			pstmt.executeUpdate();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	/*******
	 * <p> Method: int getNumberOfInvitations() </p>
	 * 
	 * <p> Description: Determine the number of outstanding invitations in the table.</p>
	 *  
	 * @return the number of invitations in the table.
	 * 
	 */
	// Number of invitations in the database
	public int getNumberOfInvitations() {
		removeExpiredInvitations();
		String query = "SELECT COUNT(*) AS count FROM InvitationCodes";
		try {
			ResultSet resultSet = statement.executeQuery(query);
			if (resultSet.next()) {
				return resultSet.getInt("count");
			}
		} catch  (SQLException e) {
	        e.printStackTrace();
	    }
		return 0;
	}
	
	
	/*******
	 * <p> Method: boolean emailaddressHasBeenUsed(String emailAddress) </p>
	 * 
	 * <p> Description: Determine if an email address has been user to establish a user.</p>
	 * 
	 * @param emailAddress is a string that identifies a user in the table
	 *  
	 * @return true if the email address is in the table, else return false.
	 * 
	 */
	// Check to see if an email address is already in the database
	public boolean emailaddressHasBeenUsed(String emailAddress) {
		removeExpiredInvitations();
	    String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE emailAddress = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, emailAddress);
	        ResultSet rs = pstmt.executeQuery();
	 //     System.out.println(rs);
	        if (rs.next()) {
	            // Mark the code as used
	        	return rs.getInt("count")>0;
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return false;
	}
	
	
	/*******
	 * <p> Method: String getRoleGivenAnInvitationCode(String code) </p>
	 * 
	 * <p> Description: Get the role associated with an invitation code.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 * @return the role for the code or an empty string.
	 * 
	 */
	// Obtain the roles associated with an invitation code.
	public String getRoleGivenAnInvitationCode(String code) {
		removeExpiredInvitations();
		if (code == null || code.length() != 6) return "";
	    String query = "SELECT * FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	        	long invTime = rs.getLong("invTime");
	        	
	        	if(System.currentTimeMillis() - invTime >= 300000) {
	        		removeInvitationAfterUse(code);
	        		return "";
	        	}
	            return rs.getString("role");
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	    return "";
	}

	
	/*******
	 * <p> Method: String getEmailAddressUsingCode (String code ) </p>
	 * 
	 * <p> Description: Get the email addressed associated with an invitation code.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 * @return the email address for the code or an empty string.
	 * 
	 */
	// For a given invitation code, return the associated email address of an empty string
	public String getEmailAddressUsingCode (String code ) {
		removeExpiredInvitations();
	    String query = "SELECT emailAddress FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	            return rs.getString("emailAddress");
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return "";
	}
	
	
	/*******
	 * <p> Method: void removeInvitationAfterUse(String code) </p>
	 * 
	 * <p> Description: Remove an invitation record once it is used.</p>
	 * 
	 * @param code is the 6 character String invitation code
	 *  
	 */
	// Remove an invitation using an email address once the user account has been setup
	public void removeInvitationAfterUse(String code) {
	    String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE code = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, code);
	        ResultSet rs = pstmt.executeQuery();
	        if (rs.next()) {
	        	int counter = rs.getInt(1);
	            // Only do the remove if the code is still in the invitation table
	        	if (counter > 0) {
        			query = "DELETE FROM InvitationCodes WHERE code = ?";
	        		try (PreparedStatement pstmt2 = connection.prepareStatement(query)) {
	        			pstmt2.setString(1, code);
	        			pstmt2.executeUpdate();
	        		}catch (SQLException e) {
	        	        e.printStackTrace();
	        	    }
	        	}
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return;
	}
	
	
	/*******
	 * <p> Method: String getFirstName(String username) </p>
	 * 
	 * <p> Description: Get the first name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the first name of a user given that user's username 
	 *  
	 */
	// Get the First Name
	public String getFirstName(String username) {
		String query = "SELECT firstName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("firstName"); // Return the first name if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	

	/*******
	 * <p> Method: void updateFirstName(String username, String firstName) </p>
	 * 
	 * <p> Description: Update the first name of a user given that user's username and the new
	 *		first name.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @param firstName is the new first name for the user
	 *  
	 */
	// update the first name
	public void updateFirstName(String username, String firstName) {
	    String query = "UPDATE userDB SET firstName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, firstName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentFirstName = firstName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}

	
	/*******
	 * <p> Method: String getMiddleName(String username) </p>
	 * 
	 * <p> Description: Get the middle name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the middle name of a user given that user's username 
	 *  
	 */
	// get the middle name
	public String getMiddleName(String username) {
		String query = "SELECT MiddleName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("middleName"); // Return the middle name if user exists
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}

	
	/*******
	 * <p> Method: void updateMiddleName(String username, String middleName) </p>
	 * 
	 * <p> Description: Update the middle name of a user given that user's username and the new
	 * 		middle name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param middleName is the new middle name for the user
	 *  
	 */
	// update the middle name
	public void updateMiddleName(String username, String middleName) {
	    String query = "UPDATE userDB SET middleName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, middleName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentMiddleName = middleName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getLastName(String username) </p>
	 * 
	 * <p> Description: Get the last name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the last name of a user given that user's username 
	 *  
	 */
	// get he last name
	public String getLastName(String username) {
		String query = "SELECT LastName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("lastName"); // Return last name role if user exists
	        }
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updateLastName(String username, String lastName) </p>
	 * 
	 * <p> Description: Update the middle name of a user given that user's username and the new
	 * 		middle name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param lastName is the new last name for the user
	 *  
	 */
	// update the last name
	public void updateLastName(String username, String lastName) {
	    String query = "UPDATE userDB SET lastName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, lastName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentLastName = lastName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getPreferredFirstName(String username) </p>
	 * 
	 * <p> Description: Get the preferred first name of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the preferred first name of a user given that user's username 
	 *  
	 */
	// get the preferred first name
	public String getPreferredFirstName(String username) {
		String query = "SELECT preferredFirstName FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("preferredFirstName"); // Return the preferred first name if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updatePreferredFirstName(String username, String preferredFirstName) </p>
	 * 
	 * <p> Description: Update the preferred first name of a user given that user's username and
	 * 		the new preferred first name.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param preferredFirstName is the new preferred first name for the user
	 *  
	 */
	// update the preferred first name of the user
	public void updatePreferredFirstName(String username, String preferredFirstName) {
	    String query = "UPDATE userDB SET preferredFirstName = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, preferredFirstName);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentPreferredFirstName = preferredFirstName;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: String getEmailAddress(String username) </p>
	 * 
	 * <p> Description: Get the email address of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return the email address of a user given that user's username 
	 *  
	 */
	// get the email address
	public String getEmailAddress(String username) {
		String query = "SELECT emailAddress FROM userDB WHERE userName = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
	        
	        if (rs.next()) {
	            return rs.getString("emailAddress"); // Return the email address if user exists
	        }
			
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
		return null;
	}
	
	
	/*******
	 * <p> Method: void updateEmailAddress(String username, String emailAddress) </p>
	 * 
	 * <p> Description: Update the email address name of a user given that user's username and
	 * 		the new email address.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param emailAddress is the new preferred first name for the user
	 *  
	 */
	// update the email address
	public void updateEmailAddress(String username, String emailAddress) {
	    String query = "UPDATE userDB SET emailAddress = ? WHERE username = ?";
	    try (PreparedStatement pstmt = connection.prepareStatement(query)) {
	        pstmt.setString(1, emailAddress);
	        pstmt.setString(2, username);
	        pstmt.executeUpdate();
	        currentEmailAddress = emailAddress;
	    } catch (SQLException e) {
	        e.printStackTrace();
	    }
	}
	
	
	/*******
	 * <p> Method: boolean getUserAccountDetails(String username) </p>
	 * 
	 * <p> Description: Get all the attributes of a user given that user's username.</p>
	 * 
	 * @param username is the username of the user
	 * 
	 * @return true of the get is successful, else false
	 *  
	 */
	// get the attributes for a specified user
	public boolean getUserAccountDetails(String username) {
		String query = "SELECT * FROM userDB WHERE username = ?";
		try (PreparedStatement pstmt = connection.prepareStatement(query)) {
			pstmt.setString(1, username);
	        ResultSet rs = pstmt.executeQuery();
			if (!rs.next()) return false;			
			currentUserId = rs.getInt("id");
	    	currentUsername = rs.getString(2);
	    	currentPassword = rs.getString(3);
	    	currentFirstName = rs.getString(4);
	    	currentMiddleName = rs.getString(5);
	    	currentLastName = rs.getString(6);
	    	currentPreferredFirstName = rs.getString(7);
	    	currentEmailAddress = rs.getString(8);
	    	currentAdminRole = rs.getBoolean("adminRole");
	    	currentNewRole1 = rs.getBoolean("newRole1");
	    	currentNewRole2 = rs.getBoolean("newRole2");
	    	currentNewRole3 = rs.getBoolean("newRole3");
			return true;
	    } catch (SQLException e) {
			return false;
	    }
	}
	
	
	/*******
	 * <p> Method: boolean updateUserRole(String username, String role, String value) </p>
	 * 
	 * <p> Description: Update a specified role for a specified user's and set and update all the
	 * 		current user attributes.</p>
	 * 
	 * @param username is the username of the user
	 *  
	 * @param role is string that specifies the role to update
	 * 
	 * @param value is the string that specified TRUE or FALSE for the role
	 * 
	 * @return true if the update was successful, else false
	 *  
	 */
	// Update a users role
	public boolean updateUserRole(String username, String role, String value) {
		if (role.compareTo("Admin") == 0) {
			String query = "UPDATE userDB SET adminRole = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentAdminRole = true;
				else
					currentAdminRole = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Editor") == 0) {
			String query = "UPDATE userDB SET newRole1 = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentNewRole1 = true;
				else
					currentNewRole1 = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Curator") == 0) {
			String query = "UPDATE userDB SET newRole2 = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentNewRole2 = true;
				else
					currentNewRole2 = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		if (role.compareTo("Viewer") == 0) {
			String query = "UPDATE userDB SET newRole3 = ? WHERE username = ?";
			try (PreparedStatement pstmt = connection.prepareStatement(query)) {
				pstmt.setString(1, value);
				pstmt.setString(2, username);
				pstmt.executeUpdate();
				if (value.compareTo("true") == 0)
					currentNewRole3 = true;
				else
					currentNewRole3 = false;
				return true;
			} catch (SQLException e) {
				return false;
			}
		}
		return false;
	}
	
	
	// Attribute getters for the current user
	/*******
	 * <p> Method: String getCurrentUsername() </p>
	 * 
	 * <p> Description: Get the current user's username.</p>
	 * 
	 * @return the username value is returned
	 *  
	 */
	public String getCurrentUsername() { return currentUsername;};

	
	/*******
	 * <p> Method: String getCurrentPassword() </p>
	 * 
	 * <p> Description: Get the current user's password.</p>
	 * 
	 * @return the password value is returned
	 *  
	 */
	public String getCurrentPassword() { return currentPassword;};

	
	/*******
	 * <p> Method: String getCurrentFirstName() </p>
	 * 
	 * <p> Description: Get the current user's first name.</p>
	 * 
	 * @return the first name value is returned
	 *  
	 */
	public String getCurrentFirstName() { return currentFirstName;};

	
	/*******
	 * <p> Method: String getCurrentMiddleName() </p>
	 * 
	 * <p> Description: Get the current user's middle name.</p>
	 * 
	 * @return the middle name value is returned
	 *  
	 */
	public String getCurrentMiddleName() { return currentMiddleName;};

	
	/*******
	 * <p> Method: String getCurrentLastName() </p>
	 * 
	 * <p> Description: Get the current user's last name.</p>
	 * 
	 * @return the last name value is returned
	 *  
	 */
	public String getCurrentLastName() { return currentLastName;};

	
	/*******
	 * <p> Method: String getCurrentPreferredFirstName( </p>
	 * 
	 * <p> Description: Get the current user's preferred first name.</p>
	 * 
	 * @return the preferred first name value is returned
	 *  
	 */
	public String getCurrentPreferredFirstName() { return currentPreferredFirstName;};

	
	/*******
	 * <p> Method: String getCurrentEmailAddress() </p>
	 * 
	 * <p> Description: Get the current user's email address name.</p>
	 * 
	 * @return the email address value is returned
	 *  
	 */
	public String getCurrentEmailAddress() { return currentEmailAddress;};

	
	/*******
	 * <p> Method: boolean getCurrentAdminRole() </p>
	 * 
	 * <p> Description: Get the current user's Admin role attribute.</p>
	 * 
	 * @return true if this user plays an Admin role, else false
	 *  
	 */
	public boolean getCurrentAdminRole() { return currentAdminRole;};

	
	/*******
	 * <p> Method: boolean getCurrentNewRole1() </p>
	 * 
	 * <p> Description: Get the current user's Student role attribute.</p>
	 * 
	 * @return true if this user plays a Student role, else false
	 *  
	 */
	public boolean getCurrentNewRole1() { return currentNewRole1;};

	
	/*******
	 * <p> Method: boolean getCurrentNewRole2() </p>
	 * 
	 * <p> Description: Get the current user's Reviewer role attribute.</p>
	 * 
	 * @return true if this user plays a Reviewer role, else false
	 *  
	 */
	public boolean getCurrentNewRole2() { return currentNewRole2;};
	
	/*******
	 * <p> Method: boolean getCurrentNewRole3() </p>
	 * 
	 * <p> Description: Get the current user's Viewer role attribute.</p>
	 * 
	 * @return true if this user plays a Viewer role, else false
	 *  
	 */
	public boolean getCurrentNewRole3() { return currentNewRole3;};

	
	/*******
	 * <p> Debugging method</p>
	 * 
	 * <p> Description: Debugging method that dumps the database of the console.</p>
	 * 
	 * @throws SQLException if there is an issues accessing the database.
	 * 
	 */
	// Dumps the database.
	public void dump() throws SQLException {
		String query = "SELECT * FROM userDB";
		ResultSet resultSet = statement.executeQuery(query);
		ResultSetMetaData meta = resultSet.getMetaData();
		while (resultSet.next()) {
		for (int i = 0; i < meta.getColumnCount(); i++) {
		System.out.println(
		meta.getColumnLabel(i + 1) + ": " +
				resultSet.getString(i + 1));
		}
		System.out.println();
		}
		resultSet.close();
	}


	/*******
	 * <p> Method: void closeConnection()</p>
	 * 
	 * <p> Description: Closes the database statement and connection.</p>
	 * 
	 */
	// Closes the database statement and connection.
	public void closeConnection() {
		try{ 
			if(statement!=null) statement.close(); 
		} catch(SQLException se2) { 
			se2.printStackTrace();
		} 
		try { 
			if(connection!=null) connection.close(); 
		} catch(SQLException se){ 
			se.printStackTrace(); 
		} 
	}
	/*******
	 * <p> Method: createLesson(Lesson lesson) </p>
	 * <p> Description: this saves a lesson and returns its generated identification </p>
	 */
	// these prepared statements keep the lesson text separate from SQL and the generated keys provide the identification given by the database
	public int createLesson(Lesson lesson) throws SQLException {
		String sql = "INSERT INTO lessons (ownerId, title, problem, solution, experience, timeHours, effortHours) VALUES (?, ?, ?, ?, ?, ?, ?)";

		try (PreparedStatement query = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			query.setInt(1, lesson.getOwnerId());
			query.setString(2, lesson.getTitle());
			query.setString(3, lesson.getProblem());
			query.setString(4, lesson.getSolution());
			query.setString(5, lesson.getExperience());
			query.setDouble(6, lesson.getTimeHours());
			query.setDouble(7, lesson.getEffortHours());
			query.executeUpdate();

			try (ResultSet result = query.getGeneratedKeys()) {
				if (result.next()) {
					int id = result.getInt(1);
					lesson.setId(id);
					return id;
				}
			}
		}

		throw new SQLException("The lesson identification was not generated.");
	}

	// A helper used by readLesson and readLessons to avoid duplicate mapping.
	private Lesson lessonFromRow(ResultSet result) throws SQLException {
		Lesson lesson = new Lesson(
			result.getInt("id"),
			result.getInt("ownerId"),
			result.getString("title"),
			result.getString("problem"),
			result.getString("solution"),
			result.getString("experience"));
		
		lesson.setLocked(result.getBoolean("locked"));
		lesson.setTitleLocked(result.getBoolean("titleLocked"));
		lesson.setProblemLocked(result.getBoolean("problemLocked"));
		lesson.setSolutionLocked(result.getBoolean("solutionLocked"));
		lesson.setExperienceLocked(result.getBoolean("experienceLocked"));
		lesson.setTimeHours(result.getDouble("timeHours"));
		lesson.setEffortHours(result.getDouble("effortHours"));
		lesson.setCombinedTimeHours(result.getDouble("combinedTimeHours"));
		lesson.setCombinedEffortHours(result.getDouble("combinedEffortHours"));
		lesson.setStatsVisible(result.getBoolean("statsVisible"));
		return lesson;
	}

	// this reads one lesson, or returns null if it does not exist
	public Lesson readLesson(int id) throws SQLException {
		String sql = "SELECT * FROM lessons WHERE id = ?";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setInt(1, id);
			try (ResultSet result = query.executeQuery()) {
				if (result.next()) {
					return lessonFromRow(result);
				}
			}
		}

		return null;
	}

	// this reads all of one owner's lessons without a fixed list size
	public LessonList readLessons(int ownerId) throws SQLException {
		LessonList lessons = new LessonList();
		String sql = "SELECT * FROM lessons WHERE ownerId = ? ORDER BY id";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setInt(1, ownerId);

			try (ResultSet result = query.executeQuery()) {
				while (result.next()) {
					lessons.addLesson(lessonFromRow(result));
				}
			}
		}

		return lessons;
	}

	// this reads all lessons regardless of ownership
	public LessonList readAllLessons() throws SQLException {
		LessonList lessons = new LessonList();
		String sql = "SELECT * FROM lessons ORDER BY id";

		try (PreparedStatement query = connection.prepareStatement(sql);
			ResultSet result = query.executeQuery()) {
				while (result.next()) {
					lessons.addLesson(lessonFromRow(result));
				}
		}

		return lessons;
	}

	// this updates the selected lesson without changing its identification
	public boolean updateLesson(Lesson lesson) throws SQLException {
		String sql = "UPDATE lessons SET title = ?, problem = ?, solution = ?, experience = ?, timeHours = ?, effortHours = ? WHERE id = ?";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setString(1, lesson.getTitle());
			query.setString(2, lesson.getProblem());
			query.setString(3, lesson.getSolution());
			query.setString(4, lesson.getExperience());
			query.setDouble(5, lesson.getTimeHours());
			query.setDouble(6, lesson.getEffortHours());
			query.setInt(7, lesson.getId());
			return query.executeUpdate() == 1;
		}
	}

	// this deletes only the selected lesson
	public boolean deleteLesson(int id) throws SQLException {
		String sql = "DELETE FROM lessons WHERE id = ?";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setInt(1, id);
			return query.executeUpdate() == 1;
		}
	}

	/**
	 * Stores all five locks for an existing lesson.
	 * Leaves ownership and content unchanged, and performs
	 * no authorization check.
	 * 
	 * @param lesson the non-null lesson containing its ID and locks
	 * @return true if a record was updated; false if its ID does not exist
	 * @throws SQLException if the database update fails
	 */
	public boolean updateLessonLocks(Lesson lesson) throws SQLException {
		String sql = "UPDATE lessons SET locked = ?, titleLocked = ?, "
				+ "problemLocked = ?, solutionLocked = ?, experienceLocked = ? "
				+ "WHERE id = ?";
		
				try (PreparedStatement query = connection.prepareStatement(sql)) {
					query.setBoolean(1, lesson.isLocked());
					query.setBoolean(2, lesson.isTitleLocked());
					query.setBoolean(3, lesson.isProblemLocked());
					query.setBoolean(4, lesson.isSolutionLocked());
					query.setBoolean(5, lesson.isExperienceLocked());
					query.setInt(6, lesson.getId());

					return query.executeUpdate() == 1;
				}
	}

	/**
	 * Sets the whole-lesson lock for the selected lessons in
	 * one transaction. Individual locks remain unchanged.
	 * No authorization check is performed.
	 * 
	 * @param ids the non-null list of non-null lesson IDs
	 * @param locked the whole-lesson lock value to store
	 * @throws SQLException if a lesson is missing, saving fails, 
	 * 		   or another transaction is already active
	 */
	public void setLessonsLocked(List<Integer> ids, boolean locked) throws SQLException {
		if (ids.isEmpty()) return;

		if (!connection.getAutoCommit()) {
			throw new SQLException("Another transaction is already active.");
		}

		String sql = "UPDATE lessons SET locked = ? WHERE id = ?";
		connection.setAutoCommit(false);

		try {
			try (PreparedStatement query = connection.prepareStatement(sql)) {
				for (int id : ids) {
					query.setBoolean(1, locked);
					query.setInt(2, id);

					if (query.executeUpdate() != 1) {
						throw new SQLException("A selected lesson no longer exists.");
					}
				}
			}

			connection.commit();
		} catch (SQLException e) {
			try {
				connection.rollback();
			} catch (SQLException rollbackError) {
				e.addSuppressed(rollbackError);
			}
			throw e;
		} finally {
			connection.setAutoCommit(true);
		}
	}

	// this saves a new experience for a lesson
	public boolean addExperience(int lessonId, String text) throws SQLException {
		String sql = "INSERT INTO experiences (lessonId, text) VALUES (?, ?)";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setInt(1, lessonId);
			query.setString(2, text);
			return query.executeUpdate() == 1;
		}
	}

	// this reads all the experiences for a lesson in the order they were added
	public ArrayList<String> readExperiences(int lessonId) throws SQLException {
		ArrayList<String> experiences = new ArrayList<String>();
		String sql = "SELECT text FROM experiences WHERE lessonId = ? ORDER BY id";
		try (PreparedStatement query = connection.prepareStatement(sql)) {
			query.setInt(1, lessonId);
			try (ResultSet result = query.executeQuery()) {
				while (result.next()) {
					experiences.add(result.getString("text"));
				}
			}
		}
		return experiences;
	}
	/**
	 * this saves the visibility setting for Epic 5.
	 * Tested by CuratorTests.statisticsVisibility.
	 * @param lessonId the lesson to change
	 * @param visible true to show the statistics
	 * @return true if a lesson was updated
	 * @throws SQLException if saving fails
	 */
	public boolean updateStatsVisibility(int lessonId, boolean visible)
	        throws SQLException {
	    String sql = "UPDATE lessons SET statsVisible = ? WHERE id = ?";
	    try (PreparedStatement query = connection.prepareStatement(sql)) {
	        query.setBoolean(1, visible);
	        query.setInt(2, lessonId);
	        return query.executeUpdate() == 1;
	    }
	}

	/**
	 * this stores the Epic 4 results displayed by Epic 5.
	 * Tested by CuratorTests.statisticsVisibility.
	 * @param lessonId the lesson receiving the results
	 * @param timeHours the combined time in hours
	 * @param effortHours the combined effort in person-hours
	 * @return true if a lesson was updated
	 * @throws SQLException if saving fails
	 */
	public boolean updateLessonStatistics(int lessonId, double timeHours,
	        double effortHours) throws SQLException {
	    String sql = "UPDATE lessons SET combinedTimeHours = ?, combinedEffortHours = ? WHERE id = ?";
	    try (PreparedStatement query = connection.prepareStatement(sql)) {
	        query.setDouble(1, timeHours);
	        query.setDouble(2, effortHours);
	        query.setInt(3, lessonId);
	        return query.executeUpdate() == 1;
	    }
	}
}
