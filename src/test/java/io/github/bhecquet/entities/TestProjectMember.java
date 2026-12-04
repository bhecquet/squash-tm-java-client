package io.github.bhecquet.entities;

import io.github.bhecquet.SquashTMTest;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class TestProjectMember extends SquashTMTest {

    @BeforeMethod
    public void init() {
        Entity.configureEntity("user", "pwd", SERVER_URL + "/");
    }

    @Test
    public void testGetUser() {
        createServerMock("GET", "/users/12", 200, "{\"_type\":\"user\",\"id\":12,\"login\":\"S057684\",\"first_name\":\"Jean\",\"last_name\":\"Dupont\"," +
                "\"_links\":{\"self\":{\"href\":\"" + SERVER_URL + "/users/12\"}}}");
        ProjectMember member = new ProjectMember("project_viewer", "user", 12, "S057684");
        Assert.assertEquals(member.getUser().getLastName(), "Dupont");
    }

    @Test
    public void testGetUserOfTeam() {
        Assert.assertNull(new ProjectMember("advanced_tester", "team", 54, "team1").getUser());
    }
}
