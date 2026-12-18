# FlexScan OBD2 (`v1.2.0-beta`)

Aplicativo Android de telemetria automotiva, cálculo de consumo Flex, rastreamento de rotas por GPS e diagnóstico OBD2 via adaptadores Bluetooth **ELM327**.

---

## Principais Funcionalidades

### 1. Painel de Telemetria em Tempo Real
- **Templates Personalizáveis:** escolha entre painéis prontos (*Painel 1 • Direção*, *Integrado • Centro*, *Painel 2 • Economia*, *Painel 3 • Técnico*) ou crie/edite seus próprios templates selecionando apenas os PIDs desejados.
- **Dois Estilos de Mostrador Principal:**
  - **Lado a Lado:** conta-giros circular à esquerda + velocímetro digital, marcha e indicador ECO à direita.
  - **Integrado • Centro:** velocímetro digital centralizado dentro do arco do conta-giros junto com RPM, marcha e ECO.
- **Indicador de Marcha (1ª a 5ª):** cálculo calibrado pela relação RPM/velocidade para câmbios manuais de 5 marchas (`1ª`, `2ª`, `3ª`, `4ª`, `5ª`, `N`, `P`).
- **Barra de Faixa de Operação em 3 Zonas (`RangeGaugeBar`):** cada métrica (temperatura do líquido de arrefecimento, tensão da bateria, carga do motor, MAP, TPS, consumo, etc.) exibe visualmente as zonas **Abaixo**, **Ideal** e **Acima** da referência, com ponteiro de leitura atual e alerta visual.
- **Tela Sempre Acesa:** mantém a tela ligada continuamente (`FLAG_KEEP_SCREEN_ON`) durante o uso do aplicativo.

### 2. Consumo Flex, Endereços Salvos & GPS Assíncrono
- **Cálculo em Tempo Real:**
  - Suporte a **Sensor MAF (PID `01 10`)** e **Speed-Density (`MAP + IAT + RPM`)** configurável com cilindrada e eficiência volumétrica (VE%).
  - **Fator Flex:** suporte a **Gasolina E27**, **Etanol Hidratado** e **Mistura Flex** proporcional, com cálculo de `km/L`, `L/h`, litros consumidos e custo estimado (`R$`).
- **Viagem Atual Ao Vivo + Histórico:** exibe consumo instantâneo, média da viagem, distância e custo em tempo real, salvando automaticamente cada trajeto no banco local (Room).
- **Cadastro de Endereços (Casa, Trabalho, Outros):** salve locais usando a posição GPS atual ou digitando o endereço (geocodificação).
- **Rastreamento GPS Independente:** captura pontos de rota em paralelo (`LocationManager`) sem usar o barramento Bluetooth, garantindo **zero interferência na latência/delay dos painéis**.

### 3. Mapa Gratuito & Histórico de Viagens
- **OpenStreetMap integrado (OSMDroid):** exibe a rota percorrida em mapa interativo gratuito (sem necessidade de chave de API ou faturamento), junto com consumo médio, litros gastos, custo, velocidade média/máxima, duração e Eco Score.
- **Integração externa:** botão para abrir o destino no aplicativo de mapas/navegação instalado no aparelho.

### 4. Conexão Bluetooth ELM327 Inteligente
- **Conexão Automática:** após o primeiro pareamento/conexão, o aplicativo reconecta automaticamente ao adaptador salvo ao iniciar ou quando o veículo volta a ficar ao alcance.
- **Detecção de Ignição Desligada:** ao desligar o veículo ou desconectar o adaptador, a viagem em andamento é salva, os mostradores são zerados automaticamente e voltam a registrar dados do zero assim que o motor é religado.

### 5. Diagnóstico OBD2 (DTCs)
- Varredura de códigos de falha ativos (**Mode 03**) e pendentes (**Mode 07**) com dicionário descritivo, causas prováveis e limpeza de códigos (**Mode 04**).

### 6. Aparência & Versionamento
- **Tema Claro e Escuro:** alternância entre **Escuro (Noturno)** e **Claro (Diurno)** na aba *Configurações*.
- **Histórico de Versões no App:** acesso direto às novidades e correções da versão em *Configurações → Ver novidades, correções e histórico de versões* (e em [CHANGELOG.md](CHANGELOG.md)).

---

## Stack Tecnológica

- **Linguagem:** Kotlin 2.0.21
- **UI:** Jetpack Compose + Material 3
- **Persistência Local:** Room (`trips`, `dtc_records`, `saved_places`) + `SharedPreferences` (`VehiclePreferences`)
- **Concorrência:** Kotlin Coroutines & `StateFlow`
- **OBD2 / Bluetooth:** Bluetooth Classic SPP/RFCOMM (`Elm327BluetoothManager`) com fila sequencial via `Mutex`
- **Mapas e Localização:** `osmdroid-android` 6.1.20 (OpenStreetMap) + `LocationManager` / `Geocoder`

---

## Estrutura do Projeto

```text
app/src/main/java/br/com/isol/flexscan/
├── FlexScanApplication.kt          # Inicialização de banco, rastreador GPS, Bluetooth e repositório
├── MainActivity.kt                 # Splash, KeepScreenOn, navegação por abas e tema
├── data/
│   ├── local/                      # Room Database, DAOs, Entities e VehiclePreferences
│   ├── location/                   # GpsRouteTracker e RoutePoint
│   ├── obd/                        # Elm327BluetoothManager, ObdPidParser, ObdSimulatorEngine
│   └── repository/                 # FlexScanRepository (telemetria, auto-reconexão, viagens, locais)
├── domain/model/                   # TelemetryData, ConsumptionCalculator, DashboardTemplate, DtcDictionary
└── ui/
    ├── components/                 # RouteMapView (OSMDroid)
    ├── screens/                    # DashboardScreen, ConsumptionScreen, DiagnosticsScreen, TripsScreen, SettingsScreen
    ├── theme/                      # Color.kt (Paletas Claro/Escuro) e Theme.kt
    └── viewmodel/                  # MainViewModel
```

---

## Como Compilar e Testar

- **Compile SDK:** 35 | **Min SDK:** 26 | **Target SDK:** 35
- **Versão Atual:** `1.2.0-beta` (`versionCode = 3`)

```bash
# Gerar APK de debug
./gradlew assembleDebug

# Executar testes unitários
./gradlew testDebugUnitTest
```

O APK de debug é gerado em `app/build/outputs/apk/debug/app-debug.apk`.

---

## Histórico de Versões

Consulte todas as novidades e correções detalhadas em [CHANGELOG.md](CHANGELOG.md).

---

## Autoria e Distribuição Gratuita

Desenvolvido por **Marcos Lima — Hostwind Brasil · Tecnologia e Marketing**  
[hostwind.com.br](https://hostwind.com.br)

- **Página de download gratuito:** [https://hostwind.com.br/flexscan](https://hostwind.com.br/flexscan)
- **WhatsApp de contato / suporte:** [(16) 98206-7041](https://wa.me/5516982067041)
- **Requisitos:** Android 8.0+ e adaptador ELM327 Bluetooth
- **Instalação (APK):** ao instalar fora da Play Store, caso o Play Protect exiba aviso, toque em *Mais detalhes → Instalar mesmo assim*.
- **Espelho de versões:** GitHub Releases mantido com o mesmo número de versão do aplicativo.


