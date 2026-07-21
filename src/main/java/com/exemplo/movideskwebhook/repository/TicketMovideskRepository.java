package com.exemplo.movideskwebhook.repository;

import com.exemplo.movideskwebhook.model.TicketMovidesk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketMovideskRepository extends JpaRepository<TicketMovidesk, Long> {

    Optional<TicketMovidesk> findByTicketId(String ticketId);

    List<TicketMovidesk> findByEquipeResponsavel(String equipeResponsavel);

    List<TicketMovidesk> findByStatus(String status);

    List<TicketMovidesk> findByEquipeResponsavelAndStatus(String equipeResponsavel, String status);
}
