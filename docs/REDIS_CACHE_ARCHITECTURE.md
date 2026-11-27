# Documentação Técnica: Arquitetura de Cache Distribuído com Spring Cache e Redis

Este documento detalha o funcionamento da camada de cache distribuído com **Spring Cache** e **Redis (`redis:8.8-alpine`)** no backend do **SGPJ**, incluindo políticas de chaveamento, exclusão de buscas textuais, matriz de invalidação entre domínios, resiliência e provisionamento na nuvem via Terraform e Ansible.

---

## 1. Motivação e Visão Geral da Arquitetura

As telas de catálogo do sistema (**Processos**, **Clientes**, **Solicitações** e **Usuários**) concentram as consultas mais frequentes da operação diária, incluindo filtros por status/cargo/fase/tribunal/prioridade, paginação e cards de KPIs (ex.: chamadas `size=1` na `HomePage.jsx`).

A introdução do **Redis** via **Spring Cache** permite:
1. **Reduzir latência e carga no MySQL**: respostas repetidas de listagens e catálogos estáticos são servidas diretamente da memória do Redis.
2. **Compartilhar cache entre múltiplas instâncias do Backend**: em produção (`ec2-backend-a` e `ec2-backend-b`), ambas as réplicas consultam e invalidam o mesmo servidor Redis hospedado na instância `ec2-observability`.
3. **Manter consistência imediata nas mutações**: qualquer criação, atualização, exclusão, aceite/negação de solicitação ou sincronização assíncrona invalida os caches afetados somente após o *commit* da transação JPA (`transactionAware`).

```mermaid
flowchart LR
    FE["Frontend (React)"] -->|"HTTP/REST"| ALB["ALB + Nginx"]
    ALB --> B1["Backend A (Spring Boot)"]
    ALB --> B2["Backend B (Spring Boot)"]
    B1 -->|"Cache Hit/Miss\nTCP :6379 (requirepass)"| REDIS[("Redis 8.8-alpine\nec2-observability\nmaxmemory 256mb | allkeys-lru")]
    B2 -->|"Cache Hit/Miss\nTCP :6379 (requirepass)"| REDIS
    B1 -->|"Cache Miss / Escritas"| DB[("MySQL\nec2-db :3306")]
    B2 -->|"Cache Miss / Escritas"| DB
```

---

## 2. Fluxo de Leitura e Invalidação Transacional

### 2.1. Leitura (`@Cacheable`) e Bypass em Buscas Textuais

```mermaid
sequenceDiagram
    participant C as Controller
    participant S as Service (@Cacheable)
    participant R as RedisCacheManager
    participant DB as MySQL / Repository

    C->>S: listar(...)
    alt Possui termo de busca textual (query / pesquisa)
        Note over S: condition = "#query == null || #query.isBlank()" -> FALSE
        S->>DB: Executa consulta direta no MySQL (sem gravar no Redis)
        DB-->>S: Resultado
    else Listagem / filtros estruturados (sem texto livre)
        S->>R: Busca chave "sgpj::<cacheName>::<key>"
        alt Cache Hit
            R-->>S: Desserializa JSON tipado -> Page / List
        else Cache Miss (ou falha de conexão Redis)
            S->>DB: Executa consulta no MySQL
            DB-->>S: Resultado
            S->>R: Grava entrada com TTL de 30 minutos
        end
    end
    S-->>C: Resposta HTTP 200
```

### 2.2. Escrita e Invalidação (`@CacheEvict` + `transactionAware`)

O `RedisCacheManager` é construído com `.transactionAware()`. Isso garante que:
- Durante uma transação `@Transactional`, a limpeza (`@CacheEvict`) só é efetivada no Redis **após o commit bem-sucedido** no MySQL.
- Se a transação sofrer *rollback*, o cache não é invalidado indevidamente e nenhuma leitura concorrente lê estado sujo antes do commit.

---

## 3. Catálogo de Caches, Chaves e Políticas

Todos os nomes de cache estão centralizados em [`CacheNames.java`](file:///C:/Users/leona/OneDrive/%C3%81rea%20de%20Trabalho/Backend/src/main/java/br/com/sgpj/config/cache/CacheNames.java) e todas as chaves recebem o prefixo global `sgpj::` com TTL padrão de **30 minutos** (`sgpj.cache.ttl-minutes=30`).

| Cache (`CacheNames`) | Tela(s) / Endpoint(s) | Método no Service | Estratégia de Chave (`CacheKeyGenerator`) | Condição de Cache |
| :--- | :--- | :--- | :--- | :--- |
| `processos:listagem` | `HomePage.jsx` (`GET /processos` + KPIs `size=1`) | `ProcessoService.listarProcessos(...)` | `status=...\|fase=...\|tribunal=...\|prioridade=...\|audiencia=...\|p=...\|s=...\|sort=...` | Somente quando `query` é nulo ou vazio (`#query == null \|\| #query.isBlank()`) |
| `clientes:listagem` | `ClientsPage.jsx` e modal de novo processo (`GET /clientes`) | `ClienteService.listarTodos(...)` | `excluirLead:false` ou `excluirLead:true` | Sempre cacheado |
| `solicitacoes:listagem` | `RequestsPage.jsx` (`GET /solicitacoes` e `GET /solicitacoes/filtrar`) | `SolicitacaoDuvidaService.listarPendentes(...)` e `filtrar(...)` | `pendentes\|p=...\|s=...\|sort=...` ou `estado=...\|pf=...\|ini=...\|fim=...\|p=...\|s=...\|sort=...` | Em `/filtrar`, somente quando `pesquisa` é nula ou vazia |
| `usuarios:listagem` | `UsersPage.jsx` (`GET /usuarios` e `GET /usuarios/cargo`) | `UsuarioService.listarTodos()` e `listarPorCargo(...)` | `todos` ou `cargo:<cargo_lowercase>` | `GET /usuarios/pesquisar` **não é cacheado** (busca textual) |
| `fases-processo:listagem` | Filtros `HomePage.jsx` (`GET /fasesProcesso`) | `FaseProcessoService.listarFases()` | `todas` | Sempre cacheado |
| `tribunais:listagem` | Filtros `HomePage.jsx` (`GET /siglaTribunais`) | `SiglaTribunalService.listarTribunais()` | `todas` | Sempre cacheado |
| `prioridades:listagem` | Filtros `HomePage.jsx` (`GET /prioridades`) | `PrioridadeService.listarPrioridades()` | `todas` | Sempre cacheado |
| `cargos:listagem` | `UsersPage.jsx` / `RolesPage.jsx` (`GET /cargos`) | `CargoService.listarPaginado(...)` | `p=...\|s=...\|sort=...` | Sempre cacheado |

### Por que buscas textuais não são cacheadas?
Buscas livres (`query`, `pesquisa` e `/usuarios/pesquisar`) geram cardinalidade praticamente infinita de chaves conforme o usuário digita termos parciais (como nomes, e-mails ou números CNJ). Evitar cache nessas consultas impede a poluição da memória do Redis e evita despejos prematuros (`allkeys-lru`) dos catálogos principais e filtros estruturados.

---

## 4. Matriz de Invalidação (`@CacheEvict`)

Como as entidades possuem efeitos colaterais entre módulos (por exemplo, criar um processo ativa o cliente; aceitar uma solicitação transforma um `LEAD` em cliente `ATIVO` e cria um processo; renomear um cargo altera o `cargoNome` retornado em `/usuarios`), a invalidação foi mapeada de forma cruzada:

| Operação / Evento | Classe / Método | Caches Invalidados (`allEntries = true`) |
| :--- | :--- | :--- |
| Criar processo (`POST /processos`) | `ProcessoService.criarProcesso` | `processos:listagem`, `clientes:listagem` |
| Atualizar processo (`PUT /processos/{id}`) | `ProcessoService.atualizarProcesso` | `processos:listagem`, `clientes:listagem` |
| Excluir processo (`DELETE /processos/{id}`) | `ProcessoService.deletarProcesso` | `processos:listagem`, `clientes:listagem` |
| Sincronização DataJud (RabbitMQ Consumer) | `UpdateProcesso.atualizarDadosDoDataJud` | `processos:listagem`, `solicitacoes:listagem` |
| Limpeza diária de audiências (02:00) | `HearingCleanupScheduler.processarAudienciasPassadas` | `processos:listagem` |
| Criar cliente (`POST /clientes`) | `ClienteService.criar` | `clientes:listagem` |
| Atualizar cliente (`PUT /clientes/{id}`) | `ClienteService.atualizar` | `clientes:listagem`, `processos:listagem`, `solicitacoes:listagem` |
| Excluir cliente (`DELETE /clientes/{id}`) | `ClienteService.deletar` | `clientes:listagem`, `processos:listagem`, `solicitacoes:listagem` |
| Criar solicitação pública (`POST /solicitacoes`) | `SolicitacaoDuvidaService.criar` | `solicitacoes:listagem`, `clientes:listagem` |
| Aceitar solicitação (`PATCH /solicitacoes/{id}/aceitar`) | `SolicitacaoDuvidaService.aceitar` | `solicitacoes:listagem`, `clientes:listagem`, `processos:listagem` |
| Negar solicitação (`PATCH /solicitacoes/{id}/negar`) | `SolicitacaoDuvidaService.negar` | `solicitacoes:listagem`, `clientes:listagem` |
| Criar / Editar / Perfil / Reativar / Desativar usuário | `UsuarioService` (`criar`, `atualizarUsuario`, `atualizarMeuPerfil`, `reativarUsuario`, `deletar`) | `usuarios:listagem` |
| Criar cargo / Atualizar permissões | `CargoService.criar`, `CargoService.atualizarPermissoes` | `cargos:listagem` |
| Renomear / Excluir cargo | `CargoService.renomear`, `CargoService.deletar` | `cargos:listagem`, `usuarios:listagem` |

---

## 5. Decisões Técnicas no Backend

### 5.1. Serialização Tipada sem `PageImpl` e sem `@class` Polimórfico
Classes padrão do Spring Data (`PageImpl`) e coleções imutáveis do Java (`List.of`, `Stream.toList()`) frequentemente falham com desserialização JSON genérica no Redis. Além disso, `ProcessoAppMiniResponse` referencia as entidades JPA `Prioridade` e `FaseProcesso`, que possuem construtores `protected` sem *setters*.

Para resolver esses cenários de forma limpa e sem alterar contratos REST:
1. **[`CachedPage.java`](file:///C:/Users/leona/OneDrive/%C3%81rea%20de%20Trabalho/Backend/src/main/java/br/com/sgpj/config/cache/CachedPage.java)**: converte `Page<T>` em um `record` plano com conteúdo, número da página, tamanho, `totalElements`, flag `unpaged` e lista de `CachedSortOrder` (preservando `Direction` e `NullHandling`, como `NULLS_LAST` em `dataAudiencia`), reconstruindo um `PageImpl` fiel na leitura.
2. **[`PageRedisSerializer.java`](file:///C:/Users/leona/OneDrive/%C3%81rea%20de%20Trabalho/Backend/src/main/java/br/com/sgpj/config/cache/PageRedisSerializer.java)** e **[`ListRedisSerializer.java`](file:///C:/Users/leona/OneDrive/%C3%81rea%20de%20Trabalho/Backend/src/main/java/br/com/sgpj/config/cache/ListRedisSerializer.java)**: serializers explícitos por tipo (`JavaType` tipado), eliminando `@class` e evitando `LinkedHashMap` em Java `record`s.
3. **[`RedisCacheConfig.java`](file:///C:/Users/leona/OneDrive/%C3%81rea%20de%20Trabalho/Backend/src/main/java/br/com/sgpj/config/cache/RedisCacheConfig.java)**: configura um `ObjectMapper` dedicado com `JavaTimeModule` e visibilidade de campos `PropertyAccessor.FIELD = Visibility.ANY`, garantindo desserialização integral de `Prioridade` e `FaseProcesso`.

### 5.2. Resiliência e Degradação Graciosa
- **`ResilientCacheErrorHandler`**: implementa `CacheErrorHandler` interceptando erros de `GET`, `PUT`, `EVICT` e `CLEAR`. Caso o Redis fique indisponível ou ocorra timeout (`2000ms`), o erro é registrado em log (`WARN`) e a requisição segue normalmente para o MySQL.
- **`management.health.redis.enabled=false`**: impede que uma queda temporária do container Redis torne o endpoint `/actuator/health` do backend `DOWN` no Docker/ALB.
- **Fallback automático via variável `CACHE_TYPE`**: se `enable_observability = false` no Terraform/Ansible, o Ansible injeta `CACHE_TYPE=none`, desabilitando o Redis sem exigir mudanças de código.

---

## 6. Infraestrutura na Nuvem (Terraform + Ansible)

### 6.1. Dimensionamento na EC2 de Observabilidade
O container **`sgpj-redis`** (`redis:8.8-alpine`) roda na instância **`ec2-observability`** (`t3.medium`, 2 vCPUs / 4 GB RAM), compartilhando o host com Grafana, Prometheus, Loki, Alertmanager e CloudWatch Exporter:
- **Memória máxima do cache**: `--maxmemory 256mb` (~6,4% da RAM da instância), suficiente para armazenar dezenas de milhares de respostas JSON de catálogo sem pressionar a stack de observabilidade.
- **Política de remoção**: `--maxmemory-policy allkeys-lru` (remove automaticamente as chaves menos utilizadas recentemente caso atinja 256 MB).
- **Modo cache puro (sem persistência em disco)**: `--save "" --appendonly no`, evitando I/O desnecessário em disco já que o MySQL é a fonte de verdade.
- **Autenticação**: `--requirepass` configurado via variável `redis_password` no Terraform/Ansible.

### 6.2. Rede e Segurança
- No arquivo `terraform/security_groups.tf`, o Security Group `observability` libera a porta TCP `6379` **exclusivamente** para o Security Group `aws_security_group.backend.id` (sem exposição pública para a internet).
- No `ansible/playbooks/site.yml`, o playbook `redis.yml` executa antes de `backend.yml`, garantindo que o Redis esteja respondendo `PONG` antes de o Spring Boot subir.

---

## 7. Variáveis de Ambiente e Comandos de Demonstração

### Variáveis de Ambiente no Backend
| Variável | Padrão (`application.properties`) | Valor em Produção (Ansible) |
| :--- | :--- | :--- |
| `CACHE_TYPE` | `redis` | `redis` (quando `enable_observability=true`) ou `none` |
| `REDIS_HOST` | `localhost` | IP privado da `ec2-observability` |
| `REDIS_PORT` | `6379` | `6379` |
| `REDIS_PASSWORD` | *(vazio)* | Valor de `var.redis_password` |
| `REDIS_TIMEOUT` | `2000ms` | `2000ms` |
| `CACHE_TTL_MINUTES` | `30` | `30` |

### Subindo Localmente com Docker Compose
No diretório `src/main/resources` do Backend:
```bash
docker compose up -d redis
```

### Inspecionando o Cache em Tempo Real (`redis-cli`)
```bash
# Acessar o CLI autenticado no container sgpj-redis
docker exec -it sgpj-redis redis-cli -a <SENHA_REDIS> --no-auth-warning

# Listar todas as chaves gravadas pelo SGPJ
KEYS sgpj::*

# Consultar TTL restante (em segundos) de uma chave específica
TTL "sgpj::processos:listagem::..."

# Ver estatísticas de hits/misses e memória usada
INFO stats
INFO memory
```
