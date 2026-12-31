package ch.want.funnel.extension.util.wirelog;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import jakarta.xml.soap.SOAPMessage;

public interface WireLog {

    /**
     * Log headers and payload. The caller should ensure that the {@code requestHeaders} includes information on method, path, query and
     * protocol. The caller should ensure that the {@code responseHeaders} contains information on the HTTP return status.
     *
     * @param requestHeaders
     *            Must not be null
     * @param requestPayload
     *            Can be null
     * @param responseHeaders
     *            Must not be null
     * @param responsePayload
     *            Can be null
     */
    void addWire(Map<String, String> requestHeaders, String requestPayload, Map<String, String> responseHeaders, String responsePayload);

    /**
     * Convenience-method which reads headers and assumes the request entity is repeatable.
     *
     * @param httpRequest
     * @param responseHeaders
     * @param responsePayload
     */
    void addWire(org.apache.http.HttpRequest httpRequest, org.apache.http.HttpResponse httpResponse, String responsePayload);

    void addWire(org.apache.hc.core5.http.HttpRequest httpRequest, org.apache.hc.core5.http.HttpResponse httpResponse, String responsePayload);

    void addWire(URI uri, SOAPMessage request, SOAPMessage response);

    Optional<String> getWireLog();
}
