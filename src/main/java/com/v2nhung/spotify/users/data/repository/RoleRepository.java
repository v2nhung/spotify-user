package com.v2nhung.spotify.users.data.repository;

import com.v2nhung.spotify.users.data.entity.RoleEntity;
import com.v2nhung.spotify.users.data.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByName(String roleUser);

    Set<RoleEntity> findAllByNameIn(Collection<String> roleNames);
}
