package com.gabea.mbaapi;

import com.amazonaws.serverless.proxy.internal.testutils.AwsProxyRequestBuilder;
import com.amazonaws.serverless.proxy.internal.testutils.MockLambdaContext;
import com.amazonaws.serverless.proxy.model.AwsProxyResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A Lambda Function URL event (HTTP API v2 payload) must reach the existing Spring controllers. */
class StreamLambdaHandlerTest {

    @Test
    void functionUrlGetRequest_isServedByRehearsalController() throws Exception {
        InputStream request = new AwsProxyRequestBuilder("/api/rehearsal", "GET")
                .header("Accept", "application/json")
                .toHttpApiV2RequestStream();
        ByteArrayOutputStream responseStream = new ByteArrayOutputStream();

        new StreamLambdaHandler().handleRequest(request, responseStream, new MockLambdaContext());

        AwsProxyResponse response = new ObjectMapper().readValue(responseStream.toByteArray(), AwsProxyResponse.class);
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().startsWith("["), response.getBody());
    }

    @Test
    void unhandledException_returns500LikeHeroku() throws Exception {
        InputStream request = new AwsProxyRequestBuilder("/api/rehearsal-info/presence-count", "GET")
                .queryString("initialDate", "not-a-date")
                .queryString("finalDate", "2025-01-01")
                .toHttpApiV2RequestStream();
        ByteArrayOutputStream responseStream = new ByteArrayOutputStream();

        new StreamLambdaHandler().handleRequest(request, responseStream, new MockLambdaContext());

        AwsProxyResponse response = new ObjectMapper().readValue(responseStream.toByteArray(), AwsProxyResponse.class);
        assertEquals(500, response.getStatusCode());
    }
}
