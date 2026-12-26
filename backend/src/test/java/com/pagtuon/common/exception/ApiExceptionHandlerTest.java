package com.pagtuon.common.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void expectedFailuresKeepTheirCodeAndMessage() throws Exception {
        mvc.perform(get("/expected"))
                .andExpect(status().isConflict())
                .andExpect(content().json("{\"code\":\"TAKEN\",\"message\":\"Already taken.\"}"));
    }

    @Test
    void unexpectedFailuresHideTheirDetails() throws Exception {
        mvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("{\"code\":\"INTERNAL_ERROR\","
                        + "\"message\":\"Something went wrong on our side. Please try again.\"}"));
    }

    @Test
    void invalidFieldsAreNamed() throws Exception {
        mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"code\":\"INVALID_REQUEST\",\"message\":\"name must not be blank.\"}"));
    }

    @Test
    void malformedJsonIsABadRequest() throws Exception {
        mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"code\":\"INVALID_REQUEST\"}"));
    }

    @RestController
    static class FailingController {

        record Body(@NotBlank String name) {
        }

        @GetMapping("/expected")
        void expected() {
            throw ApiException.conflict("TAKEN", "Already taken.");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret detail");
        }

        @PostMapping("/body")
        void body(@Valid @RequestBody Body body) {
        }
    }
}
