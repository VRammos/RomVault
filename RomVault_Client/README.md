# RomVault Client 🎮

**RomVault Client** é um aplicativo Android nativo desenvolvido em **Kotlin** e **Jetpack Compose**, projetado especialmente para consoles portáteis (como **AYN Thor**, Retroid Pocket, Odin, ANBERNIC) com suporte nativo a controles físicos (gamepads D-pad e Bluetooth) e telas landscape.

O app conecta-se automaticamente via rede local (**Wi-Fi / Hotspot / USB Tethering**) ao servidor **RomVault** e realiza o cruzamento em tempo real das bibliotecas de jogos na nuvem e no armazenamento do portátil.

---

## 🌟 Funcionalidades Principais

### 1. 🔍 Descoberta Automática na Rede (mDNS)
- Localização instantânea de servidores RomVault ativos via protocolo `_romvault._tcp`.
- Autenticação segura com código **PIN** (`X-Vault-PIN`).

### 2. 📂 Biblioteca Organizada em 2 Níveis
- **Nível 1 (Consoles):** Grid adaptativo exibindo a lista de consoles com ícones em **PNG/GIF animado** (via Coil 2.7.0), quantidade de jogos e tamanho total.
  - Ícones automáticos integrados ao repositório público do **RetroArch** (`retroarch-assets`).
  - Personalização de ícones por console (seletor de mídia com suporte a GIF e PNG).
  - Configuração de pasta exata por console (ex: `Emuladores/3DS/roms`).
  - Ocultação de consoles e pastas de sistema (`"Não é Console"`).
- **Nível 2 (Jogos):** Grid com visualização detalhada dos jogos do console selecionado, divididos por estado de sincronização (**Nuvem**, **Local**, **Sincronizado**).

### 3. 🎯 Modo de Seleção Múltipla em Lote
- Seleção em lote para gerenciamento de grandes coleções (100+ ROMs).
- Barra superior adaptável com contador de seleção e botão **[Selecionar Todos / Desmarcar Todos]**.
- Barra inferior flutuante com ações em lote: **Baixar**, **Backup**, **Arquivar / Liberar Espaço**, **Apagar do Servidor** e **Ocultar ("Não é ROM")**.

### 4. ⚡ Motor de Transferência de Alta Velocidade (`TransferService`)
- Downloads com suporte a retomada (`HTTP Range`) e buffer de **512 KB** para velocidades de 100+ MB/s.
- Uploads com streaming em chunks de 256/512 KB e zero sobrecarga de memória RAM.
- **Trava de Integridade:** No arquivamento, os arquivos locais só são removidos se a confirmação do servidor e a validação do tamanho do arquivo forem 100% corretas. Os arquivos de Save locais e remotos nunca são apagados automaticamente.
- Suporte ao fluxo reverso: **Mover para o Portátil (Baixar e Apagar do Servidor)** e **Apagar do Servidor (Manter só no Portátil)**.

### 5. 🕹️ Mapeamento de Controles Físicos (Gamepad & Toque)
- **A / Enter / D-pad Center:** Abrir item / Alternar seleção.
- **B / Back:** Voltar de nível ou cancelar modo de seleção (`BackHandler`).
- **X / Y / Long Press:** Abrir mini-menu contextual do card focado.
- **LB / RB (L1 / R1):** Alternar entre as abas *Biblioteca*, *Fila* e *Conexão*.
- **Destaque Visual de Foco Branco:** Botões de ação em modais e diálogos destacam-se com borda branca e ampliação visual clara quando focados pelo controle.

---

## 🚀 Como Compilar o Projeto

1. Abra o projeto **RomVault_Client2** no **Android Studio (Ladybug / 2024.2.1+)**.
2. Certifique-se de usar JDK 11 ou 17.
3. Sincronize o projeto com o Gradle.
4. Execute no terminal do projeto:
   ```bash
   ./gradlew assembleDebug
   ```
5. O APK gerado estará disponível em:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## 🛠️ Tecnologias Utilizadas

- **Linguagem:** Kotlin 2.0.21
- **UI Framework:** Jetpack Compose (Material 3) com Compose BOM 2024.10.01
- **Concorrência:** Kotlin Coroutines & Flow (`StateFlow`, `SharedFlow`)
- **Rede & Transferências:** OkHttp 4.12.0
- **Serialização:** `kotlinx.serialization` (JSON)
- **Carregamento de Imagens & GIFs:** Coil Compose 2.7.0 / Coil GIF 2.7.0
- **Descoberta de Serviço:** `NsdManager` (mDNS / DNS-SD)
- **Serviço em Segundo Plano:** Android Foreground Service (`dataSync`), `WakeLock` & `WifiLock`
