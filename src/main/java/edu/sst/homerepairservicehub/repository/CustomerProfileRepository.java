package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    /** Contact-email check (derived query, case-insensitive). */
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    /** Profiles carrying the complete tag, ignoring case, each returned once. */
    @Query("""
            SELECT DISTINCT c FROM CustomerProfile c JOIN c.tags t
            WHERE LOWER(t) = LOWER(:tag)
            ORDER BY c.id""")
    List<CustomerProfile> findDistinctByTag(@Param("tag") String tag);
}
