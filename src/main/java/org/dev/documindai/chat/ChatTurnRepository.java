package org.dev.documindai.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatTurnRepository extends JpaRepository<ChatTurn, UUID> {

    List<ChatTurn> findAllBySessionIdOrderByCreatedAtAsc(UUID sessionId);

    List<ChatTurn> findTop5BySessionIdOrderByCreatedAtDesc(UUID sessionId);
}

