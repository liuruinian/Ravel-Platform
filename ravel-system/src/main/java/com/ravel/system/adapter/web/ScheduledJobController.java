package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.scheduler.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/scheduler/jobs") @PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')") public class ScheduledJobController {
    private final ScheduledJobApplicationService jobs; public ScheduledJobController(ScheduledJobApplicationService jobs){this.jobs=jobs;}
    @GetMapping public ApiResponse<List<ScheduledJobView>> list(HttpServletRequest request){return ApiResponse.ok(jobs.list(new ListScheduledJobsQuery(null)),traceId(request));}
    @PostMapping public ApiResponse<ScheduledJobView> create(@Valid @RequestBody CreateRequest body,HttpServletRequest request){return ApiResponse.ok(jobs.create(new CreateScheduledJobCommand(body.name(),body.cronExpression(),body.handler(),body.retryPolicy())),traceId(request));}
    @PatchMapping("/{id}/status") public ApiResponse<ScheduledJobView> status(@PathVariable String id,@RequestBody StatusRequest body,HttpServletRequest request){return ApiResponse.ok(jobs.changeStatus(new ChangeScheduledJobStatusCommand(id,body.status())),traceId(request));}
    @PostMapping("/{id}/run") public ApiResponse<ScheduledJobView> run(@PathVariable String id,HttpServletRequest request){return ApiResponse.ok(jobs.run(id),traceId(request));}
    private String traceId(HttpServletRequest request){Object v=request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);return v==null?null:v.toString();}
    public record CreateRequest(@NotBlank String name,@NotBlank String cronExpression,@NotBlank String handler,String retryPolicy){} public record StatusRequest(@NotBlank String status){}
}
