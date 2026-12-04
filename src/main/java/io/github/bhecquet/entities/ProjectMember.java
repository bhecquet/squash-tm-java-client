package io.github.bhecquet.entities;

/**
 * A user or a team having a profile (role) on a project
 */
public class ProjectMember {

    private final String role;
    private final String type;
    private final int id;
    private final String name;
    private User user;

    public ProjectMember(String role, String type, int id, String name) {
        this.role = role;
        this.type = type;
        this.id = id;
        this.name = name;
    }

    /**
     * @return profile code, e.g. "project_viewer"
     */
    public String getRole() {
        return role;
    }

    /**
     * @return "user" or "team"
     */
    public String getType() {
        return type;
    }

    public boolean isUser() {
        return "user".equals(type);
    }

    /**
     * Loads the full user (name, email, group, teams...) from Squash, once
     *
     * @return the user, or null if this member is a team
     */
    public User getUser() {
        if (!isUser()) {
            return null;
        }
        if (user == null) {
            user = User.get(id);
        }
        return user;
    }

    public int getId() {
        return id;
    }

    /**
     * @return login for a user, name for a team
     */
    public String getName() {
        return name;
    }
}
