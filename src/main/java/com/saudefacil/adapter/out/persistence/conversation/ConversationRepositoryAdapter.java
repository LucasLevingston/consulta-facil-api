package com.saudefacil.adapter.out.persistence.conversation;

import com.saudefacil.domain.entity.Conversation;
import com.saudefacil.domain.port.out.conversation.ConversationRepositoryPort;
import com.saudefacil.domain.repository.conversation.ConversationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ConversationRepositoryAdapter implements ConversationRepositoryPort {

    private final ConversationRepository repository;

    @Override
    public Conversation save(Conversation conversation) {
        return repository.save(conversation);
    }

    @Override
    public Optional<Conversation> findByPatientIdAndProfessionalId(String patientId, String professionalId) {
        return repository.findByPatientIdAndProfessionalId(patientId, professionalId);
    }

    @Override
    public List<Conversation> findByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    @Override
    public Optional<Conversation> findById(String id) {
        return repository.findById(id);
    }
}
