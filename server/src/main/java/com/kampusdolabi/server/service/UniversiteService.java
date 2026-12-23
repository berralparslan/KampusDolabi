package com.kampusdolabi.server.service;

import com.kampusdolabi.server.dto.response.AkademikBirimResponse;
import com.kampusdolabi.server.repository.*;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UniversiteService {

    private final UniversiteRepository universiteRepository;
    private final FakulteRepository fakulteRepository;
    private final BolumRepository bolumRepository;
    private final KampusRepository kampusRepository;

    public UniversiteService(
            UniversiteRepository universiteRepository,
            FakulteRepository fakulteRepository,
            BolumRepository bolumRepository,
            KampusRepository kampusRepository) {

        this.universiteRepository = universiteRepository;
        this.fakulteRepository = fakulteRepository;
        this.bolumRepository = bolumRepository;
        this.kampusRepository = kampusRepository;
    }

    public List<AkademikBirimResponse> universiteleriGetir() {

        return universiteRepository
            .findAll(Sort.by("ad").ascending())
            .stream()
            .map(u -> new AkademikBirimResponse(
                u.getId(), u.getAd()
            ))
            .toList();
    }

    public List<AkademikBirimResponse> fakulteleriGetir(
            Integer universiteId) {

        universiteKontrol(universiteId);

        return fakulteRepository
            .findByUniversite_IdOrderByAdAsc(universiteId)
            .stream()
            .map(f -> new AkademikBirimResponse(
                f.getId(), f.getAd()
            ))
            .toList();
    }

    public List<AkademikBirimResponse> bolumleriGetir(
            Integer fakulteId) {

        if (!fakulteRepository.existsById(fakulteId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Fakulte bulunamadi."
            );
        }

        return bolumRepository
            .findByFakulte_IdOrderByAdAsc(fakulteId)
            .stream()
            .map(b -> new AkademikBirimResponse(
                b.getId(), b.getAd()
            ))
            .toList();
    }

    public List<AkademikBirimResponse> kampusleriGetir(
            Integer universiteId) {

        universiteKontrol(universiteId);

        return kampusRepository
            .findByUniversite_IdOrderByAdAsc(universiteId)
            .stream()
            .map(k -> new AkademikBirimResponse(
                k.getId(), k.getAd()
            ))
            .toList();
    }

    private void universiteKontrol(Integer id) {

        if (!universiteRepository.existsById(id)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Universite bulunamadi."
            );
        }
    }
}