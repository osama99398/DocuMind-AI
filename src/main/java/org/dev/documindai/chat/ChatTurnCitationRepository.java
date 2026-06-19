package org.dev.documindai.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatTurnCitationRepository extends JpaRepository<ChatTurnCitation, Long> {

    List<ChatTurnCitation> findAllByTurnIdInOrderByCitationRankAsc(List<UUID> turnIds);
}

