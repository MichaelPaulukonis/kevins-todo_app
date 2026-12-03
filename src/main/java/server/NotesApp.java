package server;

import server.note.*;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static server.database.HibernateUtil.*;
import static io.javalin.apibuilder.ApiBuilder.*;

// ToDo: Convert this class to be the application entry point
// ToDo: Add searchForContacts() API (can just search with noteType Contact)?
// ToDo: Track contacts by type (e.g. people and businesses)?
// ToDo: Have a mechanism to complete/deactivate notes and don't load them by default
// ToDo: Add Javadoc (this is the main program / entry point)!
//   E.g. user-defined versus internal categories
// ToDo: Add DEBUG logging (for exception context)
// ToDo: Can (or should) this class be a static singleton (how would that work with Hibernate)?
public class NotesApp {
    // ToDo: Create one universal logger for the whole app?
    private static final Logger LOG = LogManager.getLogger(NotesApp.class);

    public NotesApp() {
    }

    public void initialize() {
        // ToDo: Set up standard Note categories (e.g. scheduled, purchase, etc.)
    }

    public static void main(String[] args) {
        initializeTestTransactionManager();     // ToDo: Find a better way to initialize test vs. production runs
        Javalin app = Javalin.create(config -> {
                    config.jsonMapper(new JavalinJackson().updateMapper(objectMapper -> {
                        // Configure Jackson with the necessary polymorphic rules
                    }));
                    config.bundledPlugins.enableCors(cors -> {
                        cors.addRule(it -> it.allowHost("http://localhost:3000")); // For UI development
                    });
                    config.routes.apiBuilder(() -> {

                        path("/api/notes", () -> {

                            get("/{id}", ctx -> {
                                String id = ctx.pathParam("id");
                                NoteBase note = retrieveNoteFromDB(Long.parseLong(id));
                                if (note != null) {
                                    ctx.json(note);
                                } else {
                                    ctx.status(404);
                                }
                            });
                            path("/{id}/childnotes", () -> {
                                post(ctx -> {
                                    String parentId = ctx.pathParam("id");
                                    NoteBase incomingSubNote = ctx.bodyAsClass(NoteBase.class);
                                });
                            });
                        });
                    });
                });
        app.start(7000);
    }
}
