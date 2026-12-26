package ch.want.funnel.extension.util.wirelog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

import jakarta.xml.soap.MimeHeader;
import jakarta.xml.soap.MimeHeaders;
import jakarta.xml.soap.SOAPMessage;

import org.apache.http.HttpEntity;
import org.apache.http.HttpMessage;
import org.apache.http.HttpRequest;
import org.apache.http.HttpResponse;
import org.apache.http.ParseException;
import org.apache.http.client.methods.HttpEntityEnclosingRequestBase;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WireLogImpl implements WireLog {

    private static final Logger LOG = LoggerFactory.getLogger(WireLogImpl.class);
    private final StringBuilder wireLog = new StringBuilder();

    @Override
    public void addWire(final HttpRequest request, final HttpResponse response) {
        // Apache HTTP 4
        addWireLogBreak();
        Map<String, String> headers = getHeaders(request);
        String payload = null;
        if (request instanceof final HttpEntityEnclosingRequestBase requestWithEntity) {
            payload = getString(requestWithEntity.getEntity());
        }
        addWireLog(payload, headers, Direction.SENDING);
        headers = getHeaders(response);
        payload = getString(response.getEntity());
        addWireLog(payload, headers, Direction.RECEVING);
    }

    @Override
    public void addWire(final SOAPMessage request, final SOAPMessage response) {
        addWireLogBreak();
        addWire(request, Direction.SENDING);
        addWire(response, Direction.RECEVING);
    }

    @Override
    public Optional<String> getWireLog() {
        return Optional.ofNullable(wireLog)
            .map(StringBuilder::toString)
            .filter(s -> !s.isEmpty());
    }

    private final Map<String, String> getHeaders(final HttpMessage httpMessage) {
        final Map<String, String> headers = new HashMap<>();
        Arrays.stream(httpMessage.getAllHeaders())
            .forEach(h -> headers.put(h.getName(), h.getValue()));
        return headers;
    }

    private String getString(final HttpEntity entity) {
        if (entity == null) {
            return null;
        }
        try {
            return EntityUtils.toString(entity);
        } catch (ParseException | IOException e) {
            LOG.warn(e.getMessage(), e);
            return "Failed to read HTTP payload, exception was: " + e.getMessage();
        }
    }

    private void addWire(final SOAPMessage soapMessage, final Direction direction) {
        final Map<String, String> headers = new HashMap<>();
        final MimeHeaders mimeHeaders = soapMessage.getMimeHeaders();
        if (mimeHeaders != null) {
            for (final Iterator<MimeHeader> iterator = mimeHeaders.getAllHeaders(); iterator.hasNext();) {
                final MimeHeader header = iterator.next();
                headers.put(header.getName(), header.getValue());
            }
        }
        try (final ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            soapMessage.writeTo(out);
            final String soapXml = out.toString(StandardCharsets.UTF_8)
                .replaceFirst("([<:])Password>.*?</", "$1Password>xxxxxxxxxxxxx</");
            addWireLog(soapXml, headers, direction);
        } catch (final Exception e) {
            LOG.warn(e.getMessage(), e);
            wireLog.append("Failed to load SOAP message (")
                .append(e.getMessage())
                .append(")");
        }
    }

    private void addWireLogBreak() {
        addWireLog(ZonedDateTime.now(ZoneOffset.UTC).toString(), " ------------------");
    }

    private void addWireLog(final String payload, final Map<String, String> headers, final Direction direction) {
        if (headers != null) {
            headers.entrySet().forEach(e -> addWireLog(direction.prefix, " ", e.getKey(), ": ", e.getValue()));
        }
        if (payload != null) {
            addWireLog("");
            addWireLog(payload);
        }
    }

    private void addWireLog(final String... lineParts) {
        final StringBuilder line = new StringBuilder();
        Arrays.stream(lineParts).forEach(line::append);
        wireLog.append(obfuscate(line.toString())).append("\n");
    }

    /**
     * This is a performance-critical method, thus regexps are not used. Replaces
     *
     * <pre>
     * >> "client_id=gtp_ro&client_secret=216cc84e-a4ba-46f3-ad0b-dc74f34efb8b&grant_type=password..."
     * >> "Authorization: Bearer eyJ0eXAiOiJKV1.....
     * << "{"token_type":"Bearer","expires_in":3599,"ext_expires_in":3599,"access_token":"eyJ0eXAiO...
     * </pre>
     */
    private String obfuscate(final String s) {
        if (s == null) {
            return null;
        }
        final int authHeaderIndex = s.indexOf("Authorization");
        if (authHeaderIndex >= 0) {
            return s.substring(0, authHeaderIndex) + "Authorization: xxxxxxxxxxx\"" + System.lineSeparator();
        }
        final int secretIndex = s.indexOf("client_secret");
        if (secretIndex >= 0) {
            // potentially cutting of the rest of the OAuth request
            return s.substring(0, secretIndex) + "client_secret=xxxxxxxxxxx[...]" + System.lineSeparator();
        }
        final int accessTokenIndex = s.indexOf("access_token");
        if (accessTokenIndex >= 0) {
            // potentially removing some additional JSON nodes
            return s.substring(0, accessTokenIndex) + "access_token\": \"xxxxxxxxxxx\"[...]" + System.lineSeparator();
        }
        return s;
    }

    private enum Direction {

        SENDING(">"), RECEVING("<");

        private final String prefix;

        private Direction(final String prefix) {
            this.prefix = prefix;
        }
    }
}
