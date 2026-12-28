package ch.want.funnel.extension.util.wirelog;

import java.net.URI;
import java.util.Optional;

import javax.xml.namespace.QName;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.MimeHeaders;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;

import org.hamcrest.CoreMatchers;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class WireLogImplTest {

    @Test
    void wireTapSoap() throws SOAPException {
        final SOAPMessage soapMessage = MessageFactory.newInstance(SOAPConstants.SOAP_1_1_PROTOCOL).createMessage();
        final MimeHeaders mimeHeaders = soapMessage.getMimeHeaders();
        mimeHeaders.addHeader("SOAPAction", "JUnit");
        mimeHeaders.addHeader(org.apache.http.HttpHeaders.AUTHORIZATION, "Bearer 1234567890");
        final SOAPBody soapBody = soapMessage.getSOAPBody();
        soapBody.addBodyElement(new QName("http://test.funnel.travel", "WireBody"));
        soapMessage.saveChanges();
        final WireLog testee = new WireLogImpl();
        // act
        testee.addWire(URI.create("https://junit.funnel.travel/soap"), soapMessage, soapMessage);
        // assert
        final Optional<String> result = testee.getWireLog();
        Assertions.assertTrue(result.isPresent());
        MatcherAssert.assertThat(result.get(), CoreMatchers.containsString("JUnit"));
        MatcherAssert.assertThat(result.get(), Matchers.not(CoreMatchers.containsString("1234567890")));
    }
}
