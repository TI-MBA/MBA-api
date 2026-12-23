package com.gabea.mbaapi;

import com.amazonaws.serverless.proxy.AwsProxyExceptionHandler;
import com.amazonaws.serverless.proxy.model.AwsProxyResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Exceptions that escape the Spring controllers reach this handler on Lambda, because Spring Boot's /error page
 * is not available inside the Lambda adapter. The adapter's default answers 502 "Gateway Timeout"; this answers
 * 500, like the API did on Heroku.
 */
@Slf4j
public class InternalServerErrorExceptionHandler extends AwsProxyExceptionHandler {

    @Override
    public AwsProxyResponse handle(Throwable ex) {
        log.error("Unhandled exception while processing request", ex);
        return new AwsProxyResponse(500, HEADERS, getErrorJson("Internal Server Error"));
    }
}
