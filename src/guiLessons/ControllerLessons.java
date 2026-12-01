package guiLessons;

import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;
import entityClasses.Lesson;
import entityClasses.LessonList;
import javafx.concurrent.Task;
import javafx.scene.control.TextInputControl;
import entityClasses.LessonStatistics;

/**
 * <p> Title: ControllerLessons Class. </p>
 * 
 * <p> Description: Handles lesson page actions by coordinating {@link ViewLessons} and
 * {@link ModelLessons}. Validates input before saving and asks the view to
 * display validation, selection, and database errors.
 *
 * Call these actions on the JavaFX Application Thread after the lesson view
 * has been initialized. </p>
 *
 * @author Ahmad El-Merhaby
 */

public class ControllerLessons {

	/**
	 * Copies the form values into a separate lesson so rejected edits do not
	 * modify a lesson already held in the list. The lesson constructor trims text.
	 *
	 * @param id the selected lesson's ID, or {@code 0} for a new lesson
	 * @param ownerId the ID of the lesson owner
	 * @return a lesson containing the current form values
	 */
	private static Lesson lessonFromFields(int id, int ownerId) {
		Lesson lesson = new Lesson(id, ownerId, ViewLessons.text_Title.getText(),
				ViewLessons.text_Problem.getText(), ViewLessons.text_Solution.getText(),
				ViewLessons.text_Experience.getText());
		String time = ViewLessons.text_Time.getText().trim();
	    String effort = ViewLessons.text_Effort.getText().trim();
	    lesson.setTimeHours(time.isEmpty() ? 0 : Double.parseDouble(time));
	    lesson.setEffortHours(effort.isEmpty() ? 0 : Double.parseDouble(effort));
		return lesson;
	}

	/**
	 * Validates and saves a new lesson from the form, then reloads all lessons.
	 * Displays an error if validation or saving fails.
	 */
	protected static void createLesson() {
		try {
			Lesson lesson = lessonFromFields(0, ViewLessons.currentUser.getUserId());
			String errorMessage = ModelLessons.validateLesson(lesson);
			if (!errorMessage.isEmpty()) {
				ViewLessons.showError(errorMessage);
				return;
			}
			ModelLessons.createLesson(lesson, ViewLessons.currentUser);
			ViewLessons.refreshList();
		} catch (NumberFormatException e) {
			ViewLessons.showError("Time and effort must be valid numbers.");
		} catch (SecurityException e) {
		    ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not save the lesson. Please try again.");
		}
	}

	/**
	 * Loads the selected lesson from the database into the form. Displays an error
	 * if no lesson is selected, the record no longer exists, or reading fails.
	 */
	protected static void readLesson() {
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
		if (selected == null) {
			ViewLessons.showError("Select a lesson that exists");
			return;
		}
		try {
			Lesson lesson = ModelLessons.readLesson(selected.getId());

			if (lesson == null) ViewLessons.showError("Select a lesson that exists");
			else ViewLessons.showLesson(lesson);
		} catch (SQLException e) {
			ViewLessons.showError("Could not read the lesson. Please try again.");
		}
	}

	/**
	 * Checks that the selected record exists and validates a separate copy of the
	 * form values before updating it. Reloads all lessons after a successful
	 * update; otherwise displays a selection, validation, or database error.
	 */
	protected static void updateLesson() {
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
		if (selected == null) {
			ViewLessons.showError("Select a lesson that exists");
			return;
		}

		try {
			if (ModelLessons.readLesson(selected.getId()) == null) {
				ViewLessons.showError("Select a lesson that exists");
				return;
			}

			Lesson lesson = lessonFromFields(selected.getId(), selected.getOwnerId());
			String errorMessage = ModelLessons.validateLesson(lesson);

			if (!errorMessage.isEmpty()) {
				ViewLessons.showError(errorMessage);
				return;
			}

			if (ModelLessons.updateLesson(lesson, ViewLessons.currentUser)) ViewLessons.refreshList();
			else ViewLessons.showError("Select a lesson that exists");
		} catch (NumberFormatException e) {
			ViewLessons.showError("Time and effort must be valid numbers");
		} catch (SecurityException e) {
			ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not update the lesson. Please try again.");
		}
	}

	/**
	 * Deletes the selected lesson from the database and reloads all lessons.
	 * Displays an error if no lesson is selected, the record no longer exists,
	 * or deletion fails.
	 */
	protected static void deleteLesson() {
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
		if (selected == null) {
			ViewLessons.showError("Select a lesson that exists");
			return;
		}
		try {
			if (ModelLessons.deleteLesson(selected.getId(), ViewLessons.currentUser)) ViewLessons.refreshList();
			else ViewLessons.showError("Select a lesson that exists");
		} catch (SecurityException e) {
			ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not delete the lesson. Please try again.");
		}
	}

	/**
	 * Replaces the displayed list with a subset of the selected lessons, then
	 * clears the selection and form. An empty selection produces an empty subset.
	 * Database records are unchanged.
	 */
	protected static void showSelectedLessons() {
		LessonList subset = new LessonList();
		for (Lesson lesson : ViewLessons.list_Lessons.getSelectionModel().getSelectedItems()) {
			subset.addLesson(lesson);
		}
		ViewLessons.displayedLessons = subset;
		ViewLessons.list_Lessons.getSelectionModel().clearSelection();
		ViewLessons.list_Lessons.getItems().setAll(subset.getLessons());
		ViewLessons.showLesson(null);
	}
	
	/**
	 * Removes the selected lesson from the displayed list, then clears the
	 * selection and form. Displays an error if no lesson is selected.
	 * The database record is unchanged; reloading all lessons restores the entry.
	 */
	protected static void removeFromSubset() {
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
		if (selected == null) {
			ViewLessons.showError("Select a lesson that exists");
			return;
		}
		ViewLessons.displayedLessons.removeLesson(selected.getId());
		ViewLessons.list_Lessons.getSelectionModel().clearSelection();
		ViewLessons.list_Lessons.getItems().setAll(ViewLessons.displayedLessons.getLessons());
		ViewLessons.showLesson(null);
	}
	/** Restores the scene and window title saved when the lesson page opened. */
	protected static void performBack() {
		ViewLessons.theStage.setScene(ViewLessons.theHomeScene);
		ViewLessons.theStage.setTitle(ViewLessons.theHomeTitle);
	}

	/**
	 * Toggles the selected lesson's field lock through the model and reloads
	 * the saved lesson into the form, replacing unsaved form values.
	 * Displays an error for missing selection, denied permission,
	 * a missing record, or a database failure.
	 *
	 * @param field the field whose individual lock is toggled
	 */
	protected static void toggleLock(ModelLessons.LessonField field) {
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();

		if (selected == null) {
			ViewLessons.showError("Select a lesson first.");
			return;
		}

		try {
			Lesson saved = ModelLessons.toggleLock(selected.getId(), field, ViewLessons.currentUser);
			ViewLessons.showLesson(saved);
		} catch (SecurityException | IllegalStateException e) {
			ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not save the lock change.");
		}
	}
	
	/**
	 * Sets the whole-lesson lock for each selected lesson.
	 * 
	 * @param locked true to lock; false to unlock
	 */
	protected static void setSelectedLessonsLocked(boolean locked) {
		List<Lesson> selected = new ArrayList<>(ViewLessons.list_Lessons.getSelectionModel().getSelectedItems());

		if (selected.isEmpty()) {
			ViewLessons.showError("Select one or more lessons first.");
			return;
		}

		List<Integer> ids = new ArrayList<>();
		for (Lesson lesson : selected) {
			ids.add(lesson.getId());
		}

		try {
			ModelLessons.setLessonsLocked(ids, locked, ViewLessons.currentUser);
			ViewLessons.refreshList();
		} catch (SecurityException e) {
			ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not change the lesson locks. Please try again.");
		}
	}
	
	/**
	 * Combines time and effort statistics from the selected lessons
	 * and displays the resulting statistical summary.
	 */
	protected static void combineStatistics() {
		List<Lesson> selected = new ArrayList<>(ViewLessons.list_Lessons.getSelectionModel().getSelectedItems());
		
		try {
			LessonStatistics stats = ModelLessons.combineStatistics(selected, ViewLessons.currentUser);
			ViewLessons.showStatistics(stats);
		} catch (SecurityException | IllegalArgumentException e) {
			ViewLessons.showError(e.getMessage());
		} catch (SQLException e) {
			ViewLessons.showError("Could not save combined statistics.");
		}
	}
	
	/**
	 * this handles the Epic 5 show/hide buttons using ModelLessons.
	 * it is manually tested by showing and hiding statistics on the lesson screen.
	 * @param visible true to show statistics
	 */
	protected static void setStatsVisible(boolean visible) {
	    Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();

	    if (selected == null) {
	        ViewLessons.showError("Select a lesson first.");
	        return;
	    }

	    try {
	        Lesson saved = ModelLessons.setStatsVisible(
	                selected.getId(), visible, ViewLessons.currentUser);
	        ViewLessons.showLesson(saved);
	    } catch (SecurityException | IllegalStateException e) {
	        ViewLessons.showError(e.getMessage());
	    } catch (SQLException e) {
	        ViewLessons.showError("Could not save statistics visibility.");
	    }
	}
	
	/**
	 * Searches available lessons by keyword and displays matching results
	 * Clears the selection and lesson form after searching.
	 */
	protected static void searchLessons() {
		try {
			LessonList lessons = 
				   ModelLessons.readLessons(ViewLessons.currentUser);
				   
			ViewLessons.displayedLessons =
			       lessons.searchByKeyword(ViewLessons.text_Search.getText());
			
			ViewLessons.list_Lessons.getSelectionModel().clearSelection();
			ViewLessons.list_Lessons.getItems().setAll(
					ViewLessons.displayedLessons.getLessons());
			ViewLessons.showLesson(null);
			
		} catch (SecurityException e) {
			ViewLessons.showError(e.getMessage());
		
		} catch (SQLException e) {
			ViewLessons.showError("Could not search lessons. Try again");
			
			
		}
	}
	
	/**
	 * Requests an AI edit and allows the curator to review it
	 * Applied suggestions remain unsaved until Update is selected
	 * Manually tested both with curator and admin accounts:
	 * request a suggestion, cancel without changing text, apply and use Update to save
	 * 
	 */
	
	
	protected static void editWithAI() {
		if (ViewLessons.currentUser == null || !ViewLessons.currentUser.getAdminRole()
		&& !ViewLessons.currentUser.getCuratorRole()) {
			ViewLessons.showError("Only curators and admins can use AI editing");
			return;
			
		}
		
		Lesson selected = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
		
	     if (selected == null) {
	    	
	    	 
	    	 ViewLessons.showError("Select a lesson first");
	    	 return;
	     }
	     
	     String field = ViewLessons.combo_AIField.getValue();
	     if (field == null) {
	    	 ViewLessons.showError("Select a field.");
	    	 return;
	     }
	     
	     TextInputControl target;
	     switch(field) {
	     	case "Title":
	    	  target = ViewLessons.text_Title;
	    	  break;
	      
	     	case "Problem":
	    	  target = ViewLessons.text_Problem;
	    	  break;
	      
	     	case "Solution":
	    	  target = ViewLessons.text_Solution;
	          break;
	          
	     	case "Experience":
	    	  target = ViewLessons.text_Experience;
	    	  break;
	      
	     	default:
	    	  return;
	     }
	     
	     String original = target.getText();
	     if (original.isBlank()) {
	    	 ViewLessons.showError("Enter text before requesting an edit");
	    	 return;
	     }
	     
	     int userId = ViewLessons.currentUser.getUserId();
	     ViewLessons.button_AIEdit.setDisable(true);
	     
	    // 
	     Task<String> task = new Task<>() {
	    	 @Override
	    	 protected String call() throws Exception {
	    		 return LessonAIService.suggestEdit(field, original);
	    	 }
	     };
	     
	     task.setOnSucceeded(event -> {
	      try {
	    	  Lesson current = ViewLessons.list_Lessons.getSelectionModel().getSelectedItem();
	    	  
	    //ignore a suggestion if the user/lesson/textfield changed
	    	  
	    if (ViewLessons.currentUser == null 
	    || ViewLessons.currentUser.getUserId() != userId
	    	|| current == null || current.getId() != selected.getId()
	      || !target.getText().equals(original)) {
	    	return;
	    }
	    
	    if (ViewLessons.reviewAISuggestion(task.getValue())) {
	    	target.setText(task.getValue());
	    }
	      }finally
	    {
	    	ViewLessons.button_AIEdit.setDisable(false);
	    }
	      });
	    task.setOnFailed(event -> {
	    	ViewLessons.button_AIEdit.setDisable(false);
	    	ViewLessons.showError(task.getException().getMessage());
	    });
	    
	    Thread thread = new Thread(task);
	    thread.setDaemon(true);
	    thread.start();
	    
	    
	     }
	}
	    	 
	    
	    	 
	     
	

