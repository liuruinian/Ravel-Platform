package com.ravel.security.context;

import org.springframework.core.task.TaskDecorator;

public final class TenantTaskDecorator implements TaskDecorator {
    @Override
    public Runnable decorate(Runnable runnable) {
        TenantExecutionContext captured = TenantContext.getExecutionContext();
        return () -> {
            TenantExecutionContext previous = TenantContext.getExecutionContext();
            try {
                TenantContext.restore(captured);
                runnable.run();
            } finally {
                TenantContext.restore(previous);
            }
        };
    }
}
