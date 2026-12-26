package ch.want.funnel.extension.util.wirelog;

import java.util.Optional;

import jakarta.xml.soap.SOAPMessage;

import org.apache.http.HttpRequest;
import org.apache.http.HttpResponse;

public interface WireLog {

    void addWire(final HttpRequest request, final HttpResponse response);

    void addWire(final SOAPMessage request, final SOAPMessage response);

    Optional<String> getWireLog();
}
