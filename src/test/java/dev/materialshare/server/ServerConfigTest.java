package dev.materialshare.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.materialshare.common.ProjectRegistry;
import org.junit.jupiter.api.Test;

class ServerConfigTest {
    @Test
    void defaultsAreTheBuiltInLimit() {
        assertEquals(ProjectRegistry.MAX_PROJECTS, ServerConfig.defaults().maxProjects());
    }

    @Test
    void brokenOrEmptyTextGivesDefaults() {
        for (String text : new String[] {"", "not json", "[]", "null", "{\"maxProjects\": \"x\"}"}) {
            assertEquals(ProjectRegistry.MAX_PROJECTS, ServerConfig.parse(text).maxProjects(), text);
        }
    }

    @Test
    void theNumberIsKeptInRange() {
        assertEquals(10, ServerConfig.parse("{\"maxProjects\":10}").maxProjects());
        assertEquals(ProjectRegistry.MAX_PROJECTS, ServerConfig.parse("{\"maxProjects\":100000}").maxProjects());
        assertEquals(1, ServerConfig.parse("{\"maxProjects\":-3}").maxProjects());
    }

    @Test
    void theWebPageIsOffAndLocalByDefault() {
        ServerConfig d = ServerConfig.parse("{\"maxProjects\":10}");
        assertEquals(false, d.webEnabled());
        assertEquals(ServerConfig.DEFAULT_WEB_PORT, d.webPort());
        assertEquals("127.0.0.1", d.webBind());
    }

    @Test
    void webSettingsAreReadAndChecked() {
        ServerConfig c = ServerConfig.parse("{\"web\":{\"enabled\":true,\"port\":9000,\"bind\":\"0.0.0.0\"}}");
        assertEquals(true, c.webEnabled());
        assertEquals(9000, c.webPort());
        assertEquals("0.0.0.0", c.webBind());
        ServerConfig bad = ServerConfig.parse("{\"web\":{\"enabled\":\"yes\",\"port\":80,\"bind\":\"evil.example.com\"}}");
        assertEquals(false, bad.webEnabled());
        assertEquals(1024, bad.webPort());
        assertEquals("127.0.0.1", bad.webBind());
        ServerConfig back = ServerConfig.parse(c.toJson());
        assertEquals(true, back.webEnabled());
        assertEquals(9000, back.webPort());
        assertEquals("0.0.0.0", back.webBind());
    }

    @Test
    void writtenFileReadsBackTheSame() {
        assertEquals(10, ServerConfig.parse(ServerConfig.parse("{\"maxProjects\":10}").toJson()).maxProjects());
    }
}
