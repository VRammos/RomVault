<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:EA580C,50:F97316,100:FB923C&height=190&section=header&text=RomVault&fontSize=58&fontColor=FFFFFF&fontAlignY=38&desc=Self-Hosted%20ROM%20%26%20GameSave%20Sync%20Ecosystem&descAlignY=62&descSize=18" width="100%" alt="RomVault Banner" />

<a href="https://github.com/VRammos/RomVault">
  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=17&pause=1200&color=FF6B00&center=true&vCenter=true&width=680&lines=AYN+Thor+%E2%86%94+Android+Host+via+mDNS+%26+HTTP;512+KB+Chunked+Streaming+%2B+Atomic+.part+Writes;Hardened+Jail+in+%2Fstorage%2Femulated%2F0%2FROMs" alt="Typing SVG" />
</a>

<br/>

![Kotlin](https://img.shields.io/badge/Kotlin-EA580C?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-F97316?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Ktor CIO](https://img.shields.io/badge/Ktor_Server-FF6B00?style=for-the-badge&logo=ktor&logoColor=white)
![OkHttp](https://img.shields.io/badge/OkHttp-EA580C?style=for-the-badge&logo=square&logoColor=white)
![Android NSD](https://img.shields.io/badge/mDNS_%2F_NSD-F97316?style=for-the-badge&logo=android&logoColor=white)
![Hardened Jail](https://img.shields.io/badge/Path_Jail_Protected-C2410C?style=for-the-badge&logo=shield&logoColor=white)

<br/>

[![Acessar Client](https://img.shields.io/badge/%F0%9F%8E%AE_RomVault__Client-FF6B00?style=flat-square)](./RomVault_Client)
[![Acessar Server](https://img.shields.io/badge/%F0%9F%97%84%EF%B8%8F_RomVault__Server-EA580C?style=flat-square)](./RomVault_Server)
[![Arquitetura](https://img.shields.io/badge/%E2%9A%99%EF%B8%8F_Arquitetura-F97316?style=flat-square)](#-arquitetura-do-sistema)
[![Segurança](https://img.shields.io/badge/%F0%9F%9B%A1%EF%B8%8F_Hardening-C2410C?style=flat-square)](#-segurança-e-hardening)
[![Compilar](https://img.shields.io/badge/%F0%9F%9A%80_Build_%26_Testes-FF6B00?style=flat-square)](#-como-compilar-e-testar)

</div>

<br/>

Ecossistema self-hosted em **Kotlin** e **Jetpack Compose** para gerenciamento, backup e sincronização de bibliotecas de ROMs e GameSaves em rede local entre um portátil Android (**AYN Thor**) e um dispositivo Android atuando como servidor de armazenamento.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🟧 Arquitetura do Sistema

O repositório segue o padrão **monorepo** com duas aplicações independentes que se descobrem automaticamente na rede local via **mDNS / Android NSD** (`_romvault._tcp`) e se comunicam sobre **HTTP** com streaming em blocos de **512 KB**:

```text
┌─────────────────────────────┐         mDNS (_romvault._tcp)         ┌──────────────────────────────────────┐
│       RomVault_Client       │ ◄───────────────────────────────────► │           RomVault_Server            │
│    (Portátil / AYN Thor)    │                                       │      (Host Android / Armazenamento)    │
│                             │   HTTP (Ktor / OkHttp + X-Vault-PIN)  │                                      │
│  • LocalRomScanner          │ ◄───────────────────────────────────► │  • KtorRomServer (CIO)               │
│  • TransferService          │    GET /download (HTTP Range)         │  • SafePathResolver (Jail /ROMs)     │
│  • UI otimizada p/ Controle │    POST /upload (512 KB + .part)      │  • RomCatalogScanner                 │
│  • Estados: LOCAL / CLOUD / │    DELETE /api/file                   │  • RomServerService + Quick Tile     │
│    SYNCED                   │                                       │                                      │
└─────────────────────────────┘                                       └──────────────────────────────────────┘
```

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🔥 Funcionalidades Principais

### 🟠 Biblioteca Unificada em 2 Níveis
* **Organização por Console e Jogo:** O scanner agrupa automaticamente arquivos de **Base**, **Update**, **DLC** e **Save** por título e plataforma, ignorando pastas internas de sistema de emuladores (`sdmc`, `nand`, `bios`, `textures`, `shaders`, `cache`, etc.).
* **Estados de Sincronização ([`RomVault_Client`](./RomVault_Client)):** Cruzamento em tempo real entre o armazenamento local do portátil (`LocalRomScanner`) e o catálogo remoto (`/api/library`), classificando cada jogo como **`LOCAL_ONLY`**, **`CLOUD_ONLY`** ou **`SYNCED`**.
* **Customização Visual ([`RomVault_Server`](./RomVault_Server)):** Suporte a ícones de consoles em PNG e GIF animado via **Coil** (`ImageDecoderDecoder`), além de filtro para ocultar pastas ou arquivos que não sejam ROMs.

### 🟠 Arquivamento Bidirecional e Transferências Resilientes
* **Arquivar (Portátil → Servidor):** Envia jogos do portátil para o celular com streaming em buffer de **512 KB**, valida a integridade exata em bytes após o `200 OK` e remove apenas os arquivos de ROM locais para liberar espaço no microSD — mantendo os **Saves** sempre preservados.
* **Mover para o Portátil (Servidor → Portátil):** Caminho inverso para baixar jogos arquivados de volta ao console e limpar a cópia do servidor após confirmação de integridade.
* **Fila de Transferência em Segundo Plano:** Execução via `ForegroundService` (`TransferService` e `RomServerService`) com gravação atômica em arquivos temporários `.part`, suporte a `HTTP Range` para retomada, atualização de UI com throttle de 200 ms, rescan assíncrono pós-upload e controles de **Retry** e **Limpar Fila**.

### 🟠 Interfaces Dedicadas por Contexto
* **[`RomVault_Client`](./RomVault_Client):** Navegação 100% operável por D-pad/controle físico (`FocusableCard`, `GameDetailModal`) com indicadores visuais de foco e seleção múltipla em lote.
* **[`RomVault_Server`](./RomVault_Server):** Interface focada em toque com gerenciamento em lote, atalho na Central de Controle do Android (`RomServerTileService`) e monitor de transferências ativas.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🛡️ Segurança e Hardening

Como ambos os aplicativos utilizam `MANAGE_EXTERNAL_STORAGE` para ler e gravar coleções em diretórios externos, o servidor implementa defesa em profundidade com política **fail-closed**:

1. **Jaula Rígida de Diretório ([`SafePathResolver.kt`](./RomVault_Server/app/src/main/java/com/romvault/app/security/SafePathResolver.kt)):**
   * Todas as rotas (`/download`, `/upload`, `DELETE /api/file`) passam por um resolvedor central que bloqueia qualquer operação fora de `/storage/emulated/0/ROMs`.
   * Validação baseada em `java.nio.file.Path.normalize().startsWith(...)` (mitigando *Sibling Directory Bypass*), rejeição de symlinks via `Files.isSymbolicLink` / `toRealPath()` e bloqueio sintático de `..`, contrabarras (`\`), null bytes e encoding residual (`%`).
   * Cobertura por testes unitários automatizados ([`SafePathResolverTest.kt`](./RomVault_Server/app/src/test/java/com/romvault/app/security/SafePathResolverTest.kt) e [`KtorRomServerTest.kt`](./RomVault_Server/app/src/test/java/com/romvault/app/server/KtorRomServerTest.kt)) contra payloads clássicos de Path Traversal.
2. **Autenticação e Controle de Sessão:**
   * Autenticação por PIN via header `X-Vault-PIN` (`PinAuthPlugin`).
   * **Rate-Limiting / Lockout:** Bloqueio automático de 5 minutos por IP (`429 Too Many Requests`) após 5 tentativas consecutivas de PIN incorreto.
   * **Auto-Shutdown:** Encerramento automático do servidor HTTP e do serviço em segundo plano após 30 minutos de inatividade sem transferências ativas.
3. **Sanitização no Cliente ([`TransferService.kt`](./RomVault_Client/app/src/main/java/com/romvault/client/service/TransferService.kt)):**
   * Sanitização de nomes de arquivos recebidos pela API e validação de contenção no diretório de destino escolhido antes de gravar qualquer byte no portátil.

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## ⚡ Stack Tecnológica

| Camada | [`RomVault_Client`](./RomVault_Client) | [`RomVault_Server`](./RomVault_Server) |
| :--- | :--- | :--- |
| **Linguagem & UI** | Kotlin, Jetpack Compose, Material 3 | Kotlin, Jetpack Compose, Material 3 |
| **Rede & API** | OkHttp, Kotlinx Serialization | Ktor Server (CIO), ContentNegotiation |
| **Descoberta Local** | Android NSD (`NsdManager`) | Android NSD (`NsdBroadcaster`) |
| **Background** | `TransferService` (`ForegroundService`) | `RomServerService` + `TileService` |
| **Mídia & Ícones** | Coil Compose + Coil GIF | Coil Compose + Coil GIF |
| **Testes** | JUnit 4 | JUnit 4 (`SafePathResolverTest`, `KtorRomServerTest`) |

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 📂 Estrutura do Repositório

```text
RomVault/
├── RomVault_Client/               # Aplicativo cliente (AYN Thor / portáteis Android)
│   └── app/src/main/java/com/romvault/client/
│       ├── data/                  # Modelos unificados, NSD, OkHttp client, scanner local e prefs
│       ├── service/               # TransferService (fila de download/upload e arquivamento)
│       ├── ui/                    # Telas Compose, modais e componentes focáveis por controle
│       └── utils/                 # Loader de imagens Coil, catálogo de ícones e storage
│
└── RomVault_Server/               # Aplicativo servidor (Host Android)
    ├── app/src/main/java/com/romvault/app/
    │   ├── data/                  # Scanner de catálogo, modelos e preferências
    │   ├── network/               # NsdBroadcaster e utilitários de IP local
    │   ├── security/              # SafePathResolver (jaula em /storage/emulated/0/ROMs)
    │   ├── server/                # KtorRomServer, PinAuthPlugin e StreamingUtils
    │   ├── service/               # RomServerService (auto-shutdown) e RomServerTileService
    │   └── ui/                    # Interface Compose de gerenciamento de consoles e ROMs
    └── app/src/test/java/com/romvault/app/
        ├── security/              # Testes unitários de Path Traversal e symlinks
        └── server/                # Testes de rotas e autenticação Ktor
```

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:EA580C,100:FB923C&height=3" width="100%" />

## 🚀 Como Compilar e Testar

### Pré-requisitos
* Android Studio (Ladybug ou superior) com **JDK 17**
* Android SDK 34+
* Ambos os dispositivos conectados à mesma rede local Wi-Fi (ou via Hotspot direto do celular para o portátil)

### Build via Linha de Comando

```bash
# Compilar o APK de debug do Servidor e rodar os testes de segurança
cd RomVault_Server
./gradlew testDebugUnitTest assembleDebug

# Compilar o APK de debug do Cliente
cd ../RomVault_Client
./gradlew assembleDebug
```

Os APKs gerados ficam disponíveis em `app/build/outputs/apk/debug/` dentro de cada módulo. Ao abrir cada aplicativo pela primeira vez, conceda a permissão de **Acesso a todos os arquivos** (`MANAGE_EXTERNAL_STORAGE`) e desative restrições de bateria no aparelho servidor para evitar quedas durante transferências longas.

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:EA580C,50:F97316,100:FB923C&height=110&section=footer" width="100%" alt="RomVault Footer" />