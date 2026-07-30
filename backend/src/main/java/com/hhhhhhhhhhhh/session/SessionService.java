package com.hhhhhhhhhhhh.session;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import com.hhhhhhhhhhhh.exception.ResourceNotFoundException;
import com.hhhhhhhhhhhh.security.SecurityUtils;
import com.hhhhhhhhhhhh.formation.Formation;
import com.hhhhhhhhhhhh.formation.FormationRepository;
import com.hhhhhhhhhhhh.formateur.Formateur;
import com.hhhhhhhhhhhh.formateur.FormateurRepository;
import com.hhhhhhhhhhhh.salle.Salle;
import com.hhhhhhhhhhhh.salle.SalleRepository;
import com.hhhhhhhhhhhh.etudiant.Etudiant;
import com.hhhhhhhhhhhh.etudiant.EtudiantRepository;
import com.hhhhhhhhhhhh.etudiant.EtudiantResponseDTO;
import com.hhhhhhhhhhhh.etudiant.EtudiantMapper;
import com.hhhhhhhhhhhh.inscription.Inscription;
import com.hhhhhhhhhhhh.inscription.InscriptionRepository;
import com.hhhhhhhhhhhh.inscription.InscriptionResponseDTO;
import com.hhhhhhhhhhhh.inscription.InscriptionMapper;
import com.hhhhhhhhhhhh.evaluation.Evaluation;
import com.hhhhhhhhhhhh.evaluation.EvaluationRepository;
import com.hhhhhhhhhhhh.evaluation.EvaluationResponseDTO;
import com.hhhhhhhhhhhh.evaluation.EvaluationMapper;
import com.hhhhhhhhhhhh.paiement.Paiement;
import com.hhhhhhhhhhhh.paiement.PaiementRepository;

@Service
@Transactional
@RequiredArgsConstructor
public class SessionService {

    private static final String SESSION_NOT_FOUND = "Session not found with id: ";

    private final SessionRepository repository;
    private final SessionMapper     mapper;
    private final SecurityUtils securityUtils;
    private final FormationRepository formationRepository;
    private final FormateurRepository formateurRepository;
    private final SalleRepository salleRepository;
    private final EtudiantRepository etudiantRepository;
    private final EtudiantMapper etudiantMapper;
    private final InscriptionRepository inscriptionRepository;
    private final InscriptionMapper inscriptionMapper;
    private final EvaluationRepository evaluationRepository;
    private final EvaluationMapper evaluationMapper;
    private final PaiementRepository paiementRepository;

    @Transactional(readOnly = true)
    public List<SessionResponseDTO> findAll() {
        if (securityUtils.isAdmin()) {
            return repository.findAll().stream()
                    .map(entity -> {
                        SessionResponseDTO dto = mapper.toResponseDTO(entity);
                        dto.setCoutTotal(calculateCoutTotal(entity.getId()));
                        return dto;
                    }).toList();
        }
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return java.util.Collections.emptyList();
        return repository.findAll().stream()
                .filter(e ->
                    currentUser.equals(e.getCreatedBy())
                    || (e.getFormateur() != null && currentUser.equals(e.getFormateur().getUsername()))
                    || (e.getEtudiants() != null && e.getEtudiants().stream().anyMatch(a -> currentUser.equals(a.getUsername())))
                )
                .map(entity -> {
                    SessionResponseDTO dto = mapper.toResponseDTO(entity);
                    dto.setCoutTotal(calculateCoutTotal(entity.getId()));
                    return dto;
                }).toList();
    }

    @Transactional(readOnly = true)
    public long count() {
        if (securityUtils.isAdmin()) return repository.count();
        final String currentUser = securityUtils.getConnectedUsername();
        if (currentUser == null) return 0L;
        return repository.findAll().stream()
                .filter(e ->
                    currentUser.equals(e.getCreatedBy())
                    || (e.getFormateur() != null && currentUser.equals(e.getFormateur().getUsername()))
                    || (e.getEtudiants() != null && e.getEtudiants().stream().anyMatch(a -> currentUser.equals(a.getUsername())))
                ).count();
    }

    @Transactional(readOnly = true)
    public SessionResponseDTO findById(Long id) {
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() != null
                    && currentUser.equals(entity.getCreatedBy())
                    || (entity.getFormateur() != null && currentUser.equals(entity.getFormateur().getUsername()))
                    || (entity.getEtudiants() != null && entity.getEtudiants().stream().anyMatch(a -> currentUser.equals(a.getUsername())));
                if (!hasAccess) {
                    throw new org.springframework.security.access.AccessDeniedException(
                            "Accès refusé");
                }
            }
        }
        SessionResponseDTO dto = mapper.toResponseDTO(entity);
        dto.setCoutTotal(calculateCoutTotal(id));
        return dto;
    }

    public SessionResponseDTO create(SessionCreateDTO dto) {
        Session entity = mapper.toEntity(dto);
        if (!securityUtils.isAdmin()) {
            entity.setCreatedBy(securityUtils.getConnectedUsername());
        }
        return mapper.toResponseDTO(repository.save(entity));
    }

    public SessionResponseDTO update(Long id, SessionUpdateDTO dto) {
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null) {
                boolean hasAccess =
                    entity.getCreatedBy() != null
                    && currentUser.equals(entity.getCreatedBy())
                    || (entity.getFormateur() != null && currentUser.equals(entity.getFormateur().getUsername()))
                    || (entity.getEtudiants() != null && entity.getEtudiants().stream().anyMatch(a -> currentUser.equals(a.getUsername())));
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
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        if (!securityUtils.isAdmin()) {
            final String currentUser = securityUtils.getConnectedUsername();
            if (currentUser != null && !currentUser.equals(entity.getCreatedBy())) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "Vous ne pouvez supprimer que vos propres données");
            }
        }
        etudiantRepository.findAll().forEach(owner -> {
            if (owner.getSessions() != null) {
                owner.getSessions().removeIf(e -> e.getId().equals(id));
                etudiantRepository.save(owner);
            }
        });
        if (entity.getInscriptions() != null && !entity.getInscriptions().isEmpty()) {
            inscriptionRepository
                    .deleteAll(entity.getInscriptions());
        }
        if (entity.getEvaluations() != null && !entity.getEvaluations().isEmpty()) {
            evaluationRepository
                    .deleteAll(entity.getEvaluations());
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<SessionResponseDTO> findByFormationId(Long formationId) {
        return repository.findByFormationId(formationId)
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SessionResponseDTO> findByFormateurId(Long formateurId) {
        return repository.findByFormateurId(formateurId)
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SessionResponseDTO> findBySalleId(Long salleId) {
        return repository.findBySalleId(salleId)
                .stream()
                .map(mapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EtudiantResponseDTO> findEtudiantsBySessionId(Long id) {
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        return entity.getEtudiants()
                .stream()
                .map(etudiantMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InscriptionResponseDTO> findInscriptionsBySessionId(Long id) {
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        return entity.getInscriptions()
                .stream()
                .map(inscriptionMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EvaluationResponseDTO> findEvaluationsBySessionId(Long id) {
        Session entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        SESSION_NOT_FOUND + id));
        return entity.getEvaluations()
                .stream()
                .map(evaluationMapper::toResponseDTO)
                .toList();
    }

    public Double calculateCoutTotal(Long id) {
        if (!repository.existsById(id))
            throw new ResourceNotFoundException(
                    SESSION_NOT_FOUND + id);

        List<Inscription> step0 = inscriptionRepository.findBySessionId(id);
        if (step0 == null || step0.isEmpty()) return 0.0;

        return step0.stream()
                .flatMap(e -> {
                    List<Paiement> sub = paiementRepository.findByInscriptionId(e.getId());
                    return sub != null ? sub.stream() : java.util.stream.Stream.empty();
                })
                .filter(e -> e.getMontant() != null)
                .mapToDouble(e -> e.getMontant())
                .sum();
    }
}
