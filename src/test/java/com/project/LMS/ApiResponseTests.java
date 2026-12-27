package com.project.LMS;

import com.project.LMS.config.ApiResponseAdvice;
import com.project.LMS.dto.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTests {

    private final ApiResponseAdvice advice = new ApiResponseAdvice();

    @SuppressWarnings("unused")
    private ResponseEntity<Resource> dummyResourceMethod() {
        return null;
    }

    @SuppressWarnings("unused")
    private ResponseEntity<Map<String, Object>> dummyJsonMethod() {
        return null;
    }

    @Test
    void wrapsSuccessAnd400ErrorResponsesWithCodeAndStatus() throws Exception {
        MethodParameter jsonParam = new MethodParameter(
                ApiResponseTests.class.getDeclaredMethod("dummyJsonMethod"), -1);

        MockHttpServletResponse okServletResponse = new MockHttpServletResponse();
        okServletResponse.setStatus(200);
        Object okBody = advice.beforeBodyWrite(
                Map.of("message", "Success"),
                jsonParam,
                MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                new ServletServerHttpRequest(new MockHttpServletRequest()),
                new ServletServerHttpResponse(okServletResponse)
        );
        assertInstanceOf(ApiResponse.class, okBody);
        ApiResponse<?> okApi = (ApiResponse<?>) okBody;
        assertEquals(200, okApi.getCode());
        assertEquals("OK", okApi.getStatus());
        assertEquals(Map.of("message", "Success"), okApi.getData());
        assertNull(okApi.getError());

        MockHttpServletResponse badServletResponse = new MockHttpServletResponse();
        badServletResponse.setStatus(400);
        Object badBody = advice.beforeBodyWrite(
                Map.of("error", "Invalid input"),
                jsonParam,
                MediaType.APPLICATION_JSON,
                MappingJackson2HttpMessageConverter.class,
                new ServletServerHttpRequest(new MockHttpServletRequest()),
                new ServletServerHttpResponse(badServletResponse)
        );
        assertInstanceOf(ApiResponse.class, badBody);
        ApiResponse<?> badApi = (ApiResponse<?>) badBody;
        assertEquals(400, badApi.getCode());
        assertEquals("Bad Request", badApi.getStatus());
        assertEquals("Invalid input", badApi.getError());
        assertNull(badApi.getData());
    }

    @Test
    void handles501NotImplementedAndSkipsResourceWrapping() throws Exception {
        ResponseEntity<ApiResponse<Void>> response = advice.handleNotImplemented(
                new UnsupportedOperationException("Feature not implemented yet"));
        assertEquals(HttpStatus.NOT_IMPLEMENTED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(501, response.getBody().getCode());
        assertEquals("Not Implemented", response.getBody().getStatus());
        assertEquals("Feature not implemented yet", response.getBody().getError());

        MethodParameter resourceParam = new MethodParameter(
                ApiResponseTests.class.getDeclaredMethod("dummyResourceMethod"), -1);
        assertTrue(advice.supports(resourceParam, MappingJackson2HttpMessageConverter.class));

        MockHttpServletResponse res = new MockHttpServletResponse();
        res.setStatus(200);
        byte[] raw = new byte[]{1, 2, 3};
        Object untouched = advice.beforeBodyWrite(
                raw,
                resourceParam,
                MediaType.APPLICATION_OCTET_STREAM,
                MappingJackson2HttpMessageConverter.class,
                new ServletServerHttpRequest(new MockHttpServletRequest()),
                new ServletServerHttpResponse(res)
        );
        assertSame(raw, untouched);
    }
}
