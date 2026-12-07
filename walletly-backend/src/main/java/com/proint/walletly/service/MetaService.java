package com.proint.walletly.service;

import com.proint.walletly.dto.meta.MetaDTO;
import com.proint.walletly.mapper.MetaMapper;
import com.proint.walletly.model.Meta;
import com.proint.walletly.model.User;
import com.proint.walletly.repository.MetaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MetaService {

    private final MetaRepository metaRepository;
    private final MetaMapper metaMapper;
    private final com.proint.walletly.utils.SecurityUtils securityUtils;

    @Autowired
    public MetaService(MetaRepository metaRepository, MetaMapper metaMapper, com.proint.walletly.utils.SecurityUtils securityUtils) {
        this.metaRepository = metaRepository;
        this.metaMapper = metaMapper;
        this.securityUtils = securityUtils;
    }

    public MetaDTO save(MetaDTO dto) {
        System.out.println("=== NOVA META RECEBIDA ===");
        System.out.println("Dados recebidos: " + dto.toString());
        
        com.proint.walletly.model.User usuarioLogado = securityUtils.getAuthenticatedUser();
        Meta meta = metaMapper.toEntity(dto);
        meta.setUser(usuarioLogado); // Força o usuário logado
        Meta saved = metaRepository.save(meta);
        return metaMapper.toDTO(saved);
    }

    public Optional<MetaDTO> findById(Long id) {
        User usuarioLogado = securityUtils.getAuthenticatedUser();
        return metaRepository.findByIdAndUser(id, usuarioLogado)
                .map(metaMapper::toDTO);
    }

    public Page<MetaDTO> findAll(Pageable pageable) {
        com.proint.walletly.model.User usuarioLogado = securityUtils.getAuthenticatedUser();
        return metaRepository.findByUser(usuarioLogado, pageable)
                .map(metaMapper::toDTO);
    }

    public MetaDTO update(Long id, MetaDTO dto) {
        User usuarioLogado = securityUtils.getAuthenticatedUser();
        Meta meta = metaRepository.findByIdAndUser(id, usuarioLogado)
                .orElseThrow(() -> new EntityNotFoundException("Meta não encontrada"));
        metaMapper.updateEntityFromDTO(dto, meta);
        Meta updated = metaRepository.save(meta);
        return metaMapper.toDTO(updated);
    }

    public void deleteById(Long id) {
        User usuarioLogado = securityUtils.getAuthenticatedUser();
        Meta meta = metaRepository.findByIdAndUser(id, usuarioLogado)
                .orElseThrow(() -> new EntityNotFoundException("Meta não encontrada"));
        metaRepository.delete(meta);
    }
}
