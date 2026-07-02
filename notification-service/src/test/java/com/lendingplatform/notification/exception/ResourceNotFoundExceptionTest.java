package com.lendingplatform.notification.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ResourceNotFoundExceptionTest {

    @Test
    void carriesMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("not found");

        assertThat(ex.getMessage()).isEqualTo("not found");
    }
}
