package ch.want.funnel.extension.util.wirelog;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import jakarta.xml.soap.SOAPMessage;

import org.apache.http.Header;
import org.apache.http.HttpRequest;

public interface WireLog {

    /**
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
    void addWire(HttpRequest httpRequest, Header[] responseHeaders, String responsePayload);

    void addWire(URI uri, SOAPMessage request, SOAPMessage response);

    Optional<String> getWireLog();
}
