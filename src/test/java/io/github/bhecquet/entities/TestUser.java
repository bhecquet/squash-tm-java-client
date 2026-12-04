package io.github.bhecquet.entities;

import io.github.bhecquet.SquashTMTest;
import kong.unirest.core.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class TestUser extends SquashTMTest {

    @BeforeMethod
    public void init() {
        User.configureEntity("user", "pwd", SERVER_URL + "/");
    }

    @Test
    public void testUserFromJson() {
        User user = User.fromJson(new JSONObject("{\"_type\":\"user\",\"id\":2,\"first_name\":\"Cath\",\"last_name\":\"Coll\",\"login\":\"S013613\"," +
                "\"email\":\"c@x.fr\",\"active\":true,\"group\":\"User\",\"teams\":[{\"_type\":\"team\",\"id\":8,\"name\":\"t\"," +
                "\"_links\":{\"self\":{\"href\":\"" + SERVER_URL + "/teams/8\"}}}],\"created_by\":\"admin\",\"created_on\":\"2013-06-28T12:54:14.000+00:00\"," +
                "\"last_connected_on\":\"2020-01-17T09:40:52.000+00:00\",\"_links\":{\"self\":{\"href\":\"" + SERVER_URL + "/users/2\"}}}"));
        Assert.assertEquals(user.getLogin(), "S013613");
        Assert.assertEquals(user.getFirstName(), "Cath");
        Assert.assertEquals(user.getEmail(), "c@x.fr");
        Assert.assertTrue(user.isActive());
        Assert.assertEquals(user.getGroup(), "User");
        Assert.assertEquals(user.getTeams().size(), 1);
        Assert.assertEquals(user.getCreatedBy(), "admin");
        Assert.assertEquals(user.getLastConnectedOn(), "2020-01-17T09:40:52.000+00:00");
    }
}
