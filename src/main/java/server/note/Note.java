package server.note;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

import static server.NoteUtils.insertNote;

/**
 * This is the base class for all Note elements.
 *
 * The setter methods return the "this" object to allow for chaining.
 */
@jakarta.persistence.Entity
@DiscriminatorValue("NOTE")
public class Note extends NoteBase {
    // Maps the relationship using the 'parent' field declared in NoteBase
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("position ASC")    // For UI Note ordering
    private final List<NoteBase> childNotes = new ArrayList<>();    // ToDo: Rename "children"?
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "note_id")     // Allows the Note->Link relationship to be one-way
    @OrderBy("position ASC")    // For UI Note ordering
    private final List<Link> links = new ArrayList<>();

    public Note(String newName, String newDescription) {
        super(newName, newDescription);
    }

    protected Note() {}   // No-arg constructor required by Hibernate

    public Note(String newName) { this(newName, null); }

    public List<NoteBase> getChildNotes() { return childNotes; }
    // ToDo: Add version that takes Note instead of index?
    public NoteBase getChildNote(int index) { return childNotes.get(index); }
    public Note addChildNote(NoteBase childNote, int index) {
        insertNote(childNote, index, childNotes);
        childNote.setParent(this);   // Must be called AFTER insertNote() (which sets parent == null by default)!
        return this;
    }
    // Adding Notes at end of list by default for now
    public <T extends NoteBase> Note addChildNote(T childNote) { return addChildNote(childNote, childNotes.size()); }
    @SuppressWarnings("unchecked")
    public <T extends NoteBase> T removeChildNote(NoteBase childNote) {
        childNote.setParent(null);
        childNotes.remove(childNote);
        return (T)childNote;
    }
    // Adding Links at end of list by default for now
    public Note addLink(Link link) { addLink(link, getLinks().size()); return this; }
    public Note addLink(Link link, int index) { insertNote(link, index, links); return this; }
    public List<Link> getLinks() { return links; }
    public Link getLink(int index) { return links.get(index); }
    // ToDo: This doesn't seem to work?
    public Link getLink(Link link) { return links.stream().filter(l -> l == link).findFirst().orElse(null); }
    public boolean hasChildNotes() { return !childNotes.isEmpty(); }

    // ToDo: Add more info to this (e.g. categories, tags, elements)?
    // ToDo: Add loop over elements
    @Override
    public String toString() {
        String result = name;
        if (description != null && !description.isEmpty()) {
            result += "\n" + description;
        }
        return result;
    }
}
