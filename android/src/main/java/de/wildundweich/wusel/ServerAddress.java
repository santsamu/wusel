package de.wildundweich.wusel;

import java.net.URI;

final class ServerAddress {
    static final String DEFAULT = "http://homeassistant.local:8099/";
    final URI uri;

    private ServerAddress(URI uri) {
        this.uri = uri;
    }

    static ServerAddress parse(String input) {
        URI uri = URI.create(input.trim());
        if (!isWebAddress(uri) || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Expected a Wusel server address");
        }
        String url = uri.toASCIIString();
        return new ServerAddress(URI.create(url.endsWith("/") ? url : url + "/"));
    }

    private static boolean isWebAddress(URI uri) {
        return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getRawUserInfo() == null
                && uri.getPort() != 0 && uri.getPort() <= 65535;
    }

    private static int port(URI uri) {
        if (uri.getPort() != -1) return uri.getPort();
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    boolean allows(String url) {
        try {
            URI target = URI.create(url);
            return isWebAddress(target) && uri.getScheme().equalsIgnoreCase(target.getScheme())
                    && uri.getHost().equalsIgnoreCase(target.getHost()) && port(uri) == port(target);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
