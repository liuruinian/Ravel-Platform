package com.ravel.system.application.generator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.generator.GeneratorProject;
import com.ravel.system.domain.generator.GeneratorProjectStatus;
import com.ravel.system.infrastructure.generator.GeneratorProjectMapper;
import com.ravel.system.infrastructure.generator.GeneratorProjectPO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class GeneratorProjectApplicationService {
    private final GeneratorProjectMapper projects;
    public GeneratorProjectApplicationService(GeneratorProjectMapper projects){this.projects=projects;}
    public List<GeneratorProjectView> list(ListGeneratorProjectsQuery query){String tenant=TenantContext.requireTenantId(); if(query.tenantId()!=null&&!tenant.equals(query.tenantId()))throw new SecurityException("Tenant mismatch"); return projects.findByTenant(tenant).stream().map(this::domain).map(GeneratorProjectView::from).toList();}
    @Transactional public GeneratorProjectView create(CreateGeneratorProjectCommand command){String tenant=TenantContext.requireTenantId(); GeneratorProject project=GeneratorProject.create(UUID.randomUUID().toString(),tenant,command.name(),command.description(),command.databaseType(),command.tableName(),command.packageName()); projects.insert(toPO(project)); return GeneratorProjectView.from(project);}
    public List<GeneratorPreviewView> preview(PreviewGeneratorProjectQuery query){GeneratorProject project=find(query.projectId()); String base=project.packageName().replace('.','/'); return List.of(new GeneratorPreviewView(base+"/domain/"+project.tableName()+"Aggregate.java","充血聚合根模板预览"),new GeneratorPreviewView(base+"/application/"+project.tableName()+"CommandHandler.java","Command 处理器模板预览"),new GeneratorPreviewView(base+"/adapter/"+project.tableName()+"Controller.java","Adapter 接口模板预览"));}
    private GeneratorProject find(String id){GeneratorProjectPO po=projects.selectOne(new LambdaQueryWrapper<GeneratorProjectPO>().eq(GeneratorProjectPO::getId,id).eq(GeneratorProjectPO::getTenantId,TenantContext.requireTenantId())); if(po==null)throw new IllegalArgumentException("Generator project not found"); return domain(po);}
    private GeneratorProject domain(GeneratorProjectPO po){return GeneratorProject.restore(po.getId(),po.getTenantId(),po.getName(),po.getDescription(),po.getDatabaseType(),po.getTableName(),po.getPackageName(),po.getUpdatedAt(),GeneratorProjectStatus.valueOf(po.getStatus()));}
    private GeneratorProjectPO toPO(GeneratorProject p){GeneratorProjectPO po=new GeneratorProjectPO();po.setId(p.id());po.setTenantId(p.tenantId());po.setName(p.name());po.setDescription(p.description());po.setDatabaseType(p.databaseType());po.setTableName(p.tableName());po.setPackageName(p.packageName());po.setUpdatedAt(p.updatedAt());po.setStatus(p.status().name());return po;}
}
