package server;

import org.hibernate.SessionFactory;
import server.categories.Category;
import server.categories.MediaType;
import server.database.HibernateUtil;
import server.element.Address;
import server.element.Phone;
import server.note.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static server.note.Contact.*;

public class NoteTestHelper extends HibernateUtil {
    private static SessionFactory testSessionFactory;
    private static final Random rand = new Random();

    // ======================== Note Test Helper Methods ======================
    // ToDo: Will static variables work if the tests are run in parallel?
    public static void initializeTestSessionFactory() { testSessionFactory = getSessionFactory(true); }
    // ToDo: Add null test for testSessionFactory?
    public static void resetTestDB() { testSessionFactory.getSchemaManager().truncateMappedObjects(); }
    public static void closeTestSessionFactory() { if (testSessionFactory != null) { testSessionFactory.close(); }}
    public static void testDBConnection() {
        trxMgr.runTransaction(testSession -> {
            assertTrue(testSession.isOpen(), "Test session is open");
            assertFalse(testSession.getProperties().isEmpty(), "Expected non-empty properties for open DB session");
        });
    }

    public static void resetNoteNumber() { noteNumber = 1; }

    public static Note createGenericTestNote() {
        return createGenericTestNote(null);
    }

    public static final String defaultBaseName = "Test Note";
    protected static Note createGenericTestNote(String baseName) {
        noteNumber++;
        // ToDo: MP: Use a GUID instead of adding noteNumber?
        String name = (baseName == null ? defaultBaseName : baseName) + " #" + noteNumber;
        return new Note(name, "Description for " + name);
    }

    // ToDo: Create test API that can add a specified list of Element types?
    private static final int numberOfElementTypes = 5;
    private static int contactCount = 0, songCount = 0, linkCount = 0, eventCount = 0, noteCount = 0;

    // ToDo: Make sure all Note-type objects are covered
    // ToDo: Rename to getRandomNoteType()?
    public static NoteBase getRandomNoteElement() {
        int elementTypeIndex = rand.nextInt(numberOfElementTypes);
        return switch (elementTypeIndex) {
            case 0 -> {
                contactCount++;
                yield newPerson("First", "Contact" + contactCount).addPhoneNumber("345-5679", Phone.PhoneType.WORK)
                        .addAddress(new Address().setAddress1("222 2nd St.").setCity("Menlo Park"));
            }
            case 1 -> {
                songCount++;
                Entity owner = new Entity("The Who", null, Entity.EntityType.ARTIST);
                yield new Product("Who Song #" + songCount).setOwner(owner)
                        .setType(Category.of(MediaType.SONG)).setPrice(5.99);
            }
            case 2 -> {
                linkCount++;
                yield new Link("Web Site #" + linkCount, "http://website" + linkCount + ".com");
            }
            case 3 -> {
                eventCount++;
                yield new ScheduleItem("Event #" + eventCount, null, "2020-07-03 00:00:00 AM");
            }
            case 4 -> {
                noteCount++;
                yield new Note("Note #" + noteCount);
            }
            default -> throw new RuntimeException("Illegal note element index: " + elementTypeIndex
                    + " (maximum is " + (numberOfElementTypes - 1) + ")");
        };
    }

    protected static Note createGenericTestNoteWithRandomElements(int numberOfElements) {
        return createGenericTestNoteWithRandomElements(null, numberOfElements);
    }

    protected static Note createGenericTestNoteWithRandomElements(String baseName, int numberOfElements) {
        Note testNote = createGenericTestNote(baseName);
        for (int i = 0; i < numberOfElements; i++) {
            testNote.addChildNote(getRandomNoteElement());
        }
        return testNote;
    }

    protected static void clearChildNotes(Note note) {
        note.getChildNotes().clear();
    }

    public static void commitTestNotesWithNames(List<String> names) {
        for (String name : names) {
            commitNoteToDB(new Note(name));
        }
    }

    // Assigns random categories if categories is null
    public static void commitTestNotesWithCategories(int numberOfNotes, Set<Category> categories) {
        for (int i = 0; i < numberOfNotes; i++) {
            Set<Category> testCats = categories == null ?
                    Set.of(Category.of(MediaType.get().getRandomTag())) : categories;
            commitNoteToDB(NoteTestHelper.createGenericTestNote().addCategories(testCats));
        }
    }

    // Add 5 ScheduleItem notes in non-date order
    public static void createFiveScheduleItemTestBed() {
        commitNoteToDB(new ScheduleItem("Event 4", null, "2020-07-03 10:00:01 AM"));
        commitNoteToDB(new ScheduleItem("Event 1", null, "2020-07-01 09:00:00 PM"));
        commitNoteToDB(new ScheduleItem("Event 3", null, "2020-07-03 10:00:00 AM"));
        commitNoteToDB(new ScheduleItem("Event 2", null, "2020-07-02 05:00:00 PM"));
        commitNoteToDB(new ScheduleItem("Event 5", null, "2020-07-03 10:00:01 AM"));
    }

    // Used for position tests
    public static List<Link> createFiveLinkTestBedOutOfPositionOrder() {
        List<Link> links = new ArrayList<>();
        for (double position : new double[] {3.0, 5.0, 1.0, 4.0, 2.0}) {
            Link newLink = getGoogleLink();
            newLink.setPosition(position);   // Skip the automated position handling here
            links.add(newLink);
        }
        return links;
    }

    public static <T extends NoteBase> void assertNotesAreInPositionOrder(List<T> notes) {
        assert !(notes == null || notes.isEmpty()): "Cannot check order on empty list";
        double lastPosition = notes.getFirst().getPosition();
        // Confirm that notes are retrieved from the DB in position order
        for (int i = 1; i < notes.size(); i++) {
            double currentPosition = notes.get(i).getPosition();
            assertTrue(lastPosition < currentPosition, "Position of note at " + i
                    + " (" + currentPosition + ") is greater than position of previous note (" + lastPosition + ")");
            lastPosition = currentPosition;
        }
    }

    public static final int partitionCount = 4;
    // Creates notes for testing AND and OR category queries
    // ToDo: Document this method (I think the idea is to return notes with BOOK, FILM, both, or no tags)
    public static Set<Category> commitNotesWithMultipleCategories() {
        final List<Category> categories = List.of(Category.of(MediaType.BOOK), Category.of(MediaType.FILM));
        trxMgr.runTransaction(testSession -> {
            List<? extends NoteBase> notes = createTestNotes(partitionCount*3);
            for (int i = 0; i < partitionCount*3; i++) {
                NoteBase note = notes.get(i);
                if (i < partitionCount * 2) {
                    note.addCategory(categories.getFirst());
                }
                if (i >= partitionCount) {
                    note.addCategory(categories.get(1));
                }
                testSession.persist(note);
            }
        });
        return Set.copyOf(categories);
    }

    // ToDo: Temporary for testing (assumes the DB only has one user)
    public static User retrieveTestUserFromDB() {
        return trxMgr.runTransaction(session -> {
            return session.createSelectionQuery("FROM User", User.class).getResultList().getFirst();
        });
    }
    public static User createFiveNoteTestBed() {
        User testBedUser = getTestUser();
        for (NoteBase note : createTestNotes(5)) {
            testBedUser.addNoteAtEndOfList(note);
        }
        return commitUserToDB(testBedUser);
    }

    public static void assertContactHasExpectedNumberOfAddressesPhoneNumbersAndEmails(int expected, Contact contact) {
        assertEquals(expected, contact.getAddresses().size(), "Number of addresses");
        assertEquals(expected, contact.getPhoneNumbers().size(), "Number of Phone numbers");
        assertEquals(expected, contact.getEmails().size(), "Number of Emails");
    }

    private static int noteNumber = 1;
    public static NoteBase getSimpleNote() {
        return new NoteBase("Simple Note #" + noteNumber, "NoteBase object" + noteNumber++);
    }

    public static Note getTestNote() {
        return new Note("Note #" + noteNumber, "Test note #" + noteNumber++);
    }

    private static int personNumber = 1;
    public static Contact getTestPerson() {
        return Contact.newPerson("FirstName" + personNumber, "LastName" + personNumber++);
    }

    private static int businessNumber = 1;
    public static Contact getTestBusiness() {
        return Contact.newBusiness("Business#" + businessNumber, "Description for business #" + businessNumber++);
    }

    public static User getTestUser() { return new User("Kevin Kraft"); }

    public static Link getGoogleLink() {
        return new Link("Google", null, "http://google.com");
    }

    public static Entity getTestArtist() {
        return new Entity("Grand Funk", null, Entity.EntityType.ARTIST);
    }

    private static int productNumber = 1;
    public static Product getTestProduct() {
        return new Product("Product #" + productNumber++)
                .setOwner(getTestArtist()).setPrice(5.99).setType(MediaType.SONG);
    }

    private static int eventNumber = 1;
    public static ScheduleItem getTestScheduleItem() {
        return new ScheduleItem("Event#" + eventNumber, null, LocalDateTime.now().plusDays(eventNumber++));
    }

    public static User commitAndRetrieveTestUser(User user) {
        User savedUser = commitUserToDB(user);
        return retrieveUserFromDB(savedUser);
    }

    public static List<NoteBase> createTestNotes(int noteCount) {
        List<NoteBase> newNotes = new ArrayList<>(noteCount);
        for (int i = 0; i < noteCount; i++) {
            newNotes.add(createGenericTestNote());
        }
        return newNotes;
    }

    public static <T extends NoteBase> T commitAndRetrieveTestNote(T note) {
        return retrieveNoteFromDB(commitNoteToDB(note));
    }

    public static List<NoteBase> commitAndRetrieveTestNotes(int noteCount) {
        return createTestNotes(noteCount).stream().map(note -> Objects.requireNonNull(commitNoteToDB(note),
                "Failed to commit Note to DB: " + note.getName())).toList();
    }
}
