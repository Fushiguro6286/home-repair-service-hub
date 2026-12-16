package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    /** Requests carrying the complete tag, ignoring case, each returned once. */
    @Query("""
            SELECT DISTINCT r FROM RepairRequest r JOIN r.tags t
            WHERE LOWER(t) = LOWER(:tag)
            ORDER BY r.id""")
    List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

    /** Requests owned by one customer (derived from the "owner" relationship field). */
    List<RepairRequest> findByOwner_Id(Long ownerId);
}
