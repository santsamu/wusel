package de.wildundweich.wusel;

import org.junit.Test;

import static org.junit.Assert.*;

public class ServerAddressTest {
    @Test public void acceptsLocalAddressesAndProxyBasePaths() {
        assertEquals(ServerAddress.DEFAULT, ServerAddress.parse(" http://homeassistant.local:8099 ").uri.toString());
        assertEquals("https://family.example/wusel/", ServerAddress.parse("https://family.example/wusel").uri.toString());
        assertTrue(ServerAddress.parse("http://[fd00::1]:8099").allows("http://[fd00::1]:8099/api/state"));
        assertTrue(ServerAddress.parse("http://192.168.1.8:8099").allows("http://192.168.1.8:8099/static/app.js"));
    }

    @Test public void limitsViewerToTheConfiguredOrigin() {
        ServerAddress server = ServerAddress.parse("https://wusel.example/");
        assertTrue(server.allows("https://WUSEL.example:443/api/state?q=1"));
        for (String target : new String[]{"http://wusel.example/", "https://wusel.example:8099/",
                "https://wusel.example.test/", "https://wusel.example@elsewhere.example/",
                "file:///tmp/index.html", "content://wusel.example/file", "intent://wusel.example/"}) {
            assertFalse(target, server.allows(target));
        }
    }

    @Test public void rejectsAmbiguousOrPrivateConfigurationInput() {
        for (String input : new String[]{"", "homeassistant.local", "/relative", "https://",
                "https://a.example:70000", "http://a.example:0", "ftp://a.example",
                "https://user:password@a.example", "https://a.example/?token=1", "https://a.example/#login"}) {
            assertThrows(input, IllegalArgumentException.class, () -> ServerAddress.parse(input));
        }
    }
}
