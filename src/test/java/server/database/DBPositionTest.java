package server.database;

import server.note.*;
import org.junit.jupiter.api.Test;

import static server.NoteTestHelper.*;
import static org.junit.jupiter.api.Assertions.*;

public class DBPositionTest extends DBTestBase {
    @Test
    public void addFirstNote() {
        testUser.addNote(getSimpleNote(), 0);
        testUser = commitUserToDB(testUser);
        assertEquals(1, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(10000.0, testUser.getNotes().getFirst().getPosition(), 0.0001, "Note position");
    }

    @Test
    public void addSecondNoteAbove() {
        testUser.addNote(getSimpleNote(), 0);
        testUser.addNote(getSimpleNote(), 0);
        testUser = commitUserToDB(testUser);
        assertEquals(2, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(0.0, testUser.getNotes().getFirst().getPosition(), 0.0001, "Note position");
    }

    @Test
    public void addSecondNoteBelow() {
        testUser.addNote(getSimpleNote(), 0);
        testUser.addNote(getSimpleNote(), 1);
        testUser = commitUserToDB(testUser);
        assertEquals(2, testUser.getNotes().size(), "Number of notes for user " + testUser.getName());
        assertEquals(20000.0, testUser.getNotes().getLast().getPosition(), 0.0001, "Note position");
    }

    @Test
    public void addNoteAtTopOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 0);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().getFirst().getPosition(), "Position of first Note");
    }

    @Test
    public void addNoteAtBottomOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 5);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().getLast().getPosition(), "Position of last Note");
    }

    @Test
    public void addNoteInMiddleOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase newNote = getSimpleNote();
        testBedUser.addNote(newNote, 2);
        Double newNotePosition = newNote.getPosition();
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(6, testBedUser.getNotes().size(), "Number of notes for User");
        assertEquals(newNotePosition, testBedUser.getNotes().get(2).getPosition(), "Position of 3rd Note");
    }

    @Test
    public void moveNoteToTopOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase noteToMove = testBedUser.getNotes().get(2);
        testBedUser.addNote(noteToMove, 0);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteToMove, testBedUser.getNotes().getFirst(), "First Note in list");
    }

    @Test
    public void moveNoteToBottomOfList() {
        User testBedUser = createFiveNoteTestBed();
        NoteBase noteToMove = testBedUser.getNotes().get(2);
        testBedUser.addNote(noteToMove, 5);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteToMove, testBedUser.getNotes().getLast(), "Last Note in list");
    }

    @Test
    public void moveNoteToMiddleOfList() {
        User testBedUser = createFiveNoteTestBed();
        // Move 1st note in between 3rd and 4th (index 2 and 3)
        NoteBase noteAbove = testBedUser.getNotes().get(2);
        NoteBase noteBelow = testBedUser.getNotes().get(3);
        NoteBase noteToMove = testBedUser.getNotes().getFirst();
        testBedUser.addNote(noteToMove, 2);
        testBedUser = commitAndRetrieveTestUser(testBedUser);
        assertEquals(noteAbove, testBedUser.getNotes().get(1), "2nd Note in list");
        assertEquals(noteToMove, testBedUser.getNotes().get(2), "3rd Note in list");
        assertEquals(noteBelow, testBedUser.getNotes().get(3), "4th Note in list");
    }

    @Test
    public void userNotesAreRetrievedFromDBInPositionOrder() {
        // Skip the automated User position handling here
        createFiveLinkTestBedOutOfPositionOrder().forEach(link -> testUser.getNotes().add(link));
        testUser = commitAndRetrieveTestUser(testUser);
        assertNotesAreInPositionOrder(testUser.getNotes());
    }

    @Test
    public void childNotesAreRetrievedFromDBInPositionOrder() {
        // ToDo: Add addChildren() method?
        Note testNote = getTestNote();
        for (Link link : createFiveLinkTestBedOutOfPositionOrder()) {
            // Skip the automated Note position handling here and manually add parent
            link.setParent(testNote);
            testNote.getChildNotes().add(link);
        }
        testNote = commitAndRetrieveTestNote(testNote);
        assertNotesAreInPositionOrder(testNote.getChildNotes());
    }

    @Test
    public void linksAreRetrievedFromDBInPositionOrder() {
        // ToDo: Clean up this code? Maybe add addChildren() and commitAndRetrieveTestNote()?
        Note testNote = getTestNote();
        // Skip the automated Note position handling here
        for (Link link : createFiveLinkTestBedOutOfPositionOrder()) { testNote.getLinks().add(link); }
        testNote = commitAndRetrieveTestNote(testNote);
        assertNotesAreInPositionOrder(testNote.getLinks());
    }
    // ToDo: Tests:
    //  - Test deletion as well?
}
