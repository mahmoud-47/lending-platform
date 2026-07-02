package com.lendingplatform.notification.service;

import java.util.Map;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.stereotype.Component;

/**
 * Renders {{variable}} placeholders - see ARCHITECTURE.md "Notification System".
 */
@Component
public class TemplateEngine {

    private static final String PREFIX = "{{";
    private static final String SUFFIX = "}}";

    public String render(String template, Map<String, String> variables) {
        if (template == null) {
            return null;
        }
        return new StringSubstitutor(variables, PREFIX, SUFFIX).replace(template);
    }
}
