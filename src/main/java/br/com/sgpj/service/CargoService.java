package br.com.sgpj.service;

import br.com.sgpj.config.cache.CacheNames;
import br.com.sgpj.dto.request.AtribuirPermissoesRequest;
import br.com.sgpj.dto.request.CriarCargoRequest;
import br.com.sgpj.dto.request.RenomearCargoRequest;
import br.com.sgpj.dto.response.CargoResponse;
import br.com.sgpj.entity.*;
import br.com.sgpj.service.useCases.cargo.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CargoService {


    private final CreateCargo createCargo;
    private final ReadCargo readCargo;
    private final UpdateCargo updateCargo;
    private final DeleteCargo deleteCargo;


    public CargoService(CreateCargo createCargo, ReadCargo readCargo, UpdateCargo updateCargo, DeleteCargo deleteCargo) {
        this.createCargo = createCargo;
        this.readCargo = readCargo;
        this.updateCargo = updateCargo;
        this.deleteCargo = deleteCargo;
    }


    // CREATE OPERATIONS
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CARGOS_LISTAGEM, allEntries = true)
    public CargoResponse criar(CriarCargoRequest request, String emailUsuario) {
        return createCargo.criarCargo(request, emailUsuario);
    }

    //READ OPERATIONS
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.CARGOS_LISTAGEM, key = "@cacheKey.pageable(#pageable)")
    public Page<CargoResponse> listarPaginado(Pageable pageable) {
        return readCargo.listarPaginado(pageable);
    }

    //UPDATE OPERATIONS
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CARGOS_LISTAGEM, allEntries = true)
    public CargoResponse atualizarPermissoes(Long cargoId, AtribuirPermissoesRequest request, String emailUsuario) {
        return updateCargo.atualizarPermissoesCargo(cargoId, request, emailUsuario);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.CARGOS_LISTAGEM, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.USUARIOS_LISTAGEM, allEntries = true)
    })
    public CargoResponse renomear(Long cargoId, RenomearCargoRequest request) {
        return updateCargo.renomearCargo(cargoId, request);
    }

    //DELETE OPERATIONS
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.CARGOS_LISTAGEM, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.USUARIOS_LISTAGEM, allEntries = true)
    })
    public void deletar(Long cargoId) {
        deleteCargo.deletarCargo(cargoId);
    }
}
