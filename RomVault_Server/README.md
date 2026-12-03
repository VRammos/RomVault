# RomVault_Server

## Visão Geral

O **RomVault_Server** é uma solução de alto desempenho para Android voltada para gerenciamento, streaming, sincronização e organização de acervos de ROMs e mídias de emulação. Projetado especificamente para rodar em dispositivos móveis e consoles portáteis baseados em Android (como AYN Thor, AYN Odin e similares), o projeto disponibiliza um servidor HTTP embarcado capaz de servir clientes locais ou remotos por meio de uma API RESTful robusta.

O sistema permite a transmissão de arquivos de imagem de disco e cartões via streaming HTTP com suporte a requisições parciais de intervalo (Range headers), upload contínuo de arquivos com *staging* atômico, verificação contínua de integridade do catálogo e isolamento rígido do sistema de arquivos contra vulnerabilidades de travessia de diretório.

---

## Arquitetura & Stack Tecnológica

O RomVault_Server foi concebido seguindo os padrões modernos de desenvolvimento Android e arquitetura reativa, utilizando as seguintes tecnologias e serviços:

* **SDK Target / Min**: Android 14 (API level 34) / Android 8.0 (API level 26).
* **Servidor HTTP Embarcado**: Ktor Server com engine assíncrona **CIO** (*Coroutine-based I/O*), otimizada para alto tráfego concorrente e baixo consumo de memória.
* **Interface de Usuário**: Jetpack Compose totalmente declarativo, estruturado com componentes **Material Design 3 (M3)** e suporte a esquema de cores dinâmico (*Dynamic Color* / Monet).
* **Concorrência & Fluxos de Dados**: Kotlin Coroutines, `StateFlow` e `SharedFlow` para gerenciamento de estado e transmissão de eventos de transferência em tempo real.
* **Persistência de Preferências**: Jetpack DataStore (Preferences DataStore) para persistência reativa da porta do servidor, PIN de autenticação, caminho raiz e listas de exclusão.
* **Serviços de Sistema & Execução em Segundo Plano**:
  * `RomServerService`: Implementação de *Foreground Service* com o tipo `FOREGROUND_SERVICE_TYPE_DATA_SYNC`, mantendo a execução ininterrupta do servidor HTTP mesmo sob políticas agressivas de gerenciamento de energia do sistema operacional.
  * `PowerManager.WakeLock`: *Partial WakeLock* ativo durante a execução do servidor para prevenir a suspensão do processador (CPU sleep).
  * `WifiManager.WifiLock`: *High Performance Wi-Fi Lock* para assegurar baixas latências de rede e manter a interface Wi-Fi em estado de alta taxa de transferência.
* **Acesso ao Armazenamento de Arquivos**: Solicitação e manipulação da permissão especial `MANAGE_EXTERNAL_STORAGE` (`ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`), permitindo acesso nativo via POSIX ao diretório `/storage/emulated/0/ROMs` sem o overhead de abstração do Storage Access Framework (SAF).
* **Descoberta na Rede Local**: `NsdBroadcaster` utilizando o serviço de sistema `NsdManager` para anunciar o serviço via mDNS/DNS-SD com o tipo `_romvault._tcp.`.

---

## Módulo de Segurança e Jaula Rígida (`SafePathResolver`)

A segurança do sistema de arquivos é mantida centralizadamente pelo objeto `SafePathResolver`, que implementa um mecanismo rígido de confinamento (*jail root*) com validação sintática e semântica de caminhos relativos recebidos nos endpoints HTTP.

### Confinamento Estrito (`ALLOWED_JAIL_ROOT`)

Todas as operações de leitura, gravação e exclusão são restritas ao diretório canônico retornado por `ALLOWED_JAIL_ROOT`, por padrão estritamente ancorado em `/storage/emulated/0/ROMs`. Qualquer tentativa de resolver um caminho cujo resultado saia deste limite é sumariamente rejeitada.

### Mitigação de Path Traversal e Double URL Encoding

Antes de integrar os segmentos de caminho à árvore de diretórios, o `SafePathResolver` executa uma validação sintática prévia através da função `isSyntacticallyInvalid`:
* Rejeição de segmentos vazios, elementos de navegação relativa (`.` e `..`).
* Rejeição de caracteres de separação (`/` e `\`), bytes nulos (`\u0000`) ou marcadores de codificação por porcentagem (`%`).
* Rejeição de caminhos absolutos no nível de segmento.

Ao bloquear o caractere `%` na resolução direta de segmentos descompactados pela rota do Ktor, impede-se que ataques de *Double URL Encoding* ultrapassem os mecanismos de limpeza de URI.

### Prevenção de Sibling Directory Bypass (CVE-2022-37423)

Para evitar falhas do tipo *sibling directory bypass*, nas quais um caminho como `/storage/emulated/0/ROMs-secret` poderia validar falsamente contra o prefixo de string `/storage/emulated/0/ROMs`, o `SafePathResolver` utiliza objetos `java.nio.file.Path` com o método `startsWith()`. A comparação opera no nível dos componentes da árvore de caminhos (segmentos de diretório) em vez de comparar sequências de caracteres (*substring matching*).

### Proteção Contra Links Simbólicos (CVE-2024-38819)

Para prevenir escapes da jaula através de arquivos ou diretórios contendo *symlinks*:
1. Validação estrita via `Files.isSymbolicLink(candidate)`. Se o alvo for um link simbólico, a operação é negada.
2. Para arquivos ou pastas existentes, obtém-se o caminho real via `candidate.toRealPath()`, verificando obrigatoriamente se `realTarget.startsWith(baseCanonicalPath)` e `realTarget.startsWith(jail)`.
3. Para caminhos de gravação onde o arquivo final ainda não existe, inspecionam-se iterativamente todos os diretórios ancestrais até a raiz da jaula, garantindo que nenhum ancestral existente seja um link simbólico (`Files.isSymbolicLink(curr)`) e que seu caminho real permaneça dentro dos limites permitidos.

---

## Hardening de Rede e Sessão

### Autenticação & Rate-Limiting (`PinAuthPlugin`)

A comunicação com o servidor pode ser protegida por um código PIN configurável pelo usuário. O controle de acesso é gerenciado pelo plugin customizado do Ktor `PinAuthPlugin`:
* **Cabeçalhos e Parâmetros**: O PIN é validado através do cabeçalho HTTP `X-Vault-PIN` ou do parâmetro de consulta (`query parameter`) `pin`.
* **Rate-Limiting e Bloqueio Temporário (Lockout)**: O sistema monitora o IP de origem do cliente (`call.request.origin.remoteHost`). Após 5 tentativas incorretas consecutivas de autenticação sem um PIN válido, o IP do cliente entra em estado de bloqueio por **5 minutos**.
* **Respostas HTTP**:
  * Falha de autenticação (PIN inválido ou ausente): `401 Unauthorized`.
  * IP bloqueado por excesso de tentativas: `429 Too Many Requests`.
  * Autenticação bem-sucedida: Limpa o histórico de falhas do IP e autoriza a requisição.

### Auto-Shutdown por Inatividade

Para preservar a autonomia da bateria do dispositivo e evitar que serviços permaneçam abertos desnecessariamente na rede local, o `RomServerService` executa um fluxo contínuo de verificação de inatividade:
* A cada requisição HTTP válida autenticada, o carimbo de data/hora `lastActivityTimestamp` é atualizado.
* Uma corrotina em segundo plano verifica periodicamente o tempo decorrido desde a última atividade.
* Caso não existam transferências ativas em andamento (`activeTransfersFlow` vazio) e o tempo de inatividade ultrapasse **30 minutos** (1.800.000 ms), o servidor Ktor é finalizado automaticamente e o serviço em primeiro plano é encerrado.

---

## Engine de Streaming & Performance de Upload

### Streaming com Content-Range (HTTP Partial Content)

O servidor instala a funcionalidade `PartialContent` nativa do Ktor e utiliza `LocalFileContent` para a entrega de arquivos. Isso possibilita:
* Leitura via cabeçalho `Range: bytes=start-end`, essencial para que emuladores e reprodutores executem o carregamento sob demanda (*seekable streaming*) de imagens de discos de grande porte (ISOs de PS2, GameCube, Wii, Switch).
* Suporte a gerenciadores de download cliente com conexões paralelas simultâneas.

### Pipeline de Upload de Alta Performance

Para garantir a máxima taxa de transferência de gravação sem travar a thread principal do sistema:
* **Buffer I/O de 512 KB**: O fluxo de entrada recebido via `ByteReadChannel` do Ktor é processado com um buffer de memória de `512 KB` (`512 * 1024` bytes) através de `BufferedOutputStream(FileOutputStream(partFile), 512 * 1024)`.
* **Staging Atômico (`.part`)**: O upload grava os dados recebidos primeiramente em um arquivo temporário com extensão `.part` (`targetFile.name + ".part"`). Ao concluir a recepção com sucesso e realizar o `flush()`, o sistema executa o renomeamento atômico nativo (`partFile.renameTo(targetFile)`). Caso o sistema de arquivos bloqueie o rename direto, executa-se uma cópia com substituição seguida de exclusão do arquivo `.part`.
* **Telemetria em Tempo Real**: Durante o upload, o progresso da transferência, a quantidade de bytes gravados e a velocidade instantânea em bytes por segundo são calculados e emitidos via `StateFlow` a cada 200 milissegundos para atualização dinâmica da interface e da notificação do sistema.
* **Rescan Assíncrono Pós-Resposta**: Após o término com sucesso da gravação ou exclusão de arquivos, a requisição HTTP retorna imediatamente o código `200 OK` ao cliente. O rescan da biblioteca e a atualização de metadados são disparados assincronamente via `CoroutineScope(Dispatchers.IO)`, evitando atrasos de latência na resposta de rede.

---

## Scanner de Catálogo & Classificação (`RomCatalogScanner`)

O `RomCatalogScanner` é responsável por analisar o diretório raiz `/storage/emulated/0/ROMs`, identificar jogos, agrupar arquivos complementares e gerar uma visão organizada da biblioteca.

### Algoritmo de Varredura em Duas Passadas (Two-Pass Scanner)

O scanner ignora arquivos ocultos (iniciados por `.`), arquivos temporários `.part` e pastas de sistema conhecidas (`IGNORED_SYSTEM_FOLDERS`). A varredura ocorre da seguinte forma:

1. **Passada 1 (Identificação de Pastas de Jogos)**:
   * Varre toda a árvore de diretórios via `walkTopDown()`.
   * Para cada arquivo compatível, verifica se o nome ou extensoes mapeiam para uma plataforma conhecida (`CONSOLE_BY_EXTENSION` ou `KNOWN_CONSOLE_MAP`).
   * Quando um arquivo identificável de jogo é localizado em uma subpasta específica (que não seja a própria pasta da plataforma), o scanner registra essa pasta no mapa de diretórios de jogos (`gameFolderMap`).

2. **Passada 2 (Associação e Roll-Up de Ancestrais)**:
   * Repercorre os arquivos localizados.
   * Para cada arquivo, navega para cima na hierarquia de diretórios até encontrar um ancestral registrado no `gameFolderMap`.
   * Se um ancestral for encontrado, todos os arquivos do subdiretório (jogos base, atualizações, DLCs, arquivos de salvamento) são agrupados sob a mesma entrada de jogo (`GameEntry`), executando o *roll-up* automático de estruturas complexas de arquivos (como faixas `.bin`/`.cue` de PlayStation ou pastas com múltiplos pacotes).

### Classificação por `contentType` e Ordem de Exibição

Cada arquivo encontrado no catálogo é classificado em uma das 4 categorias de conteúdo:
* `SAVE`: Arquivos com extensões de salvamento (`.sav`, `.srm`, `.mcr`, `.dsv`, `.sra`, `.eep`, `.fla`, `.mpk`, `.state`) ou contendo o termo `"save"` no nome ou caminho.
* `DLC`: Arquivos cujo nome contenha o termo `"dlc"`.
* `UPDATE`: Arquivos contendo os termos `"update"`, `"[upd]"`, `"upd "` ou expressão regular de versão `[vN]` (onde N > 0).
* `GAME`: Classificação padrão para arquivos base de ROMs/jogos.

A ordenação interna dos arquivos dentro do mesmo catálogo segue estritamente a prioridade de exibição:
`GAME` (0) > `UPDATE` (1) > `DLC` (2) > `SAVE` (3).

### Filtro de Diretórios de Sistema e Itens Ocultos

* **Pastas de Sistema Ignoradas** (`IGNORED_SYSTEM_FOLDERS`): `sdmc`, `nand`, `sysdata`, `bios`, `textures`, `texture_packs`, `shaders`, `cheats`, `states`, `savestates`, `cache`, `config`, `logs`, `mods`, `dumps`, `load`, `android`.
* **Listas Negras de Exclusão**: Arquivos e plataformas presentes nos conjuntos `hiddenConsoles` e `hiddenGames` configurados no DataStore são omitidos dos resultados da API e da interface de usuário.

---

## Especificação de API (Endpoints HTTP)

Todas as respostas em formato JSON utilizam codificação UTF-8.

### 1. Obter Status do Servidor
* **Método**: `GET`
* **Caminho**: `/api/status`
* **Autenticação**: Requer PIN (se configurado)
* **Resposta de Sucesso (`200 OK`)**:
```json
{
  "isRunning": true,
  "ipAddress": "192.168.1.150",
  "port": 8080,
  "pin": "1234",
  "activeTransfers": 0,
  "totalRoms": 142
}
```

### 2. Listar Arquivos de ROM (Lista Plana)
* **Método**: `GET`
* **Caminho**: `/api/roms`
* **Autenticação**: Requer PIN (se configurado)
* **Resposta de Sucesso (`200 OK`)**:
```json
[
  {
    "id": "5d41402abc4b2a76b9719d911017c592",
    "name": "Super Mario World.sfc",
    "console": "SNES",
    "extension": "sfc",
    "sizeBytes": 524288,
    "lastModified": 1700000000000,
    "relativePath": "SNES/Super Mario World.sfc",
    "folder": "",
    "contentType": "GAME"
  }
]
```

### 3. Obter Biblioteca Estruturada (Agrupada por Consoles e Jogos)
* **Método**: `GET`
* **Caminho**: `/api/library`
* **Autenticação**: Requer PIN (se configurado)
* **Resposta de Sucesso (`200 OK`)**:
```json
[
  {
    "console": "SNES",
    "games": [
      {
        "gameName": "Super Mario World",
        "console": "SNES",
        "folderPath": "",
        "totalSizeBytes": 524288,
        "baseFiles": [
          {
            "id": "5d41402abc4b2a76b9719d911017c592",
            "name": "Super Mario World.sfc",
            "console": "SNES",
            "extension": "sfc",
            "sizeBytes": 524288,
            "lastModified": 1700000000000,
            "relativePath": "SNES/Super Mario World.sfc",
            "folder": "",
            "contentType": "GAME"
          }
        ],
        "updates": [],
        "dlcs": [],
        "saves": []
      }
    ]
  }
]
```

### 4. Download de Arquivo / Streaming
* **Método**: `GET`
* **Caminho**: `/download/{relativePath...}`
* **Parâmetros de Caminho**: `relativePath` - Caminho relativo do arquivo dentro da jaula `/storage/emulated/0/ROMs`.
* **Cabeçalhos Suportados**: `Range: bytes=start-end` (opcional, para streaming parcial).
* **Respostas**:
  * `200 OK` ou `206 Partial Content` com o fluxo binário do arquivo.
  * `403 Forbidden` se o caminho violar as regras do `SafePathResolver`.
  * `404 Not Found` se o arquivo não existir.

### 5. Upload de Arquivo
* **Método**: `POST`
* **Caminho**: `/upload/{relativePath...}`
* **Parâmetros de Caminho**: `relativePath` - Caminho relativo de destino dentro da jaula `/storage/emulated/0/ROMs`.
* **Corpo da Requisição**: Fluxo octeto-stream (`application/octet-stream` ou similar) com os dados binários.
* **Resposta de Sucesso (`200 OK`)**:
```json
{
  "status": "success",
  "file": "Legenda.srt",
  "size": 1048576
}
```
* **Erros**:
  * `403 Forbidden` se o caminho de destino violar a segurança da jaula.
  * `500 Internal Server Error` se ocorrer falha na gravação ou movimentação do arquivo temporário.

### 6. Exclusão de Arquivo ou Diretório
* **Método**: `DELETE`
* **Caminho**: `/api/file/{relativePath...}`
* **Parâmetros de Caminho**: `relativePath` - Caminho relativo do arquivo ou diretório a ser removido.
* **Comportamento**: Se o alvo for um diretório, executa a exclusão recursiva (`deleteRecursively()`). Após a exclusão, faz a limpeza automática de diretórios pai que permanecerem vazios até a raiz da jaula.
* **Resposta de Sucesso (`200 OK`)**:
```json
{
  "status": "deleted",
  "file": "Super Mario World.sfc"
}
```
* **Erros**:
  * `403 Forbidden` para caminhos inválidos.
  * `404 Not Found` se o item não existir.
  * `500 Internal Server Error` se o arquivo não puder ser deletado pelo sistema operacional.

---

## Interface de Usuário & Gestão (Jetpack Compose)

A interface gráfica do aplicativo foi desenvolvida integralmente em Jetpack Compose, estruturada para oferecer usabilidade tanto em telas sensíveis ao toque quanto em consoles portáteis com d-pad/controles físicos.

### Dashboard e Modo de Operação
* **Painel de Controle do Servidor**: Exibe o status da execução do servidor Ktor em tempo real, endereço IP local para conexão, porta ativa, PIN configurado e quantidade de transferências ativas.
* **Alternância de Estado**: Botão de alternância (*toggle*) para iniciar ou parar o serviço de segundo plano instantaneamente.
* **Visualização de Transferências**: Lista dinâmica que exibe os arquivos em download ou upload, progresso em percentual, bytes transferidos contra o total e velocidade em tempo real (formatada automaticamente em B/s, KB/s, MB/s ou GB/s).

### Navegação e Explorador de Arquivos
* **Navegação em 2 Níveis**: Organização visual dividida entre visão geral por consoles/plataformas e detalhamento por jogos/arquivos organizados em abas.
* **Suporte a Mídia Visual (Coil)**: Integração com a biblioteca Coil para carregamento e renderização assíncrona de ícones de consoles e capas de jogos, com suporte nativo a formatos PNG e GIF com cache de memória.
* **Gerenciamento de Arquivos e Exclusão em Lote**: Suporte a modo de seleção múltipla (*multi-selection*) para itens da biblioteca, permitindo a seleção individual ou em massa de ROMs e exclusão direta através do envio de requisições ao sistema de arquivos com caixa de diálogo de confirmação.
