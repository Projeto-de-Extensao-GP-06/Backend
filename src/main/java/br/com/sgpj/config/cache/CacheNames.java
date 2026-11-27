package br.com.sgpj.config.cache;

/**
 * Constantes centralizadas com os nomes dos caches gerenciados pelo Spring Cache no SGPJ.
 */
public final class CacheNames {

    public static final String PROCESSOS_LISTAGEM = "processos:listagem";
    public static final String CLIENTES_LISTAGEM = "clientes:listagem";
    public static final String SOLICITACOES_LISTAGEM = "solicitacoes:listagem";
    public static final String USUARIOS_LISTAGEM = "usuarios:listagem";
    public static final String FASES_PROCESSO = "fases-processo:listagem";
    public static final String SIGLAS_TRIBUNAIS = "tribunais:listagem";
    public static final String PRIORIDADES = "prioridades:listagem";
    public static final String CARGOS_LISTAGEM = "cargos:listagem";

    private CacheNames() {
    }
}
