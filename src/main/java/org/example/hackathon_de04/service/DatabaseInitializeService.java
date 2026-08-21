package org.example.hackathon_de04.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.hackathon_de04.model.entity.*;
import org.example.hackathon_de04.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseInitializeService {

    private final PitchTypeRepository pitchTypeRepository;
    private final PitchRepository pitchRepository;
    private final PlayerRepository playerRepository;

    @PostConstruct
    public void initializeDatabase() {
        if (pitchTypeRepository.count() == 0) {
            System.out.println("Initializing generic data for De04...");
            PitchType c1 = pitchTypeRepository.save(new PitchType(null, "Type A", "Description A"));
            PitchType c2 = pitchTypeRepository.save(new PitchType(null, "Type B", "Description B"));
            
            pitchRepository.saveAll(List.of(
                new Pitch(null, "Item 1", "Desc 1", new BigDecimal("100000"), 50, null, c1),
                new Pitch(null, "Item 2", "Desc 2", new BigDecimal("200000"), 30, null, c2)
            ));
            
            playerRepository.saveAll(List.of(
                new Player(null, "User A", "0901234567", "a@example.com", "Address A"),
                new Player(null, "User B", "0912345678", "b@example.com", "Address B")
            ));
        }
    }
}
