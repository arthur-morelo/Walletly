package com.proint.walletly.service;

import com.proint.walletly.model.ExtratoHistory;
import com.proint.walletly.repository.ExtratoHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExtratoHistoryPersistenceService {
    private final ExtratoHistoryRepository extratoHistoryRepository;

    public ExtratoHistoryPersistenceService(ExtratoHistoryRepository extratoHistoryRepository) {
        this.extratoHistoryRepository = extratoHistoryRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ExtratoHistory createAndCommit(ExtratoHistory history) {
        return extratoHistoryRepository.saveAndFlush(history);
    }
}
