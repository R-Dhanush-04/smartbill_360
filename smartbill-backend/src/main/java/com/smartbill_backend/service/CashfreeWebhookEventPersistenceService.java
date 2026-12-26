
package com.smartbill_backend.service;

import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CashfreeWebhookEventPersistenceService {

    private final CashfreeWebhookEventRepository eventRepository;

    public CashfreeWebhookEventPersistenceService(
            CashfreeWebhookEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CashfreeWebhookEvent saveNewEvent(
            CashfreeWebhookEvent event) {

        return eventRepository.saveAndFlush(event);
    }
}
