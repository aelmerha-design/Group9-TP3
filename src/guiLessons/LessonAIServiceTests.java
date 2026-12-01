package guiLessons;

import org.junit.Test;

	
	/** Tests AI editing input validation without contacting Groq */
	public class LessonAIServiceTests {
		
		/** Reject missing text */
		@Test(expected = IllegalArgumentException.class)
		public void rejectsNullText() throws Exception {
		  LessonAIService.suggestEdit("Problem", null);
		}
		
		/** Reject empty text */
		@Test(expected = IllegalArgumentException.class)
		public void rejectedEmptyText() throws Exception {
			LessonAIService.suggestEdit("Problem", "");
			
		}
		
		/** rejects text containing only whitespace */
		@Test(expected = IllegalArgumentException.class)
		public void rejectsWhitespaceText() throws Exception {
			LessonAIService.suggestEdit("Problem", "\n\t");
			
		
	}
}
