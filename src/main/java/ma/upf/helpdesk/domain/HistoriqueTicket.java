package ma.upf.helpdesk.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Trace de chaque evenement survenu sur un ticket (piste d'audit). */
@Entity
@Table(name = "historique_tickets")
public class HistoriqueTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeAction action;

    @Column(length = 255)
    private String ancienneValeur;

    @Column(length = 255)
    private String nouvelleValeur;

    @Column(nullable = false, updatable = false)
    private LocalDateTime date;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    public HistoriqueTicket() {
    }

    public HistoriqueTicket(Ticket ticket, TypeAction action, String ancienneValeur, String nouvelleValeur) {
        this.ticket = ticket;
        this.action = action;
        this.ancienneValeur = ancienneValeur;
        this.nouvelleValeur = nouvelleValeur;
    }

    @PrePersist
    void onCreate() {
        if (date == null) {
            date = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public TypeAction getAction() {
        return action;
    }

    public String getAncienneValeur() {
        return ancienneValeur;
    }

    public String getNouvelleValeur() {
        return nouvelleValeur;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Ticket getTicket() {
        return ticket;
    }
}
