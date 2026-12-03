package server.database;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.*;
import server.categories.Category;
import server.note.User;

import java.util.Set;

import static server.NoteTestHelper.*;

public class DBTestBase {
    static User testUser;    // ToDo: Temporary placeholder
    static final Set<Category> testCategories = Set.of(Category.of("Category1"), Category.of("Category2"));

    @BeforeAll
    public static void setUpTestSessionFactory() {
        initializeTestSessionFactory();
    }

    @BeforeEach
    public void initialize() throws Exception {
        resetTestDB();
        // ToDo: May not need this?
        testUser = getTestUser();
        // testUser = trxMgr.runTransaction(session -> { return session.merge(getTestUser()); });
    }

    @AfterEach
    public void testCleanup() {
        // ToDo: Do I need to clean up testSessionFactory here (currently done in @AfterAll)?
        resetNoteNumber();
    }

    @AfterAll
    public static void closeSessionFactory() {
        closeTestSessionFactory();
    }
}
