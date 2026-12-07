package ma.upf.helpdesk.repository;

import ma.upf.helpdesk.domain.Categorie;
import ma.upf.helpdesk.domain.Technicien;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TechnicienRepository extends JpaRepository<Technicien, Long>, JpaSpecificationExecutor<Technicien> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<Technicien> findBySpecialiteAndDisponibleTrue(Categorie specialite);

    long countByDisponibleTrue();
}
