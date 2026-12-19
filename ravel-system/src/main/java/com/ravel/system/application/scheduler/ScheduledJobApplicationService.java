package com.ravel.system.application.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.scheduler.*;
import com.ravel.system.infrastructure.scheduler.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service public class ScheduledJobApplicationService {
    private final ScheduledJobMapper jobs; public ScheduledJobApplicationService(ScheduledJobMapper jobs){this.jobs=jobs;}
    public List<ScheduledJobView> list(ListScheduledJobsQuery query){String tenant=TenantContext.requireTenantId();if(query.tenantId()!=null&&!tenant.equals(query.tenantId()))throw new SecurityException("Tenant mismatch");return jobs.findByTenant(tenant).stream().map(this::domain).map(ScheduledJobView::from).toList();}
    @Transactional public ScheduledJobView create(CreateScheduledJobCommand command){String tenant=TenantContext.requireTenantId();ScheduledJob job=ScheduledJob.create(UUID.randomUUID().toString(),tenant,command.name(),command.cronExpression(),command.handler());ScheduledJobPO po=toPO(job);po.setRetryPolicy(command.retryPolicy());jobs.insert(po);return ScheduledJobView.from(job);}
    @Transactional public ScheduledJobView changeStatus(ChangeScheduledJobStatusCommand command){ScheduledJobPO po=find(command.jobId());ScheduledJob job=domain(po);job.changeStatus(JobStatus.valueOf(command.status()));po.setStatus(job.status().name());jobs.updateById(po);return ScheduledJobView.from(job);}
    @Transactional public ScheduledJobView run(String id){ScheduledJobPO po=find(id);ScheduledJob job=domain(po);job.markManualRun(Instant.now());po.setLastRunAt(job.lastRunAt());po.setLastResult(job.lastResult());jobs.updateById(po);return ScheduledJobView.from(job);}
    private ScheduledJobPO find(String id){ScheduledJobPO po=jobs.selectOne(new LambdaQueryWrapper<ScheduledJobPO>().eq(ScheduledJobPO::getId,id).eq(ScheduledJobPO::getTenantId,TenantContext.requireTenantId()));if(po==null)throw new IllegalArgumentException("Scheduled job not found");return po;}
    private ScheduledJob domain(ScheduledJobPO po){return ScheduledJob.restore(po.getId(),po.getTenantId(),po.getName(),po.getCronExpression(),po.getHandler(),JobStatus.valueOf(po.getStatus()),po.getLastRunAt(),po.getLastResult());}
    private ScheduledJobPO toPO(ScheduledJob j){ScheduledJobPO po=new ScheduledJobPO();po.setId(j.id());po.setTenantId(j.tenantId());po.setName(j.name());po.setCronExpression(j.cronExpression());po.setHandler(j.handler());po.setStatus(j.status().name());po.setLastRunAt(j.lastRunAt());po.setLastResult(j.lastResult());return po;}
}
