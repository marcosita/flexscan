# Changelog - FlexScan OBD2

## v1.2.0-beta (Build 3)
### Novidades e Melhorias
- **Tela sempre ligada**: mantém a tela do celular ativa continuamente durante o uso do aplicativo.
- **Consumo ao vivo e histórico real**: integração em tempo real de distância, litros consumidos e média (km/L), com salvamento automático no banco local.
- **Endereços Salvos & GPS assíncrono**: cadastro de locais (*Casa*, *Trabalho*, *Outros*) via GPS atual ou endereço, com rastreamento em paralelo que não interfere no delay dos painéis.
- **Mapa gratuito (OpenStreetMap / OSMDroid)**: exibição da rota traçada no mapa, consumo médio, velocidade média/máxima, distância e tempo de viagem.
- **Conexão automática**: reconexão automática com o adaptador ELM327 após a primeira conexão.
- **Mostradores aprimorados**: barra de faixa de operação em 3 zonas (*Abaixo / Ideal / Acima*), novo template **Integrado • Centro** (RPM + Velocidade juntos) e correção do indicador de marcha (1ª a 5ª).
- **Tema Claro / Escuro**: opção de alternar entre tema escuro (noturno) e claro (diurno) nas Configurações.
- **Design System**: aumento de legibilidade das fontes (mínimo 12sp) e alvos de toque de botões padronizados.

### Correções
- Correção do congelamento de dados ao desligar o veículo: os valores são zerados automaticamente e retomados ao ligar a ignição.
- Correção da tela de Consumo que permanecia zerada por ausência de viagens reais gravadas.

## v1.1.0 (Build 2)
- Templates personalizáveis de painel e otimização de leitura de PIDs.
- Cálculo Speed-Density (MAP + IAT + RPM) e fator Flex.

## v1.0.0 (Build 1)
- Versão inicial com conexão Bluetooth ELM327, painel OBD2 e diagnóstico de códigos DTC.

