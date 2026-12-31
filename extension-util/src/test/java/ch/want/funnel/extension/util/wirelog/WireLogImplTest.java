package ch.want.funnel.extension.util.wirelog;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import javax.xml.namespace.QName;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.MimeHeaders;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;

import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHeaders;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.HttpVersion;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.message.BasicHeader;
import org.apache.http.message.BasicStatusLine;
import org.hamcrest.CoreMatchers;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class WireLogImplTest {

    @Test
    void wireTapHttp() {
        final HttpEntity entity = new StringEntity("<data>Some request data</data>", StandardCharsets.UTF_8);
        final HttpPost httpPost = new HttpPost("http://test.funnel.travel");
        httpPost.setEntity(entity);
        httpPost.setHeader(HttpHeaders.CONTENT_TYPE, ContentType.APPLICATION_XML.getMimeType());
        httpPost.setHeader(HttpHeaders.AUTHORIZATION, "Something secret");
        final HttpResponse response = Mockito.mock(HttpResponse.class);
        Mockito.when(response.getAllHeaders()).thenReturn(new Header[] { new BasicHeader("Signature", "foobar") });
        final StatusLine statusLine = new BasicStatusLine(HttpVersion.HTTP_1_1, HttpStatus.SC_OK, "");
        Mockito.when(response.getStatusLine()).thenReturn(statusLine);
        final WireLog testee = new WireLogImpl(HttpHeaders.AUTHORIZATION);
        // act
        testee.addWire(httpPost, response, "<response>Great!</response>");
        // assert
        final Optional<String> result = testee.getWireLog();
        Assertions.assertTrue(result.isPresent());
        MatcherAssert.assertThat(result.get(), CoreMatchers.containsString("Some request data"));
        MatcherAssert.assertThat(result.get(), Matchers.not(CoreMatchers.containsString("secret")));
    }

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
