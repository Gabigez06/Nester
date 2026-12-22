package es.uclm.nester.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.nester.domain.EmailLoginChallenge;

public interface EmailLoginChallengeRepository extends JpaRepository<EmailLoginChallenge, Long> {
}
