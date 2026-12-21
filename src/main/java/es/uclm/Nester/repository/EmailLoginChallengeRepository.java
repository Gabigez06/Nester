package es.uclm.Nester.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import es.uclm.Nester.domain.EmailLoginChallenge;

public interface EmailLoginChallengeRepository extends JpaRepository<EmailLoginChallenge, Long> {
}
