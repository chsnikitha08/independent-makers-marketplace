package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

    Optional<SellerProfile> findByEmailIgnoreCase(String email);

    @Query("select distinct s from SellerProfile s join s.categories c where lower(c) = lower(:tag)")
    List<SellerProfile> findDistinctByTag(@Param("tag") String tag);
}