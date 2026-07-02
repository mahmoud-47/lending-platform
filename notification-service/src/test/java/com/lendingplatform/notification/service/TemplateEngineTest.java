package com.lendingplatform.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class TemplateEngineTest {

    private final TemplateEngine engine = new TemplateEngine();

    @Test
    void substitutesKnownVariables() {
        String result = engine.render(
                "Dear {{customerName}}, your loan {{loanRef}} is due on {{dueDate}}.",
                Map.of("customerName", "Amara", "loanRef", "LN-1", "dueDate", "2026-08-01"));

        assertThat(result).isEqualTo("Dear Amara, your loan LN-1 is due on 2026-08-01.");
    }

    @Test
    void leavesUnknownPlaceholdersUnresolved() {
        String result = engine.render("Hello {{unknownVar}}", Map.of("customerName", "Amara"));

        assertThat(result).isEqualTo("Hello {{unknownVar}}");
    }

    @Test
    void returnsNullForNullTemplate() {
        assertThat(engine.render(null, Map.of())).isNull();
    }
}
