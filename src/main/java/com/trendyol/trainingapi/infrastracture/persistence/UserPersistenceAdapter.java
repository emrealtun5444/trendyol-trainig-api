package com.trendyol.trainingapi.infrastracture.persistence;

import com.trendyol.trainingapi.application.annotation.Adapter;
import com.trendyol.trainingapi.application.port.out.UserPersistencePort;
import com.trendyol.trainingapi.application.searchcriteria.SearchCriteria;
import com.trendyol.trainingapi.domain.aggregate.User;
import com.trendyol.trainingapi.infrastracture.persistence.entity.UserEntity;
import com.trendyol.trainingapi.infrastracture.persistence.repository.UserRepository;
import com.trendyol.trainingapi.infrastracture.persistence.repository.UserSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Adapter
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserPersistencePort {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll(List<SearchCriteria> criteriaList) {
        Specification<UserEntity> spec = Specification.unrestricted();
        for (SearchCriteria criteria : criteriaList) {
            spec = spec.and(UserSpecification.withCriteria(criteria));
        }

        // we can add pageable query
        final var pageable = PageRequest.of(0, 10);

        return userRepository.findAll(spec, pageable).stream().map(UserEntity::toUser).collect(Collectors.toList());
    }
}
