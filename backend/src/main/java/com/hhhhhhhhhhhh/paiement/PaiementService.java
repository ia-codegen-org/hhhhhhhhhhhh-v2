package com.hhhhhhhhhhhh.paiement;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import com.hhhhhhhhhhhh.exception.ResourceNotFoundException;
import com.hhhhhhhhhhhh.security.SecurityUtils;
import com.hhhhhhhhhhhh.inscription.Inscription;
import com.hhhhhhhhhhhh.inscription.InscriptionRepository;
import com.hhhhhhhhhhhh.inscription.InscriptionResponseDTO;
import com.hhhhhhhhhhhh.inscription.InscriptionMapper;
import com.hhhhhhhhhhhh.facture.Facture;
import com.hhhhhhhhhhhh.facture.FactureRepository;
import com.hhhhhhhhhhhh.facture.FactureResponseDTO;
import com.hhhhhhhhhhhh.facture.FactureMapper;

@Service
@Transactional
@RequiredArgsConstructor
public class PaiementService {

    private static final String PAIEMENT_NOT_FOUND = "Paiement not found with id: ";

    private final PaiementRepository repository;
    private final PaiementMapper     mapper;
    private final SecurityUtils securityUtils;
    private final InscriptionRepository inscriptionRepository;
    private final InscriptionMapper inscriptionMapper;
    private final FactureRepository factureRepository;
    private final FactureMapper factureMapper;

    @Transactional(readOnly = true)
    public List<PaiementResponseDTO> findAll() {
        if (securityUtils.isAdmin()) {
            return repository.findAll().stream()
                    .map(mapper::toResponseDTO).toList();
        }
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return java.util.Collections.emptyList();
        return repository.findAll().stream()
                .filter(e ->
                    e.getCreatedBy() == null
                    || currentUser.equals(e.getCreatedBy())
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
                    e.getCreatedBy() == null
                    || currentUser.equals(e.getCreatedBy())
                ).count();
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Long> countByModePaiement() {
        if (securityUtils.isAdmin()) {
            return repository.findAll().stream()
                    .filter(e -> e.getModePaiement() != null)
                    .collect(java.util.stream.Collectors.groupingBy(
                            e -> e.getModePaiement().toString(),
                            java.util.stream.Collectors.counting()));
        }
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return new java.util.HashMap<>();
        return repository.findAll().stream()
                .filter(e ->
                    e.getCreatedBy() == null
                    || currentUser.equals(e.getCreatedBy())
                )
                .filter(e -> e.getModePaiement() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        e -> e.getModePaiement().toString(),
                        java.util.stream.Collectors.counting()));
    }

    @Transactional(readOnly = true)
    public PaiementResponseDTO findById(Long id) {
        Paiement entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PAIEMENT_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() == null
                    || currentUser.equals(entity.getCreatedBy());
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException(
                            "Accès refusé");
                }
            }
        }
        PaiementResponseDTO dto = mapper.toResponseDTO(entity);
        return dto;
    }

    public PaiementResponseDTO create(PaiementCreateDTO dto) {
        Paiement entity = mapper.toEntity(dto);
        if (!securityUtils.isAdmin()) {
            entity.setCreatedBy(securityUtils.getConnectedUsername());
        }
        return mapper.toResponseDTO(repository.save(entity));
    }

    public PaiementResponseDTO update(Long id, PaiementUpdateDTO dto) {
        Paiement entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PAIEMENT_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() == null
                    || currentUser.equals(entity.getCreatedBy());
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
        Paiement entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PAIEMENT_NOT_FOUND + id));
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
    public InscriptionResponseDTO findInscriptionByPaiementId(Long id) {
        Paiement entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PAIEMENT_NOT_FOUND + id));
        if (entity.getInscription() == null) {
            throw new ResourceNotFoundException(
                    "Inscription not found for paiement: " + id);
        }
        return inscriptionMapper.toResponseDTO(entity.getInscription());
    }

    @Transactional(readOnly = true)
    public FactureResponseDTO findFactureByPaiementId(Long id) {
        Paiement entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        PAIEMENT_NOT_FOUND + id));
        if (entity.getFacture() == null) {
            throw new ResourceNotFoundException(
                    "Facture not found for paiement: " + id);
        }
        return factureMapper.toResponseDTO(entity.getFacture());
    }
}
