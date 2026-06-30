package com.taivs.socialmedia.repositories;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.taivs.socialmedia.models.UserIdentity;
import com.taivs.socialmedia.enums.AuthProviderType;

@Repository
public interface UserIdentityRepository extends JpaRepository<UserIdentity, UUID> {

    Optional<UserIdentity> findByProviderAndProviderUserId(AuthProviderType provider, String providerUserId);


    Optional<UserIdentity> findByProviderAndProviderEmail(AuthProviderType provider, String providerEmail);


    boolean existsByUserIdAndProvider(UUID userId, AuthProviderType provider);
}

