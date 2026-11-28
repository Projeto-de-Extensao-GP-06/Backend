package br.com.sgpj.exception;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerAccessDeniedTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void retornaMensagemAmigavelParaAcessoNegado() throws Exception {
        String content = mvc.perform(get("/teste-acesso-negado"))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        JSONObject body = new JSONObject(content);
        assertEquals(403, body.getInt("status"));
        assertEquals("Acesso negado: você não possui permissão para executar esta operação.", body.getString("message"));
        assertNotNull(body.getString("timestamp"));
    }

    @RestController
    static class TestController {
        @GetMapping("/teste-acesso-negado")
        void acessoNegado() {
            throw new AccessDeniedException("Access Denied");
        }
    }
}
