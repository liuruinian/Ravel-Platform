package com.ravel.system.application.event.port;

import com.ravel.system.application.event.OutboxMessage;
import java.util.Set;

/** A synchronous acknowledgement boundary inside the asynchronous relay worker. */
public interface OutboxProjection {
    Set<String> aggregateTypes();
    boolean enabled();
    void reconcile(OutboxMessage event);
}
