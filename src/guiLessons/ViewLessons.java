	package guiLessons;

import java.sql.SQLException;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import entityClasses.Lesson;
import entityClasses.LessonList;
import entityClasses.User;
import entityClasses.LessonStatistics;

/**
 * <p> Title: ViewLessons Class. </p>
 * 
 * <p> Description: Displays the Lessons Learned page using a lazily created, reusable view.
 * Presents lesson fields and a list supporting multiple selections, delegates
 * user actions to {@link ControllerLessons}, and loads saved lessons through
 * {@link ModelLessons}.
 *
 * Call UI methods on the JavaFX Application Thread. Opening the page saves
 * the current scene and title so the controller can restore them on Back. </p>
 *
 * @author Ahmad El-Merhaby
 */

public class ViewLessons {

	
	/** Page width taken from the application window settings. */
	private static double width = applicationMain.FoundationsMain.WINDOW_WIDTH;
	/** Page height taken from the application window settings. */
	private static double height = applicationMain.FoundationsMain.WINDOW_HEIGHT;
	/** View instance created on the first call to {@link #displayLessons(Stage, User)}. */
	private static ViewLessons theView;
	/** Scene reused each time the lesson page is opened. */
	private static Scene theLessonsScene;
	/** Window currently displaying the lesson page. */
	protected static Stage theStage;
	/** Scene to restore when Back is selected. */
	protected static Scene theHomeScene;
	/** Window title to restore when Back is selected. */
	protected static String theHomeTitle;
	/** Currently displayed lessons, either the full loaded list or a selected subset. */
	protected static LessonList displayedLessons = new LessonList();
	/** Label identifying the user who opened the page. */
	protected static Label label_UserDetails = new Label();
	/** Keyword used to search lesson details. */
	protected static TextField text_Search = new TextField();
	/** Input for the required lesson title. */
	protected static TextField text_Title = new TextField();
	/** Input for the required problem description. */
	protected static TextArea text_Problem = new TextArea();
	/** Input for the required solution description. */
	protected static TextArea text_Solution = new TextArea();
	/** Input for optional experience details. */
	protected static TextArea text_Experience = new TextArea();
	/** Input for time spent in hours. */
	protected static TextField text_Time = new TextField();
	/** Input for total effort in person-hours. */
	protected static TextField text_Effort = new TextField();
	/** Lesson list whose selection is used by controller actions. */
	protected static ListView<Lesson> list_Lessons = new ListView<Lesson>();
	/** Reusable dialog for validation, selection, and database errors. */
	private static Alert alertError = new Alert(AlertType.ERROR);
	/** The current user accessing the scene. */
	protected static User currentUser;
	/** Button to lock/unlock the title field. */
	private static Button button_TitleLock = new Button("🔓");
	/** Button to lock/unlock the problem field. */
	private static Button button_ProblemLock = new Button("🔓");
	/** Button to lock/unlock the solution field. */
	private static Button button_SolutionLock = new Button("🔓");
	/** Button to lock/unlock the experience field. */
	private static Button button_ExperienceLock = new Button("🔓");
	/** Button to lock selected lessons. */
	private static Button button_LockSelected = new Button("Lock selected");
	/** Button to unlock the selected lessons. */
	private static Button button_UnlockSelected = new Button("Unlock selected");
	/** this displays the statistics permitted by Epic 5. */
	private static Label label_Statistics = new Label();
	/** this makes statistics visible to the lesson's contributor. */
	private static Button button_ShowStatistics = new Button("Show statistics");
	/** this hides statistics from the lesson's contributor. */
	private static Button button_HideStatistics = new Button("Hide statistics");
	/** Button to combine statistics from selected lessons. */
	private static Button button_CombineStatistics = new Button("Combine statistics");
	
	/** Lesson field selected AI editing. */
	protected static ComboBox<String> combo_AIField = new ComboBox<>();
	
	
	
	/** Requests an AI rewrite of the selected field. */
	protected static Button button_AIEdit = new Button("AI Edit");
	
	/** Button to create new lessons. */
	private static Button button_Create = new Button("Create");
	/** Button to read lessons. */
	private static Button button_Read = new Button("Read");
	/** Button to update existing lessons. */
	private static Button button_Update = new Button("Update");
	/** Button to delete lessons. */
	private static Button button_Delete = new Button("Delete");
	
	/**
	 * Opens the lesson page, creating its widgets on the first call. Saves the
	 * stage's current scene and title, displays the user's name, and attempts to
	 * reload all lessons belonging to the user before showing the page.
	 * this shows the Epic 5 and Epic 6 controls to curators and admins.
	 * Manually tested with curator and contributor accounts.
	 * @param ps the non-null application stage whose current scene is the return page
	 * @param user the non-null user whose username is displayed
	 */
	public static void displayLessons(Stage ps, User user) {
		theStage = ps;
		theHomeScene = ps.getScene();
		theHomeTitle = ps.getTitle();

		if (theView == null) theView = new ViewLessons();

		label_UserDetails.setText("User: " + user.getUserName());
		currentUser = user;
		// NOTE: update this for Curator in TP3
		boolean admin = currentUser.getAdminRole() || currentUser.getCuratorRole();
		boolean edit = admin || currentUser.getNewRole1();
		combo_AIField.setVisible(admin);
		combo_AIField.setManaged(admin);
		button_AIEdit.setVisible(admin);
		button_AIEdit.setManaged(admin);
		
		for (Button button : new Button[] {
			button_TitleLock,
			button_ProblemLock,
			button_SolutionLock,
			button_ExperienceLock,
			button_LockSelected,
			button_UnlockSelected,
			button_ShowStatistics,
			button_HideStatistics, 
			button_CombineStatistics }) {
				button.setVisible(admin);
				button.setManaged(admin);
			}
		
		for (Button button : new Button[] {
			    button_Create,
			    button_Update,
			    button_Delete }) {
			    button.setVisible(edit);
			    button.setManaged(edit);
			}
		refreshList();

		theStage.setTitle("CSE 360: Lessons Learned");
		theStage.setScene(theLessonsScene);
		theStage.show();
	}

	/**
	 * A simple helper function for setting up the lock buttons. Simplifies
	 * a lot of redundant code that would otherwise be repeated each
	 * time a new lock button is created.
	 * 
	 * @param button the lock button to configure
	 * @param x the horizontal layout position in pixels
	 * @param y the vertical layout position in pixels
	 */
	private static void setupLockButton(Button button, double x, double y) {
		button.setLayoutX(x);
		button.setLayoutY(y);
		button.setPrefSize(30, 24);
		button.setStyle("-fx-padding: 2; -fx-font-size: 12;");
		button.setVisible(false);
		button.setManaged(false);
	}

	/** Creates the reusable scene, lays out its controls, and connects controller actions. */
	private ViewLessons() {
		Pane theRootPane = new Pane();
		theLessonsScene = new Scene(theRootPane, width, Math.max(height, 660));
		Label label_PageTitle = new Label("Lessons Learned");
		setupLabelUI(label_PageTitle, 28, width, 0, 5);
		label_PageTitle.setAlignment(Pos.CENTER);
		setupLabelUI(label_UserDetails, 20, 600, 20, 55);
		Line line_Separator = new Line(20, 95, width - 20, 95);
		Label label_List = new Label("Lessons (select one or more)");
		setupLabelUI(label_List, 16, 300, 20, 105);
		list_Lessons.setLayoutX(20);
		list_Lessons.setLayoutY(175);
		list_Lessons.setPrefSize(300, 285);
		list_Lessons.setPlaceholder(new Label("No Lessons"));
		list_Lessons.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
		list_Lessons.getSelectionModel().selectedItemProperty().addListener(
				(observable, oldLesson, newLesson) -> {
					if (newLesson != null) ControllerLessons.readLesson();
				});

		Label label_Title = new Label("Title");
		setupLabelUI(label_Title, 16, 420, 350, 105);
		text_Search.setLayoutX(20);
		text_Search.setLayoutY(135);
		text_Search.setPrefWidth(200);
		
		Button button_Search = new Button("Search");
		setupButtonUI(button_Search, 90, 230, 135);
		button_Search.setOnAction(event -> ControllerLessons.searchLessons());
		
		text_Title.setLayoutX(350);
		text_Title.setLayoutY(130);
		text_Title.setPrefWidth(430);
		Label label_Problem = new Label("Problem");
		setupLabelUI(label_Problem, 16, 420, 350, 170);
		setupTextAreaUI(text_Problem, 350, 195);
		Label label_Solution = new Label("Solution");
		setupLabelUI(label_Solution, 16, 420, 350, 280);
		setupTextAreaUI(text_Solution, 350, 305);
		Label label_Experience = new Label("Experience: what, how (optional)");
		setupLabelUI(label_Experience, 14, 430, 350, 390);
		setupTextAreaUI(text_Experience, 350, 415);
		text_Experience.setPrefHeight(45);
		Label label_Time = new Label("Time (hours)");
		setupLabelUI(label_Time, 13, 200, 350, 460);
		text_Time.setLayoutX(350);
		text_Time.setLayoutY(480);
		text_Time.setPrefWidth(200);
		text_Time.setPromptText("0.0");
		Label label_Effort = new Label("Effort (person-hours)");
		setupLabelUI(label_Effort, 13, 200, 570, 460);
		text_Effort.setLayoutX(570);
		text_Effort.setLayoutY(480);
		text_Effort.setPrefWidth(210);
		text_Effort.setPromptText("0.0");
		setupButtonUI(button_Create, 95, 350, 520);
		button_Create.setOnAction((event) -> { ControllerLessons.createLesson(); });
		setupButtonUI(button_Read, 95, 460, 520);
		button_Read.setOnAction((event) -> { ControllerLessons.readLesson(); });
		setupButtonUI(button_Update, 95, 570, 520);
		button_Update.setOnAction((event) -> { ControllerLessons.updateLesson(); });
		setupButtonUI(button_Delete, 95, 680, 520);
		button_Delete.setOnAction((event) -> { ControllerLessons.deleteLesson(); });
		Button button_Subset = new Button("Show selected");
		setupButtonUI(button_Subset, 145, 20, 470);
		button_Subset.setOnAction((event) -> { ControllerLessons.showSelectedLessons(); });
		Button button_All = new Button("Show all");
		setupButtonUI(button_All, 145, 175, 470);
		button_All.setOnAction((event) -> { refreshList(); });
		Button button_Remove = new Button("Remove from subset");
		setupButtonUI(button_Remove, 300, 20, 515);
		button_Remove.setOnAction((event) -> { ControllerLessons.removeFromSubset(); });
		button_Remove.disableProperty().bind(javafx.beans.binding.Bindings.isEmpty(list_Lessons.getSelectionModel().getSelectedItems()));
		Button button_Back = new Button("Back");
		setupButtonUI(button_Back, 100, 680, 55);
		button_Back.setOnAction((event) -> { ControllerLessons.performBack(); });
		setupLockButton(button_TitleLock, 745, 102);
		button_TitleLock.setOnAction(event -> { ControllerLessons.toggleLock(ModelLessons.LessonField.TITLE); });
		setupLockButton(button_ProblemLock, 745, 167);
		button_ProblemLock.setOnAction(event -> { ControllerLessons.toggleLock(ModelLessons.LessonField.PROBLEM); });
		setupLockButton(button_SolutionLock, 745, 277);
		button_SolutionLock.setOnAction(event -> { ControllerLessons.toggleLock(ModelLessons.LessonField.SOLUTION); });
		setupLockButton(button_ExperienceLock, 745, 387);
		button_ExperienceLock.setOnAction(event -> { ControllerLessons.toggleLock(ModelLessons.LessonField.EXPERIENCE); });
		setupButtonUI(button_LockSelected, 145, 20, 560);
		button_LockSelected.setOnAction(event -> { ControllerLessons.setSelectedLessonsLocked(true); });
		button_LockSelected.disableProperty().bind(javafx.beans.binding.Bindings.isEmpty(list_Lessons.getSelectionModel().getSelectedItems()));
		setupButtonUI(button_UnlockSelected, 145, 175, 560);
		button_UnlockSelected.setOnAction(event -> { ControllerLessons.setSelectedLessonsLocked(false); });
		button_UnlockSelected.disableProperty().bind(javafx.beans.binding.Bindings.isEmpty(list_Lessons.getSelectionModel().getSelectedItems()));
		setupButtonUI(button_ShowStatistics, 145, 350, 560);
		button_ShowStatistics.setOnAction(event -> ControllerLessons.setStatsVisible(true));
		setupButtonUI(button_HideStatistics, 145, 520, 560);
		button_HideStatistics.setOnAction(event -> ControllerLessons.setStatsVisible(false));
		setupButtonUI(button_CombineStatistics, 300, 20, 610);
		button_CombineStatistics.setOnAction(event -> ControllerLessons.combineStatistics());
		button_CombineStatistics.disableProperty().bind(javafx.beans.binding.Bindings.size(list_Lessons.getSelectionModel().getSelectedItems()).lessThan(2));
		setupLabelUI(label_Statistics, 13, 0, 350, 500);
		label_Statistics.setPrefWidth(430);
		label_Statistics.setWrapText(true);
		combo_AIField.getItems().setAll("Title", "Problem", "Solution", "Experience");
		combo_AIField.setValue("Title");
		combo_AIField.setLayoutX(350);
		combo_AIField.setLayoutY(610);
		combo_AIField.setPrefWidth(200);
		
		setupButtonUI(button_AIEdit, 100, 570, 610);
		button_AIEdit.setOnAction(event -> ControllerLessons.editWithAI());
		
		
		theRootPane.getChildren().addAll(label_PageTitle, label_UserDetails, line_Separator,
				text_Search, button_Search, label_List, list_Lessons, label_Title, text_Title, label_Problem, text_Problem,
				label_Solution, text_Solution, label_Experience, text_Experience, label_Time, text_Time, label_Effort,
				text_Effort, button_Create, button_Read, button_Update, button_Delete, button_Subset,
				button_All, button_Remove, button_Back, combo_AIField, button_AIEdit, button_TitleLock, button_ProblemLock,
				button_SolutionLock, button_ExperienceLock, button_LockSelected,
				button_UnlockSelected, label_Statistics, button_ShowStatistics,
				button_HideStatistics, button_CombineStatistics);
	}
	/**
	 * Replaces the displayed list with lessons belonging to the current user 
	 * and clears the selection and form. Displays an error if loading fails, 
	 * leaving the existing display unchanged.
	 */
	protected static void refreshList() {
		try {
			displayedLessons = ModelLessons.readLessons(currentUser);
			list_Lessons.getSelectionModel().clearSelection();
			list_Lessons.getItems().setAll(displayedLessons.getLessons());
			showLesson(null);
		} catch (SecurityException e) {
			showError(e.getMessage());
		} catch (SQLException e) {
			showError("Could not load lessons. Please try again.");
		}
	}
	/** Displays an AI suggestion for the curator to review
	 * 
	 * Manually tested. Apply accepts the suggestion;
	 * Cancel leaves the original field text unchanged
	 * @param suggestion the proposed replacement text
	 * @return true if Apply is selected, false otherwise
	 */
	
	protected static boolean reviewAISuggestion(String suggestion) {
		ButtonType apply = new ButtonType("Apply");
	   Alert dialog = new Alert(AlertType.CONFIRMATION);
	   dialog.setTitle("AI Suggestion");
	   dialog.setHeaderText("Review the suggestion. Apply it, then use Update to save.");
	  
	   TextArea text = new TextArea(suggestion);
	   text.setEditable(false);
	   text.setWrapText(true);
	    text.setPrefSize(500, 250);
	    
	   dialog.getDialogPane().setContent(text);
	   dialog.getButtonTypes().setAll(apply, ButtonType.CANCEL);
	   
	   return dialog.showAndWait().orElse(ButtonType.CANCEL) == apply;
	
	}
	
	/**
	 * Displays an error dialog and waits for it to be dismissed.
	 *
	 * @param message the error explanation to display
	 */
	protected static void showError(String message) {
		alertError.setTitle("Lesson Error");
		alertError.setHeaderText(null);
		alertError.setContentText(message);
		alertError.showAndWait();
	}
	
	/**
	 * Displays the combined time and effort statistics
	 * for the selected lesson instances.
	 *
	 * @param stats the calculated statistical summary
	 */
	protected static void showStatistics(LessonStatistics stats) {
		Alert dialog = new Alert(AlertType.INFORMATION);
		
		dialog.setTitle("Combined Statistics");
		dialog.setHeaderText("Statistics for " + stats.getInstanceCount() + " lesson instances");
		dialog.setContentText(String.format(
				"Total time: %.2f hours%n"
				+ "Total effort: %.2f person-hours%n"
				+ "Average time: %.2f hours%n"
				+ "Average effort: %.2f person-hours",
				stats.getTotalTime(),
				stats.getTotalEffort(),
				stats.getAverageTime(),
				stats.getAverageEffort()));
		
		dialog.showAndWait();
	}
	
	/**
	 * Copies a lesson's values into the form, or clears all fields for {@code null}.
	 * Also displays whether a field is locked or not, disabling fields
	 * that are locked.
	 * this displays Epic 5 statistics only when permitted.
	 * Manually tested with curator and contributor accounts.
	 * @param lesson the lesson to display, or {@code null} to clear the form
	 */
	protected static void showLesson(Lesson lesson) {
		text_Title.setText(lesson == null ? "" : lesson.getTitle());
		text_Problem.setText(lesson == null ? "" : lesson.getProblem());
		text_Solution.setText(lesson == null ? "" : lesson.getSolution());
		text_Experience.setText(lesson == null ? "" : lesson.getExperience());

		boolean admin = currentUser != null && (currentUser.getAdminRole() || currentUser.getCuratorRole());
		boolean edit = currentUser != null && (admin || currentUser.getNewRole1());

		text_Title.setEditable(edit && (lesson == null || admin || !lesson.isTitleEffectivelyLocked()));
		button_TitleLock.setText(lesson != null && lesson.isTitleEffectivelyLocked() ? "🔒" : "🔓");
		button_TitleLock.setDisable(lesson == null);

		text_Problem.setEditable(edit && (lesson == null || admin || !lesson.isProblemEffectivelyLocked()));
		button_ProblemLock.setText(lesson != null && lesson.isProblemEffectivelyLocked() ? "🔒" : "🔓");
		button_ProblemLock.setDisable(lesson == null);

		text_Solution.setEditable(edit && (lesson == null || admin || !lesson.isSolutionEffectivelyLocked()));
		button_SolutionLock.setText(lesson != null && lesson.isSolutionEffectivelyLocked() ? "🔒" : "🔓");
		button_SolutionLock.setDisable(lesson == null);

		text_Experience.setEditable(edit && (lesson == null || admin || !lesson.isExperienceEffectivelyLocked()));
		button_ExperienceLock.setText(lesson != null && lesson.isExperienceEffectivelyLocked() ? "🔒" : "🔓");
		button_ExperienceLock.setDisable(lesson == null);
		
		text_Time.setText(lesson == null ? "" : String.valueOf(lesson.getTimeHours()));
		text_Effort.setText(lesson == null ? "" : String.valueOf(lesson.getEffortHours()));
		text_Time.setEditable(text_Experience.isEditable());
		text_Effort.setEditable(text_Experience.isEditable());
		
		label_Statistics.setText(ModelLessons.statisticsText(lesson, currentUser));
		button_ShowStatistics.setDisable(lesson == null);
		button_HideStatistics.setDisable(lesson == null);
	}
	/**
	 * Sets a label's Arial font, minimum width, and position within the pane.
	 *
	 * @param label the label to configure
	 * @param size the font size
	 * @param w the minimum width in pixels
	 * @param x the horizontal layout position in pixels
	 * @param y the vertical layout position in pixels
	 */
	private static void setupLabelUI(Label label, double size, double w, double x, double y) {
		label.setFont(Font.font("Arial", size));
		label.setMinWidth(w);
		label.setLayoutX(x);
		label.setLayoutY(y);
	}
	/**
	 * Sets a button's font, minimum width, centered alignment, and pane position.
	 *
	 * @param button the button to configure
	 * @param w the minimum width in pixels
	 * @param x the horizontal layout position in pixels
	 * @param y the vertical layout position in pixels
	 */
	private static void setupButtonUI(Button button, double w, double x, double y) {
		button.setFont(Font.font("Dialog", 16));
		button.setMinWidth(w);
		button.setAlignment(Pos.CENTER);
		button.setLayoutX(x);
		button.setLayoutY(y);
	}
	/**
	 * Positions a wrapping text area with a preferred size of 430 by 75 pixels.
	 *
	 * @param text the text area to configure
	 * @param x the horizontal layout position in pixels
	 * @param y the vertical layout position in pixels
	 */
	private static void setupTextAreaUI(TextArea text, double x, double y) {
		text.setLayoutX(x);
		text.setLayoutY(y);
		text.setPrefSize(430, 75);
		text.setWrapText(true);
	}
}
