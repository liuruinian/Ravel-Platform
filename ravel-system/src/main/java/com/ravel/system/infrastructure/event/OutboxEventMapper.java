package com.ravel.system.infrastructure.event;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEventPO> {
    @Insert("INSERT INTO ravel_outbox_event "
            + "(id, tenant_id, aggregate_type, aggregate_id, event_type, schema_version, payload, status, retry_count, occurred_at) "
            + "VALUES (#{id}, #{tenantId}, #{aggregateType}, #{aggregateId}, #{eventType}, #{schemaVersion}, "
            + "CAST(#{payload} AS jsonb), #{status}, #{retryCount}, #{occurredAt})")
    int insertEvent(@Param("id") String id, @Param("tenantId") String tenantId,
                    @Param("aggregateType") String aggregateType, @Param("aggregateId") String aggregateId,
                    @Param("eventType") String eventType, @Param("schemaVersion") Integer schemaVersion,
                    @Param("payload") String payload, @Param("status") String status,
                    @Param("retryCount") Integer retryCount, @Param("occurredAt") java.time.Instant occurredAt);

    @Select("""
            <script>
            SELECT * FROM ravel_outbox_event
             WHERE (status='NEW' OR (status='FAILED' AND (next_retry_at IS NULL OR next_retry_at &lt;= CURRENT_TIMESTAMP)))
             <if test='paused != null and !paused.isEmpty()'>
               AND aggregate_type NOT IN
               <foreach collection='paused' item='item' open='(' separator=',' close=')'>#{item}</foreach>
             </if>
             ORDER BY event_sequence LIMIT #{limit}
            </script>
            """)
    List<OutboxEventPO> selectPending(@Param("limit") int limit, @Param("paused") java.util.Set<String> paused);

    @Update("""
            UPDATE ravel_outbox_event SET status='FAILED', next_retry_at=CURRENT_TIMESTAMP,
                   last_error='DELIVERY_LEASE_EXPIRED', claim_token=NULL, claimed_at=NULL
             WHERE status='PUBLISHING' AND (claimed_at IS NULL OR claimed_at < CURRENT_TIMESTAMP - INTERVAL '5 minutes')
            """)
    int releaseExpiredClaims();

    @Update("""
            UPDATE ravel_outbox_event SET status='PUBLISHING', claim_token=#{token}, claimed_at=CURRENT_TIMESTAMP
             WHERE id=#{id} AND (status='NEW' OR (status='FAILED' AND (next_retry_at IS NULL OR next_retry_at<=CURRENT_TIMESTAMP)))
            """)
    int claim(String id, String token);

    @Update("""
            UPDATE ravel_outbox_event SET status='PUBLISHED', published_at=CURRENT_TIMESTAMP, last_error=NULL,
                   next_retry_at=NULL, claim_token=NULL, claimed_at=NULL
             WHERE id=#{id} AND status='PUBLISHING' AND claim_token=#{token}
            """)
    int markPublished(String id, String token);

    @Update("""
            UPDATE ravel_outbox_event SET retry_count=retry_count+1, last_error=#{error},
                   status=CASE WHEN retry_count+1>=#{maxAttempts} THEN 'DEAD' ELSE 'FAILED' END,
                   next_retry_at=CASE WHEN retry_count+1>=#{maxAttempts} THEN NULL
                     ELSE CURRENT_TIMESTAMP + (POWER(2, LEAST(retry_count, 8)) * INTERVAL '5 seconds') END,
                   claim_token=NULL, claimed_at=NULL
             WHERE id=#{id} AND status='PUBLISHING' AND claim_token=#{token}
            """)
    int markFailed(String id, String token, String error, int maxAttempts);

    @Select("SELECT COUNT(*) FROM ravel_outbox_event WHERE status = 'DEAD'")
    long countDeadLetters();
}
