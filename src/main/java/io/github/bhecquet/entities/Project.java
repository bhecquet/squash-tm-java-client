package io.github.bhecquet.entities;


import io.github.bhecquet.exceptions.BindCufException;
import io.github.bhecquet.exceptions.ConfigurationException;
import io.github.bhecquet.exceptions.NotImplementedException;
import io.github.bhecquet.exceptions.SquashTmException;
import kong.unirest.core.UnirestException;
import kong.unirest.core.json.JSONException;
import kong.unirest.core.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Project extends Entity {

    public static final String PROJECTS_URL = "projects";
    public static final String PROJECT_URL = "projects/%d";
    public static final String CAMPAIGNS_URL = "/campaigns";
    public static final String REQUIREMENTS_URL = "/requirements";
    public static final String TEAMS_URL = "teams";
    public static final String TEST_CASES_URL = "test-cases";

    public static final String TYPE_PROJECT = "project";

    public static final String PERMISSIONS_URL = "/permissions";

    private String label = "";
    private String description = "";

    public Project(String url, String type, int id, String name) {
        super(url, type, id, name);
    }

    /**
     * Reads label and description of the project.
     * Squash REST API does not provide creation date, creator or last modification date for projects
     */
    @Override
    public void completeDetails() {
        try {
            completeDetails(getJSonResponse(buildGetRequest(url)));
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("Cannot get details of project %s", name), e);
        }
    }

    void completeDetails(JSONObject json) {
        label = json.optString("label", "");
        description = json.optString("description", "");
    }

    public String getLabel() {
        return label;
    }

    /**
     * @return the project description (HTML as stored in Squash)
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return number of test cases of the project
     */
    public int getTestCaseCount() {
        try {
            JSONObject json = getJSonResponse(buildGetRequest(String.format("%s%s/%d/%s?size=1", apiRootUrl, PROJECTS_URL, id, TEST_CASES_URL)));
            return json.getJSONObject("page").getInt("totalElements");
        } catch (UnirestException | JSONException e) {
            throw new SquashTmException(String.format("Cannot get test case count of project %s", name), e);
        }
    }

    /**
     * Returns users and teams having a profile (role) on this project.
     * These are members, not necessarily contributors
     */
    @SuppressWarnings("unchecked")
    public List<ProjectMember> getMembers() {
        try {
            JSONObject json = getJSonResponse(buildGetRequest(url + PERMISSIONS_URL));
            List<ProjectMember> members = new ArrayList<>();
            JSONObject content = json.optJSONObject("content");
            if (content == null) {
                return members;
            }
            for (String role : content.keySet()) {
                for (JSONObject memberJson : (List<JSONObject>) content.getJSONArray(role).toList()) {
                    members.add(new ProjectMember(role,
                            memberJson.getString(FIELD_TYPE),
                            memberJson.getInt(FIELD_ID),
                            memberJson.optString("login", memberJson.optString(FIELD_NAME, ""))));
                }
            }
            return members;
        } catch (UnirestException | JSONException e) {
            throw new SquashTmException(String.format("Cannot get members of project %s", name), e);
        }
    }

    /**
     * Get project from its name
     *
     * @param projectName name of the projet to get
     */
    public static Project get(String projectName) {
        return getFromUrl(apiRootUrl + String.format("%s?projectName=%s", PROJECTS_URL, URLEncoder.encode(projectName, StandardCharsets.UTF_8)));
    }

    /**
     * Get project from its ID
     *
     * @param id id of the project to get
     */
    public static Project get(int id) {
        return getFromUrl((apiRootUrl + String.format(PROJECT_URL, id)));
    }

    public static Project getFromUrl(String url) {
        try {
            return fromJson(getJSonResponse(buildGetRequest(url)));
        } catch (UnirestException e) {
            throw new ConfigurationException(String.format("Projet at url %s does not exist or can't be accessed", url));
        }
    }

    /**
     * Returns the list of projects accessible to this user
     */
    public static List<Project> getAll() {
        try {
            JSONObject json = getPagedJSonResponse(buildGetRequest(apiRootUrl + PROJECTS_URL));

            List<Project> projects = new ArrayList<>();
            if (json.has(FIELD_EMBEDDED)) {
                for (JSONObject projectJson : (List<JSONObject>) json.getJSONObject(FIELD_EMBEDDED).getJSONArray(FIELD_PROJECTS).toList()) {
                    projects.add(Project.fromJson(projectJson));
                }
            }
            return projects;
        } catch (UnirestException e) {
            throw new SquashTmException("Cannot get all projects", e);
        }
    }

    public JSONObject asJson() {
        JSONObject json = new JSONObject();
        json.put(FIELD_TYPE, TYPE_PROJECT);
        json.put(FIELD_ID, id);
        json.put(FIELD_NAME, name);
        return json;
    }

    public static Project fromJson(JSONObject json) {
        try {
            Project project = new Project(
                    json.getJSONObject("_links").getJSONObject("self").getString("href"),
                    json.getString(FIELD_TYPE),
                    json.getInt(FIELD_ID),
                    json.getString(FIELD_NAME));
            project.completeDetails(json);
            return project;
        } catch (JSONException e) {
            throw new SquashTmException(String.format("Cannot create Project from JSON [%s] data: %s", json.toString(), e.getMessage()));
        }
    }

    /**
     * @deprecated Use Campaign.getAll instead
     */
    @Deprecated(since = "1.0.25")
    public List<Campaign> getCampaigns() {
        return getCampaigns("path,name,reference");
    }

    /**
     * @deprecated Use Campaign.getAll instead
     */
    @Deprecated(since = "1.0.25")
    public List<Campaign> getCampaigns(String fields) {
        JSONObject json;
        try {
            json = getPagedJSonResponse(buildGetRequest(url + CAMPAIGNS_URL + "?sort=id&fields=" + URLEncoder.encode(fields, StandardCharsets.UTF_8)));
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("Cannot get list of campaigns for project %s: %s", name, e.getMessage()));
        }

        List<Campaign> campaigns = new ArrayList<>();
        if (json.has(FIELD_EMBEDDED)) {
            for (JSONObject folderJson : (List<JSONObject>) json.getJSONObject(FIELD_EMBEDDED).getJSONArray(FIELD_CAMPAIGNS).toList()) {
                Campaign newCampaign = Campaign.fromJson(folderJson);
                try {
                    newCampaign.setPath(folderJson.getString("path"));
                } catch (JSONException e) {
                    // no path present
                }
                try {
                    newCampaign.readCustomFields(folderJson.getJSONArray(FIELD_CUSTOM_FIELDS));
                } catch (JSONException e) {
                    // no custom fields
                }
                campaigns.add(newCampaign);
            }
        }
        return campaigns;

    }

    /**
     * Adds permissions to a project
     *
     * @param profileId   ID of the profile to affect users / teams
     * @param userTeamIds List of user/team ids
     */
    public Clearance setClearances(int profileId, List<Integer> userTeamIds) {
        try {
            JSONObject json = getJSonResponse(buildPostRequest(url + String.format("/clearances/%d/users/%s", profileId, userTeamIds.stream().map(i -> Integer.toString(i)).collect(Collectors.joining(",")))));
            return new Clearance(
                    json.getJSONObject("_links").getJSONObject("self").getString("href"),
                    "clearance",
                    0,
                    "");
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("Cannot set clearances for project %s and profile %d", name, profileId), e);
        }
    }

    /**
     * Remove permissions of given users to the project
     *
     * @param userTeamIds ID of the user/team for which we remove permission
     * @return Squash reply
     */
    public JSONObject deleteClearances(List<Integer> userTeamIds) {
        try {
            return getJSonResponse(buildDeleteRequest(url + String.format("/users/%s", userTeamIds.stream().map(i -> Integer.toString(i)).collect(Collectors.joining(",")))));
        } catch (UnirestException e) {
            throw new SquashTmException(String.format("Cannot set clearances for project %s and team %s", name, userTeamIds.stream().map(i -> Integer.toString(i)).collect(Collectors.joining(","))), e);
        }
    }

    /**
     * Return list of testcases from project
     */
    public List<TestCase> getTestCases() {
        try {
            JSONObject json = getPagedJSonResponse(buildGetRequest(String.format("%s%s/%d/%s?sort=id", apiRootUrl, PROJECTS_URL, id, TEST_CASES_URL)));

            List<TestCase> testCases = new ArrayList<>();
            if (json.has(FIELD_EMBEDDED)) {
                for (JSONObject testCaseJson : (List<JSONObject>) json.getJSONObject(FIELD_EMBEDDED).getJSONArray(FIELD_TEST_CASES).toList()) {
                    testCases.add(TestCase.fromJson(testCaseJson));
                }
            }
            return testCases;
        } catch (UnirestException e) {
            throw new SquashTmException("Cannot get list of test cases", e);
        }
    }

    /**
     * Bind the custom field searched by its code to the provided entityType
     *
     * @param customFieldCode the code of custom field
     * @param entityType      One of "REQUIREMENT_FOLDER", "CAMPAIGN_FOLDER", "TESTCASE_FOLDER", "TEST_CASE", "TEST_STEP", "CAMPAIGN", "ITERATION", "TEST_SUITE", "REQUIREMENT_VERSION", "EXECUTION, EXECUTION_STEP"
     */
    public void bindCustomField(String customFieldCode, String entityType) {
        List<String> allowedEntities = List.of("REQUIREMENT_FOLDER", "CAMPAIGN_FOLDER", "TESTCASE_FOLDER", "TEST_CASE", "TEST_STEP", "CAMPAIGN", "ITERATION", "TEST_SUITE", "REQUIREMENT_VERSION", "EXECUTION, EXECUTION_STEP");
        CustomField customField = CustomField.getByCode(customFieldCode);
        if (customField == null) {
            throw new ConfigurationException(String.format("No custom field with code %s exist in this instance", customFieldCode));
        }

        if (!allowedEntities.contains(entityType)) {
            throw new ConfigurationException(String.format("Entity type %s is not allowed: REQUIREMENT_FOLDER, CAMPAIGN_FOLDER, TESTCASE_FOLDER, TEST_CASE, TEST_STEP, CAMPAIGN, ITERATION, TEST_SUITE, REQUIREMENT_VERSION, EXECUTION, EXECUTION_STEP", entityType));
        }

        try {
            buildPostRequest(url + "/custom-fields/" + entityType)
                    .queryString("cufId", customField.getId())
                    .body("cufId=" + customField.getId())
                    .asString()
                    .ifFailure(response -> {
                        throw new BindCufException(String.format("Cannot bind custom field '%s' to project %s: %s", customFieldCode, name, response.getBody()));
                    });
        } catch (UnirestException e) {
            throw new SquashTmException("Cannot bing CUF", e);
        }
    }

}
