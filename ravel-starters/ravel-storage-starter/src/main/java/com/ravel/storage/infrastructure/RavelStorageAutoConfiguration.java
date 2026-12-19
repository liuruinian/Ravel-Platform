package com.ravel.storage.infrastructure;

import com.ravel.storage.application.StorageFileService;
import com.ravel.storage.config.StorageProperties;
import com.ravel.storage.port.*;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@AutoConfiguration
@EnableScheduling
@EnableConfigurationProperties(StorageProperties.class)
@ConditionalOnClass(io.minio.MinioClient.class)
public class RavelStorageAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    ObjectStorageClient minioObjectStorageClient(StorageProperties properties) {
        return new MinioObjectStorageClient(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    VirusScanner clamAvVirusScanner(StorageProperties properties) {
        return new ClamAvVirusScanner(properties);
    }

    @Bean
    @ConditionalOnBean({StorageFileRepository.class, StorageDeletionTaskRepository.class, StorageOutboxEventPublisher.class, ObjectStorageClient.class, VirusScanner.class})
    StorageFileService storageFileService(StorageFileRepository files, StorageDeletionTaskRepository tasks,
                                          StorageOutboxEventPublisher events, ObjectStorageClient storage,
                                          VirusScanner scanner, StorageProperties properties) {
        return new StorageFileService(files, tasks, events, storage, scanner, properties);
    }

    @Bean
    @ConditionalOnBean({StorageDeletionTaskRepository.class, ObjectStorageClient.class})
    StorageDeletionWorker storageDeletionWorker(StorageDeletionTaskRepository tasks, ObjectStorageClient storage,
                                                StorageProperties properties) {
        return new StorageDeletionWorker(tasks, storage, properties);
    }
}
