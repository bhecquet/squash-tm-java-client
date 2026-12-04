package io.github.bhecquet.entities;

import io.github.bhecquet.exceptions.SquashTmException;
import kong.unirest.core.UnirestException;
import kong.unirest.core.json.JSONException;
import kong.unirest.core.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Squash user. The login is used as badge (e.g. S013613): the API has no separate badge field
 */
public class User extends Entity {

    public static final String USERS_URL = "users";
    private static final String USER_URL = "users/%d";
    private static final String FIELD_LOGIN = "login";

    private String login = "";
    private String firstName = "";
    private String lastName = "";
    private String email = "";
    private boolean active;
    private String group = "";
    private List<Team> teams = new ArrayList<>();
    private String createdBy = "";
    private String createdOn = "";
    private String lastConnectedOn = "";

    protected User(String url, String type, int id, String login) {
        super(url, type, id, login);
        this.login = login;
    }

    @Override
    public void completeDetails() {
        try {
            completeDetails(getJSonResponse(buildGetRequest(url)));
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("Cannot get details of user %s", login), e);
        }
    }

    @SuppressWarnings("unchecked")
    void completeDetails(JSONObject json) {
        firstName = json.optString("first_name", "");
        lastName = json.optString("last_name", "");
        email = json.optString("email", "");
        active = json.optBoolean("active", false);
        group = json.optString("group", "");
        createdBy = json.optString("created_by", "");
        createdOn = json.optString("created_on", "");
        lastConnectedOn = json.optString("last_connected_on", "");
        teams = new ArrayList<>();
        if (json.optJSONArray(FIELD_TEAMS) != null) {
            for (JSONObject teamJson : (List<JSONObject>) json.getJSONArray(FIELD_TEAMS).toList()) {
                teams.add(Team.fromJson(teamJson));
            }
        }
    }

    public static User fromJson(JSONObject json) {
        try {
            User user = new User(
                    json.getJSONObject("_links").getJSONObject("self").getString("href"),
                    json.getString(FIELD_TYPE),
                    json.getInt(FIELD_ID),
                    json.getString(FIELD_LOGIN));
            user.completeDetails(json);
            return user;
        } catch (JSONException e) {
            throw new SquashTmException(String.format("Cannot create User from JSON [%s] data: %s", json.toString(), e.getMessage()));
        }
    }

    public static User get(int id) {
        try {
            return fromJson(getJSonResponse(buildGetRequest(apiRootUrl + String.format(USER_URL, id))));
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("User %d does not exist or can't be accessed", id), e);
        }
    }

    @SuppressWarnings("unchecked")
    public static List<User> getAll() {
        try {
            JSONObject json = getPagedJSonResponse(buildGetRequest(apiRootUrl + USERS_URL));
            List<User> users = new ArrayList<>();
            if (json.has(FIELD_EMBEDDED)) {
                for (JSONObject userJson : (List<JSONObject>) json.getJSONObject(FIELD_EMBEDDED).getJSONArray(USERS_URL).toList()) {
                    users.add(fromJson(userJson));
                }
            }
            return users;
        } catch (UnirestException e) {
            throw new SquashTmException("Cannot get all users", e);
        }
    }

    /**
     * @return the login, which is used as badge
     */
    public String getLogin() {
        return login;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * @return "Admin" or "User"
     */
    public String getGroup() {
        return group;
    }

    public List<Team> getTeams() {
        return teams;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getCreatedOn() {
        return createdOn;
    }

    public String getLastConnectedOn() {
        return lastConnectedOn;
    }
}
