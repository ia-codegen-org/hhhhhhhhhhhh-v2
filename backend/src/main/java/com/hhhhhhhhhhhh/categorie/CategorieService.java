package com.hhhhhhhhhhhh.categorie;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import com.hhhhhhhhhhhh.exception.ResourceNotFoundException;
import com.hhhhhhhhhhhh.security.SecurityUtils;
import com.hhhhhhhhhhhh.formation.Formation;
import com.hhhhhhhhhhhh.formation.FormationRepository;
import com.hhhhhhhhhhhh.formation.FormationResponseDTO;
import com.hhhhhhhhhhhh.formation.FormationMapper;

@Service
@Transactional
@RequiredArgsConstructor
public class CategorieService {

    private static final String CATEGORIE_NOT_FOUND = "Categorie not found with id: ";

    private final CategorieRepository repository;
    private final CategorieMapper     mapper;
    private final SecurityUtils securityUtils;
    private final FormationRepository formationRepository;
    private final FormationMapper formationMapper;

    @Transactional(readOnly = true)
    public List<CategorieResponseDTO> findAll() {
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
    public CategorieResponseDTO findById(Long id) {
        Categorie entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        CATEGORIE_NOT_FOUND + id));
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
        CategorieResponseDTO dto = mapper.toResponseDTO(entity);
        return dto;
    }

    public CategorieResponseDTO create(CategorieCreateDTO dto) {
        Categorie entity = mapper.toEntity(dto);
        if (!securityUtils.isAdmin()) {
            entity.setCreatedBy(securityUtils.getConnectedUsername());
        }
        return mapper.toResponseDTO(repository.save(entity));
    }

    public CategorieResponseDTO update(Long id, CategorieUpdateDTO dto) {
        Categorie entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        CATEGORIE_NOT_FOUND + id));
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
        Categorie entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        CATEGORIE_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null && !currentUser.equals(entity.getCreatedBy())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Vous ne pouvez supprimer que vos propres données");
            }
        }
        if (entity.getFormations() != null && !entity.getFormations().isEmpty()) {
            formationRepository
                    .deleteAll(entity.getFormations());
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<FormationResponseDTO> findFormationsByCategorieId(Long id) {
        Categorie entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        CATEGORIE_NOT_FOUND + id));
        return entity.getFormations()
                .stream()
                .map(formationMapper::toResponseDTO)
                .toList();
    }
}
