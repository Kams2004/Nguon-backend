package com.example.ngoun.repository;

import com.example.ngoun.model.Vote;
import com.example.ngoun.model.VoteCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    List<Vote> findAllByEmail(String email);
    Optional<Vote> findByEmailAndCategory(String email, VoteCategory category);
    List<Vote> findByVoteProfileIdAndVerifiedTrueOrderByVerifiedAtDesc(Long voteProfileId);
    long countByVoteProfileIdAndVerifiedTrue(Long voteProfileId);
    void deleteByVoteProfileId(Long voteProfileId);
    boolean existsByDeviceIdAndCategoryAndVerifiedTrue(String deviceId, VoteCategory category);
    List<Vote> findByDeviceIdAndVerifiedTrue(String deviceId);

    /**
     * A verified vote in this category from the same inbox as {@code canonical}
     * (see VoteEmailPolicy.canonical) — catches rows stored before addresses
     * were canonicalised, e.g. "j.ean+2@gmail.com".
     */
    @Query(value = """
            select exists (
              select 1 from votes
              where verified and category = :category
                and (case when split_part(lower(email), '@', 2) in ('gmail.com', 'googlemail.com')
                          then replace(split_part(split_part(lower(email), '@', 1), '+', 1), '.', '') || '@gmail.com'
                          else split_part(split_part(lower(email), '@', 1), '+', 1) || '@' || split_part(lower(email), '@', 2)
                     end) = :canonical)
            """, nativeQuery = true)
    boolean existsVerifiedSameInbox(@Param("canonical") String canonical, @Param("category") String category);
}
