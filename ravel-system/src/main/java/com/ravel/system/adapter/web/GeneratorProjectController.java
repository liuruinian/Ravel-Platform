package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.generator.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/generator/projects")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')")
public class GeneratorProjectController {
    private final GeneratorProjectApplicationService projects;
    public GeneratorProjectController(GeneratorProjectApplicationService projects){this.projects=projects;}
    @GetMapping public ApiResponse<List<GeneratorProjectView>> list(HttpServletRequest request){return ApiResponse.ok(projects.list(new ListGeneratorProjectsQuery(null)),traceId(request));}
    @PostMapping public ApiResponse<GeneratorProjectView> create(@Valid @RequestBody CreateRequest body,HttpServletRequest request){return ApiResponse.ok(projects.create(new CreateGeneratorProjectCommand(body.name(),body.description(),body.databaseType(),body.tableName(),body.packageName())),traceId(request));}
    @PostMapping("/{id}/preview") public ApiResponse<List<GeneratorPreviewView>> preview(@PathVariable String id,HttpServletRequest request){return ApiResponse.ok(projects.preview(new PreviewGeneratorProjectQuery(id)),traceId(request));}
    private String traceId(HttpServletRequest request){Object v=request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);return v==null?null:v.toString();}
    public record CreateRequest(@NotBlank String name,String description,String databaseType,@NotBlank String tableName,@NotBlank String packageName){ }
}
