package com.hhhhhhhhhhhh.inscription;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import com.hhhhhhhhhhhh.exception.ResourceNotFoundException;
import com.hhhhhhhhhhhh.security.SecurityUtils;
import com.hhhhhhhhhhhh.etudiant.Etudiant;
import com.hhhhhhhhhhhh.etudiant.EtudiantRepository;
import com.hhhhhhhhhhhh.session.Session;
import com.hhhhhhhhhhhh.session.SessionRepository;
import com.hhhhhhhhhhhh.paiement.Paiement;
import com.hhhhhhhhhhhh.paiement.PaiementRepository;
import com.hhhhhhhhhhhh.paiement.PaiementResponseDTO;
import com.hhhhhhhhhhhh.paiement.PaiementMapper;

@Service
@Transactional
@RequiredArgsConstructor
public class InscriptionService {

    private static final String INSCRIPTION_NOT_FOUND = "Inscription not found with id: ";

    private final InscriptionRepository repository;
    private final InscriptionMapper     mapper;
    private final SecurityUtils securityUtils;
    private final EtudiantRepository etudiantRepository;
    private final SessionRepository sessionRepository;
    private final PaiementRepository paiementRepository;
    private final PaiementMapper paiementMapper;

    @Transactional(readOnly = true)
    public List<InscriptionResponseDTO> findAll() {
        if (securityUtils.isAdmin()) {
            return repository.findAll().stream()
                    .map(mapper::toResponseDTO).toList();
        }
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return java.util.Collections.emptyList();
        return repository.findAll().stream()
                .filter(e ->
                    currentUser.equals(e.getCreatedBy())
                    || (e.getEtudiant() != null && currentUser.equals(e.getEtudiant().getUsername()))
                )
                .map(mapper::toResponseDTO).toList();
    }

    @Transactional(readOnly = true)
    public long count() {
        if (securityUtils.isAdmin()) return repository.count();
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return 0L;
        return repository.findAll().stream()
                .filter(e ->
                    currentUser.equals(e.getCreatedBy())
                    || (e.getEtudiant() != null && currentUser.equals(e.getEtudiant().getUsername()))
                ).count();
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Long> countByStatut() {
        if (securityUtils.isAdmin()) {
            return repository.findAll().stream()
                    .filter(e -> e.getStatut() != null)
                    .collect(java.util.stream.Collectors.groupingBy(
                            e -> e.getStatut().toString(),
                            java.util.stream.Collectors.counting()));
        }
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return new java.util.HashMap<>();
        return repository.findAll().stream()
                .filter(e ->
                    currentUser.equals(e.getCreatedBy())
                    || (e.getEtudiant() != null && currentUser.equals(e.getEtudiant().getUsername()))
                )
                .filter(e -> e.getStatut() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        e -> e.getStatut().toString(),
                        java.util.stream.Collectors.counting()));
    }

    @Transactional(readOnly = true)
    public InscriptionResponseDTO findById(Long id) {
        Inscription entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        INSCRIPTION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() != null
                    && currentUser.equals(entity.getCreatedBy())
                    || (entity.getEtudiant() != null && currentUser.equals(entity.getEtudiant().getUsername()));
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException(
                            "Accès refusé");
                }
            }
        }
        InscriptionResponseDTO dto = mapper.toResponseDTO(entity);
        return dto;
    }

    public InscriptionResponseDTO create(InscriptionCreateDTO dto) {
        Inscription entity = mapper.toEntity(dto);
        if (!securityUtils.isAdmin()) {
            entity.setCreatedBy(securityUtils.getConnectedUsername());
        }
        return mapper.toResponseDTO(repository.save(entity));
    }

    public InscriptionResponseDTO update(Long id, InscriptionUpdateDTO dto) {
        Inscription entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        INSCRIPTION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() != null
                    && currentUser.equals(entity.getCreatedBy())
                    || (entity.getEtudiant() != null && currentUser.equals(entity.getEtudiant().getUsername()));
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException(
                            "Vous ne pouvez modifier que vos propres données");
                }
            }
        }
        mapper.updateEntity(entity, dto);
        return mapper.toResponseDTO(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        Inscription entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        INSCRIPTION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null && !currentUser.equals(entity.getCreatedBy())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Vous ne pouvez supprimer que vos propres données");
            }
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<InscriptionResponseDTO> findByEtudiantId(Long etudiantId) {
        return repository.findByEtudiantId(etudiantId)
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InscriptionResponseDTO> findBySessionId(Long sessionId) {
        return repository.findBySessionId(sessionId)
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaiementResponseDTO findPaiementByInscriptionId(Long id) {
        Inscription entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        INSCRIPTION_NOT_FOUND + id));
        if (entity.getPaiement() == null) {
            throw new ResourceNotFoundException(
                    "Paiement not found for inscription: " + id);
        }
        return paiementMapper.toResponseDTO(entity.getPaiement());
    }
}
