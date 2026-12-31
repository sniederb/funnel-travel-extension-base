package ch.want.funnel.extension.util.wirelog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.xml.soap.MimeHeader;
import jakarta.xml.soap.MimeHeaders;
import jakarta.xml.soap.SOAPMessage;

import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpMessage;
import org.apache.http.HttpRequest;
import org.apache.http.HttpResponse;
import org.apache.http.ParseException;
import org.apache.http.client.methods.HttpEntityEnclosingRequestBase;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WireLogImpl implements WireLog {

    private static final Logger LOG = LoggerFactory.getLogger(WireLogImpl.class);
    private final StringBuilder wireLog = new StringBuilder();
    private final List<String> obfuscateHeaders;

    public WireLogImpl() {
        this(org.apache.http.HttpHeaders.AUTHORIZATION);
    }

    public WireLogImpl(final String... obfuscateHeaders) {
        if ((obfuscateHeaders == null) || (obfuscateHeaders.length == 0)) {
            this.obfuscateHeaders = List.of(org.apache.http.HttpHeaders.AUTHORIZATION);
        } else {
            this.obfuscateHeaders = Arrays.asList(obfuscateHeaders);
        }
    }

    @Override
    public void addWire(final HttpRequest httpRequest, final HttpResponse httpResponse, final String responsePayload) {
        final Map<String, String> requestHeaders = getHeaders(httpRequest);
        String requestPayload = null;
        if (httpRequest instanceof final HttpEntityEnclosingRequestBase requestWithEntity) {
            try {
                requestPayload = EntityUtils.toString(requestWithEntity.getEntity());
            } catch (ParseException | IOException e) {
                requestPayload = "Failed to read HTTP payload, exception was: " + e.getMessage();
            }
        }
        final Map<String, String> responseHeadersMap = getHeaders(httpResponse);
        addWire(requestHeaders, requestPayload, responseHeadersMap, responsePayload);
    }

    @Override
    public void addWire(final org.apache.hc.core5.http.HttpRequest httpRequest, final org.apache.hc.core5.http.HttpResponse httpResponse,
            final String responsePayload) {
        final Map<String, String> requestHeaders = getHeaders(httpRequest);
        String requestPayload = null;
        if (httpRequest instanceof final org.apache.hc.core5.http.HttpEntityContainer requestWithEntity) {
            try {
                requestPayload = org.apache.hc.core5.http.io.entity.EntityUtils.toString(requestWithEntity.getEntity());
            } catch (org.apache.hc.core5.http.ParseException | IOException e) {
                requestPayload = "Failed to read HTTP payload, exception was: " + e.getMessage();
            }
        }
        final Map<String, String> responseHeadersMap = getHeaders(httpResponse);
        addWireLog(requestPayload, requestHeaders, Direction.SENDING);
        addWireLog(responsePayload, responseHeadersMap, Direction.RECEVING);
    }

    @Override
    public void addWire(final Map<String, String> requestHeaders, final String requestPayload, final Map<String, String> responseHeaders,
            final String responsePayload) {
        addWireLog(requestPayload, requestHeaders, Direction.SENDING);
        addWireLog(responsePayload, responseHeaders, Direction.RECEVING);
    }

    @Override
    public void addWire(final URI uri, final SOAPMessage request, final SOAPMessage response) {
        addWire(uri, request, Direction.SENDING);
        addWire(null, response, Direction.RECEVING);
    }

    @Override
    public Optional<String> getWireLog() {
        return Optional.ofNullable(wireLog)
            .map(StringBuilder::toString)
            .filter(s -> !s.isEmpty());
    }

    private void addWire(final URI uri, final SOAPMessage soapMessage, final Direction direction) {
        final Map<String, String> headers = new LinkedHashMap<>();
        if (uri != null) {
            final String resource = Stream.of(uri.getPath(), uri.getQuery())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("?"));
            headers.put("Request", "POST %s".formatted(resource));
            headers.put("Host", uri.getHost());
        }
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
        addWireLog(ZonedDateTime.now(ZoneOffset.UTC).toString(), " ------------------------------------");
        addWireLog("");
    }

    private void addWireLog(final String payload, final Map<String, String> headers, final Direction direction) {
        addWireLogBreak();
        if (headers != null) {
            headers.entrySet().forEach(e -> addWireLog(direction.prefix, " ", e.getKey(), ": ", e.getValue()));
        }
        if (payload != null) {
            addWireLog("");
            addWireLog(payload);
            addWireLog("");
        }
    }

    private void addWireLog(final String... lineParts) {
        final StringBuilder line = new StringBuilder();
        Arrays.stream(lineParts).forEach(line::append);
        wireLog.append(obfuscate(line.toString())).append("\n");
    }

    private final Map<String, String> getHeaders(final HttpMessage httpMessage) {
        final Map<String, String> result = new LinkedHashMap<>();
        if (httpMessage instanceof final HttpUriRequest requestWithUri) {
            final String resource = Stream.of(requestWithUri.getURI().getPath(), requestWithUri.getURI().getQuery())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("?"));
            result.put("Request", "%s %s %s".formatted(requestWithUri.getMethod(), resource, requestWithUri.getProtocolVersion()));
            result.put("Host", requestWithUri.getURI().getHost());
        } else if (httpMessage instanceof final HttpResponse httpResponse) {
            result.put("Response", "%s %s %s".formatted(httpResponse.getProtocolVersion(), httpResponse.getStatusLine().getStatusCode(),
                httpResponse.getStatusLine().getReasonPhrase()));
        }
        Arrays.stream(httpMessage.getAllHeaders())
            .forEach(h -> result.put(h.getName(), h.getValue()));
        return result;
    }

    private final Map<String, String> getHeaders(final org.apache.hc.core5.http.HttpMessage httpMessage) {
        final Map<String, String> result = new LinkedHashMap<>();
        try {
            if (httpMessage instanceof final org.apache.hc.core5.http.HttpRequest requestWithUri) {
                final String resource = Stream.of(requestWithUri.getUri().getPath(), requestWithUri.getUri().getQuery())
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.joining("?"));
                result.put("Request", "%s %s %s".formatted(requestWithUri.getMethod(), resource, requestWithUri.getVersion()));
                result.put("Host", requestWithUri.getUri().getHost());
            } else if (httpMessage instanceof final org.apache.hc.core5.http.HttpResponse httpResponse) {
                result.put("Response", "%s %d %s".formatted(httpResponse.getVersion(), httpResponse.getCode(), httpResponse.getReasonPhrase()));
            }
        } catch (final URISyntaxException ex) {
            // no-op
        }
        Arrays.stream(httpMessage.getHeaders())
            .forEach(h -> result.put(h.getName(), h.getValue()));
        return result;
    }

    /**
     * This method replaces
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
        for (final String headerName : obfuscateHeaders) {
            final int authHeaderIndex = StringUtils.indexOfIgnoreCase(s, headerName);
            if (authHeaderIndex >= 0) {
                return s.substring(0, authHeaderIndex) + headerName + ": xxxxxxxxxxx";
            }
        }
        final int secretIndex = s.indexOf("client_secret");
        if (secretIndex >= 0) {
            // potentially cutting of the rest of the OAuth request
            return s.substring(0, secretIndex) + "client_secret=xxxxxxxxxxx[...]";
        }
        final int accessTokenIndex = s.indexOf("access_token");
        if (accessTokenIndex >= 0) {
            // potentially removing some additional JSON nodes
            return s.substring(0, accessTokenIndex) + "access_token\": \"xxxxxxxxxxx\"[...]";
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
