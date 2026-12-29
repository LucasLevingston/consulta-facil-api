package com.saudefacil.adapter.out.persistence.whatsapp;

import com.saudefacil.domain.entity.WhatsAppConversation;
import com.saudefacil.domain.port.out.whatsapp.WhatsAppConversationRepositoryPort;
import com.saudefacil.domain.repository.whatsapp.WhatsAppConversationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class WhatsAppConversationRepositoryAdapter implements WhatsAppConversationRepositoryPort {

    private final WhatsAppConversationRepository whatsAppConversationRepository;

    @Override
    public WhatsAppConversation save(WhatsAppConversation conversation) {
        return whatsAppConversationRepository.save(conversation);
    }

    @Override
    public Optional<WhatsAppConversation> findByPhoneNumber(String phoneNumber) {
        return whatsAppConversationRepository.findByPhoneNumber(phoneNumber);
    }

    @Override
    public void deleteByPhoneNumber(String phoneNumber) {
        whatsAppConversationRepository.deleteByPhoneNumber(phoneNumber);
    }
}
