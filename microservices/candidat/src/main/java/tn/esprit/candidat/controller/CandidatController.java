package tn.esprit.candidat.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.candidat.entity.Candidat;
import tn.esprit.candidat.repository.CandidatRepository;

import java.util.List;

// Securite (atelier Keycloak) : roles du client "candidat-service"
//   lecture (GET)                  -> user ou admin
//   ecriture (POST, PUT, DELETE)   -> admin uniquement
@RestController
@RequestMapping("/api/candidats")
@Tag(name = "Candidat", description = "Gestion des candidats")
public class CandidatController {

    private final CandidatRepository repository;

    // Port de l'instance : utile pour voir quelle instance repond
    @Value("${server.port}")
    private String port;

    public CandidatController(CandidatRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "Indiquer quelle instance repond (port)")
    @GetMapping("/hello")
    public String hello() {
        return "Hello from CANDIDAT (port " + port + ")";
    }

    @Operation(summary = "Lister les candidats (roles user ou admin)")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    @GetMapping
    public List<Candidat> getAll() {
        return repository.findAll();
    }

    @Operation(summary = "Recuperer un candidat par ID (roles user ou admin)")
    @ApiResponse(responseCode = "200", description = "Candidat trouve")
    @ApiResponse(responseCode = "404", description = "Candidat introuvable")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    @GetMapping("/{id}")
    public ResponseEntity<Candidat> getById(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Creer un candidat (role admin)")
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public Candidat add(@RequestBody Candidat candidat) {
        return repository.save(candidat);
    }

    @Operation(summary = "Modifier un candidat (role admin)")
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public Candidat update(@PathVariable Long id, @RequestBody Candidat candidat) {
        candidat.setId(id);
        return repository.save(candidat);
    }

    @Operation(summary = "Supprimer un candidat (role admin)")
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repository.deleteById(id);
    }
}
