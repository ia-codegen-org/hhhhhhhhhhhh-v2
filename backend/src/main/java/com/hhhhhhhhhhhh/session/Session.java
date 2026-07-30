package com.hhhhhhhhhhhh.session;

import jakarta.persistence.*;
import lombok.*;
import com.hhhhhhhhhhhh.formation.Formation;
import com.hhhhhhhhhhhh.formateur.Formateur;
import com.hhhhhhhhhhhh.salle.Salle;
import com.hhhhhhhhhhhh.etudiant.Etudiant;
import java.util.List;
import com.hhhhhhhhhhhh.inscription.Inscription;
import com.hhhhhhhhhhhh.evaluation.Evaluation;
import java.util.Date;
@Entity
@Table(name = "session")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_by")
    private String createdBy;

    @Column(nullable = false)
    private Date dateDebut;

    @Column(nullable = false)
    private Date dateFin;


    // ✅ Champ calculé
    @Transient
    public Integer getNbEtudiants() {
        return etudiants != null ? etudiants.size() : 0;
    }

    @ManyToOne
    @JoinColumn(name = "formation_id")
    private Formation formation;

    @ManyToOne
    @JoinColumn(name = "formateur_id")
    private Formateur formateur;

    @ManyToOne
    @JoinColumn(name = "salle_id")
    private Salle salle;

    @ManyToMany(mappedBy = "sessions")
    private List<Etudiant> etudiants;

    @OneToMany(mappedBy = "session")
    private List<Inscription> inscriptions;

    @OneToMany(mappedBy = "session")
    private List<Evaluation> evaluations;

}
