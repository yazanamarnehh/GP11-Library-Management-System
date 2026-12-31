package edu.psut.se.gp11.library.member;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @EntityGraph(attributePaths = "userAccount")
    Optional<Member> findWithAccountById(Long id);

    Optional<Member> findByUserAccountId(Long accountId);

    /** The locked row cannot be changed or locked by anyone else until the transaction ends (NFR-03). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findWithLockByMemberNumber(String memberNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findWithLockByUserAccountId(Long accountId);

    /** FR-10: the term may be a part of the name, email or member number, in upper or lower case. */
    @Query("""
            SELECT m FROM Member m JOIN FETCH m.userAccount a
             WHERE locate(lower(:term), lower(m.fullName)) > 0
                OR locate(lower(:term), a.email) > 0
                OR locate(lower(:term), lower(m.memberNumber)) > 0
             ORDER BY m.fullName, m.id
            """)
    List<Member> search(@Param("term") String term);

    @Query(nativeQuery = true, value = "SELECT nextval('member_number_seq')")
    long nextMemberNumber();
}
