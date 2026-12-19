package com.ravel.system.infrastructure.file;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface StorageDeletionTaskMapper extends BaseMapper<StorageDeletionTaskPO> {
    @Select("SELECT * FROM ravel_storage_deletion_task "
            + "WHERE status IN ('NEW','FAILED') "
            + "AND (next_attempt_at IS NULL OR next_attempt_at <= CURRENT_TIMESTAMP) "
            + "ORDER BY created_at, id LIMIT #{limit} FOR UPDATE SKIP LOCKED")
    List<StorageDeletionTaskPO> selectClaimable(@Param("limit") int limit);

    @Update("UPDATE ravel_storage_deletion_task SET status='PROCESSING' WHERE id=#{id} AND status IN ('NEW','FAILED')")
    int claim(@Param("id") String id);

    @Update("UPDATE ravel_storage_deletion_task SET status='DONE', processed_at=CURRENT_TIMESTAMP, "
            + "next_attempt_at=NULL, last_error=NULL WHERE id=#{id} AND status='PROCESSING'")
    int markCompleted(@Param("id") String id);

    @Update("UPDATE ravel_storage_deletion_task SET attempt_count=attempt_count+1, last_error=#{error}, "
            + "status=CASE WHEN attempt_count+1 >= #{maxAttempts} THEN 'DEAD' ELSE 'FAILED' END, "
            + "next_attempt_at=CASE WHEN attempt_count+1 >= #{maxAttempts} THEN NULL "
            + "ELSE CURRENT_TIMESTAMP + (POWER(2, LEAST(attempt_count, 8)) * INTERVAL '5 seconds') END "
            + "WHERE id=#{id} AND status='PROCESSING'")
    int markFailed(@Param("id") String id, @Param("error") String error, @Param("maxAttempts") int maxAttempts);

    @Insert("INSERT INTO ravel_storage_deletion_dead_letter "
            + "(task_id, tenant_id, file_id, object_key, attempt_count, last_error, dead_at) "
            + "SELECT id, tenant_id, file_id, object_key, attempt_count, last_error, CURRENT_TIMESTAMP "
            + "FROM ravel_storage_deletion_task WHERE id=#{id} AND status='DEAD' "
            + "ON CONFLICT (task_id) DO NOTHING")
    int copyToDeadLetter(@Param("id") String id);
}
