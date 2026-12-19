package com.ravel.system.application.apikey;

import com.ravel.system.application.apikey.command.*;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.application.apikey.query.ApiKeyQueryRepository;
import com.ravel.system.application.apikey.query.GetApiKeyDetailQuery;
import com.ravel.system.application.apikey.view.*;
import com.ravel.system.domain.apikey.model.*;
import com.ravel.system.domain.apikey.port.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Writes the aggregate, audit and outbox in one local transaction. */
@Service
@Transactional
public class ApiKeyApplicationService {
    private final ApiKeyRepository repository;
    private final ApiKeySecretProtector secrets;
    private final ApiKeyOwnershipPolicy ownership;
    private final ApiKeyEventPublisher events;
    private final ApiKeyQueryRepository queries;
    private final Clock clock;

    public ApiKeyApplicationService(ApiKeyRepository repository, ApiKeySecretProtector secrets,
                                    ApiKeyOwnershipPolicy ownership, ApiKeyEventPublisher events,
                                    ApiKeyQueryRepository queries, Clock clock) {
        this.repository = repository;
        this.secrets = secrets;
        this.ownership = ownership;
        this.events = events;
        this.queries = queries;
        this.clock = clock;
    }

    public ApiKeyCreatedView create(CreateApiKeyCommand command) {
        String tenant = ApiKeyScope.require(command.tenantId());
        var plain = secrets.generatePlainSecret();
        var binding = ApiKeyBinding.create(new ApiKeyId(repository.nextId()), ApiKeyCreationData.builder()
                .tenantId(tenant).customer(command.profile().toCustomer()).appKey(AppKey.of(command.appKey()))
                .encryptedSecret(secrets.encrypt(plain.value(), secrets.currentKeyVersion()))
                .operator(command.operator()).build(), clock.instant());
        repository.insert(binding, command.operator());
        events.append(binding.pullDomainEvents(), command.operator());
        return new ApiKeyCreatedView(view(binding), plain.value(), true);
    }

    public ApiKeyView update(UpdateApiKeyProfileCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.editProfile(command.profile().toCustomer(), clock.instant());
        return save(key, command.expectedVersion(), command.operator());
    }

    public ApiKeyView bind(BindApiKeyUserCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        var requested = UserBinding.of(command.userId(), command.tenantId());
        key.bindToUser(requested, ownership.evaluate(key.tenantId(), requested), clock.instant());
        return save(key, command.expectedVersion(), command.operator());
    }

    public ApiKeyView unbind(UnbindApiKeyUserCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.unbind(command.operator(), clock.instant());
        return save(key, command.expectedVersion(), command.operator());
    }

    public ApiKeyRotationView rotateSecret(RotateApiKeySecretCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.requireKeyVersion(secrets.currentKeyVersion());
        var plain = secrets.generatePlainSecret();
        key.rotateSecret(secrets.encrypt(plain.value(), secrets.currentKeyVersion()), clock.instant());
        return new ApiKeyRotationView(save(key, command.expectedVersion(), command.operator()), plain.value(), true);
    }

    public ApiKeyView disable(DisableApiKeyCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.disable("operator", clock.instant());
        return save(key, command.expectedVersion(), command.operator());
    }

    public ApiKeyView enable(EnableApiKeyCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.enable(clock.instant());
        return save(key, command.expectedVersion(), command.operator());
    }

    public void delete(DeleteApiKeyCommand command) {
        var key = load(command.tenantId(), command.apiKeyId(), command.expectedVersion());
        key.softDelete(clock.instant());
        repository.save(key, command.expectedVersion(), command.operator());
        events.append(key.pullDomainEvents(), command.operator());
    }

    private ApiKeyBinding load(String tenantId, long id, long expectedVersion) {
        return repository.find(ApiKeyScope.require(tenantId), id).requireVersion(tenantId, expectedVersion);
    }

    private ApiKeyView save(ApiKeyBinding binding, long previousVersion, String operator) {
        if (binding.version() != previousVersion) {
            repository.save(binding, previousVersion, operator);
            events.append(binding.pullDomainEvents(), operator);
        }
        return view(binding);
    }

    private ApiKeyView view(ApiKeyBinding key) {
        return queries.find(new GetApiKeyDetailQuery(key.tenantId(), key.id().value()));
    }
}
