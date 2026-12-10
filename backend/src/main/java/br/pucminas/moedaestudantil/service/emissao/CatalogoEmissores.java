package br.pucminas.moedaestudantil.service.emissao;

import br.pucminas.moedaestudantil.exception.RegraNegocioException;
import br.pucminas.moedaestudantil.model.CategoriaVantagem;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Indireção entre quem pede o documento ({@code MoedaService}) e os emissores concretos. Recebe todos os
 * emissores por injeção e monta o mapa categoria → emissor: uma nova categoria só exige um novo emissor
 * anotado com {@code @Component}, sem {@code switch} e sem alterar esta classe.
 */
@Component
public class CatalogoEmissores {

    private final Map<CategoriaVantagem, EmissorDocumentoResgate> emissores = new EnumMap<>(CategoriaVantagem.class);

    public CatalogoEmissores(List<EmissorDocumentoResgate> todos) {
        for (EmissorDocumentoResgate emissor : todos) {
            if (emissores.putIfAbsent(emissor.categoria(), emissor) != null) {
                throw new IllegalStateException("Mais de um emissor para a categoria " + emissor.categoria());
            }
        }
    }

    public EmissorDocumentoResgate emissorPara(CategoriaVantagem categoria) {
        EmissorDocumentoResgate emissor = emissores.get(categoria);
        if (emissor == null) {
            throw new RegraNegocioException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Não há documento de resgate definido para a categoria " + categoria);
        }
        return emissor;
    }
}
