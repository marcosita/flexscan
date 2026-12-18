# Prompt mestre | FlexScan Android: redesign de UI/UX

## Missão

Atue como engenheiro Android sênior e designer de produto. Implemente de forma incremental a interface apresentada nas três pranchas do FlexScan. O objetivo é melhorar a leitura rápida das métricas, simplificar a navegação e tornar estados de conexão, diagnóstico e gravação inequívocos. **Não reescreva o app.**

- Repositório: https://github.com/marcosita/flexscan
- Stack existente: Kotlin, Jetpack Compose, Material 3 e Room.
- Referência da auditoria: commit `ea0ec80`. Não force o checkout nesse commit. Compare a estrutura abaixo com o código atual e use o HEAD real como referência de trabalho.
- Idioma: pt-BR. Dados, números, rotas e nomes nas pranchas são exemplos; não devem aparecer na produção.
- O app é executado no telefone. Este trabalho não implementa Android Auto.

## 1. Antes de editar

1. Leia `README.md`, `CHANGELOG.md` e as instruções do repositório. Registre branch, SHA atual e `git status --short`. Não sobrescreva alterações locais nem descarte arquivos. Se houver conflito com a área a modificar, use um checkout separado ou peça direção antes de mexer nesses arquivos.
2. Inspecione `MainActivity.kt`, `ui/theme/`, `ui/screens/`, `ui/components/`, `ui/viewmodel/MainViewModel.kt`, os modelos de telemetria/templates, repositório e preferências. Identifique como o app distingue dados válidos, falta de leitura e desconexão. Registre o que precisa apenas de UI e o que requer mudanças mínimas no modelo de apresentação.
3. Use uma branch local nova, sugestão `feat/flexscan-ui-ux-v1`, a partir da base atual aprovada para o trabalho. Registre o resultado dos testes existentes, se o ambiente permitir, e siga a ordem abaixo sem parar no planejamento. Não faça commit, push, PR, merge ou publicação sem autorização explícita.

## 2. Como interpretar as referências visuais

| Arquivo | O que implementar |
|---|---|
| `mockups/FlexScan-01-Painel-Direcao.png` | Painel ATIVO em tema escuro e claro, mais o estado de reconexão sem leituras ao vivo. |
| `mockups/FlexScan-02-Viagens-Diagnostico-Ajustes.png` | Histórico enxuto, diagnóstico antes da primeira leitura e ajustes organizados por tarefa. |
| `mockups/FlexScan-03-Consumo-Detalhe-Pareamento.png` | Consumo por período, detalhe da viagem com mapa e entrada para parear o ELM327. A imagem do Adaptador tem duas abas destacadas por engano: selecione **apenas Ajustes**. |

As imagens definem a hierarquia e a aparência, não medidas de produção. Não use as imagens como fundos nem como telas estáticas. Construa componentes Compose reais, com textos, números e estados ligados às fontes existentes. Interprete de forma responsiva. Se houver divergência, priorize nesta ordem: **integridade dos dados e acessibilidade → regras deste prompt → aparência do mockup**. Não copie valores ilustrativos nem mapas decorativos como dados reais.

## 3. Design system FlexScan v1

### Tokens semânticos

| Token | Escuro | Claro |
|---|---|---|
| background | #0B111A | #F1F5F9 |
| surface | #131C2A | #FFFFFF |
| surfaceRaised | #1B273A | #E2E8F0 |
| textPrimary | #F1F5F9 | #0F172A |
| textSecondary | #94A3B8 | #475569 |
| primary | #10B981 | #047857 |
| onPrimary | #0B111A | #FFFFFF |
| info | #7DD3FC | #075985 |
| warning | #FBBF24 | #92400E |
| critical | #FCA5A5 | #B91C1C |

- Centralize tokens no `MaterialTheme` e, para estados exclusivos de telemetria, em um provedor de tema do FlexScan. Evite estado global mutável para cor e evite hexadecimais dispersos pelas telas. Preserve a preferência de tema existente. Defina também os papéis de contorno, foco, desabilitado, sucesso e seus contrastes; não derive texto essencial de baixa opacidade.
- Fonte do sistema, algarismos tabulares onde possível. Velocidade 64–72 sp; consumo 36–44 sp; títulos 20–24 sp; corpo 16 sp; legendas 14 sp. São referências responsivas, não valores que impeçam a escala de fonte. Respeite áreas seguras e navegação do Android.
- Grade de 4/8/12/16/24/32 dp; margens iniciais de 16 dp; raios de 12 dp em controles e 16 dp em cards. Alvos de toque de pelo menos 48 × 48 dp. Contraste mínimo de 4,5:1 para texto normal e 3:1 para elementos não textuais essenciais e texto grande. Não use cor sozinha para estados. Teste ambas as paletas.
- Prefira superfícies discretas. Nada de brilho, gradientes, animações chamativas ou ornamentos que disputem com a leitura. Ícones têm texto ou rótulo acessível conforme a função.
- Componentes iniciais sugeridos: `ConnectionBanner`, `TelemetryValue`, `MetricCard`, `PrimaryButton`, `ValidatedField`, `DiagnosticState`, `TripRow`, estados reutilizáveis de vazio, carregamento e erro. Adicione previews claro/escuro e exemplos de dados indisponíveis. Use recursos de strings e plurais, não repita literais em composables.

## 4. Navegação e fluxos

Navegação principal: **Painel · Viagens · Diagnóstico · Ajustes**. Consumo é uma seção de Viagens, não uma quinta aba. Rotas internas mantêm a seleção da aba pai e preservam o comportamento de Voltar e, quando viável, filtros e posição de lista. Não dependa de swipe para trocar seção. Verifique conflito de gestos com o mapa.

### 4.1 Painel Direção

- Exiba estado da conexão, velocidade como elemento principal, RPM secundário e consumo destacado uma única vez. Latência, tensão e sensores avançados ficam no modo Técnico. Trate templates Direção, Economia e Técnico como predefinições; preserve todos os templates salvos e seus identificadores. Não exclua nenhum template antigo para reduzir as opções iniciais.
- Separe criação/edição de templates e ações de configuração da superfície principal. Não exija toques durante a condução. Na primeira abertura sem adaptador, mostre uma entrada **Conectar adaptador**; após configurar, volte ao painel de leitura.
- Defina estados de UI para desconectado, conectando/inicializando, conectado com leitura, reconectando, erro e demonstração. Rotule dados simulados permanentemente; nunca faça sessão simulada parecer uma leitura real. Não habilite uma demonstração fictícia se ela não existir: integre ao simulador existente e teste ou registre a pendência.
- Diferencie **0 real**, **aguardando leitura**, **sem conexão**, **sensor indisponível** e **amostra antiga**. Em desconexão/reconexão, zere a representação visual do arco e use traços sem valores antigos: `— RPM`, `— km/h`, `—` no card de consumo. Não converta amostra ausente em zero. Se o domínio não fornece disponibilidade, adicione um estado explícito de apresentação com origem verificável; não deduza indisponibilidade de todo valor igual a zero.
- Mostre `km/L` em movimento e `L/h` parado com motor ligado, usando a lógica de movimento já validada no domínio. Se não houver leitura válida, use o estado indisponível. Padronize casas decimais e formatação brasileira; não altere as fórmulas nesta etapa.

### 4.2 Viagens e Consumo

- Seções **Histórico** e **Consumo**. Histórico: data/rota, distância, média e custo estimado em linhas leves. Detalhes em tela própria: duração, resumo e mapa só quando houver coordenadas válidas. Se o GPS não foi gravado ou o mapa não carregar, mantenha o restante utilizável e mostre mensagem específica.
- Consumo: períodos já suportados no código, média, custo estimado e gráfico a partir de dados reais. Forneça resumo textual acessível do gráfico. Sem viagens no período, mostre estado vazio, não barras falsas nem média zero. Mantenha estados de GPS distintos: desativado, permissão negada, esperando sinal, gravando e indisponível. Não anuncie gravação se o sistema ainda não confirmou dados.
- Se não houver viagens, disponibilize **Conectar adaptador** como ação útil. Mova indicadores técnicos, calibração e locais salvos para ajustes apropriados, mantendo os atalhos necessários. Não mude retrospectivamente dados históricos, fórmulas, gravação de viagens ou política de backup como parte deste redesign.

### 4.3 Diagnóstico

- Estados mínimos: **Ainda não verificado**, **Verificando…**, **Nenhum código encontrado nesta leitura**, **Códigos encontrados**, **Leitura incompleta** e **Não foi possível concluir**. Exiba a última leitura válida com data/hora, deixando claro quando ela é histórica. Um resultado vazio sem confirmação de resposta válida nunca significa “OK”. Se a camada atual não distingue sucesso vazio de falha, use um estado inconclusivo até ter uma evidência confiável; documente a lacuna.
- **Ler códigos** é a ação primária e requer conexão suficiente. Não promova a limpeza de códigos nem teste escrita na ECU. Se a interface existente expõe a limpeza com sucesso não verificado, não a promova na nova tela; reporte separadamente. Não faça leitura disparada automaticamente pela simples abertura da tela.

### 4.4 Ajustes e adaptador

- Agrupe **Adaptador**, **Veículo e combustível**, **Aparência**, **Privacidade** e **Sobre**. Use formulários simples e deixe método de cálculo/calibração em **Avançado**. Campos vazios ou inválidos mostram erro no próprio campo; não gravar substitutos silenciosos. Aceite entrada decimal pt-BR quando aplicável.
- Sem adaptador: instrução curta para usar com o carro parado, **Buscar adaptadores** como ação principal e demonstração como secundária se implementada. Durante busca/pareamento/conexão, mostre progresso, resultado vazio, Bluetooth desligado, permissão negada, erro e recuperação adequada. Não dispare permissões em massa na abertura.
- Peça Bluetooth quando o usuário iniciar a ação que precisa dele. GPS para gravar trajetos deve ser solicitado na ação correspondente; preserve diferenças de permissões entre versões Android, inclusive requisitos de descoberta Bluetooth em versões antigas. Negar GPS não deve bloquear funções que não precisam de localização. Não prometa gravação em segundo plano se o app não a sustenta.

## 5. Sequência e limites

1. **Fase 1:** tema, tokens, componentes básicos, barra de conexão, painel Direção e estados de Diagnóstico.
2. **Fase 2:** quatro abas, Histórico/Consumo/Detalhe da viagem, reorganização de Ajustes e fluxo de Adaptador. Valide regressões nas duas fases; use alterações pequenas para facilitar revisão.
3. **Fora do escopo:** trocar SDK/Gradle ou dependências sem necessidade comprovada; publicar versão; reescrever Bluetooth, parser OBD2, GPS/serviços de fundo, banco ou fórmulas; alterar defaults de combustível; recalcular históricos; mudar tipos de rota; apagar dados; conectar a serviços externos. Se um problema impedir estados verdadeiros, permita somente a menor mudança necessária na interface/modelo de apresentação ou registre o bloqueio.

## 6. Critérios de aceite e validação

- **Layout:** em 360 × 640 dp com fonte padrão, velocidade, consumo e conexão ficam legíveis sem rolar no modo Direção (respeite barras do sistema). Com fonte ampliada e em largura menor, reflow ou rolagem vertical controlada, sem sobreposição, truncamento de ação ou conteúdo inacessível. Verifique tema claro/escuro, teclado e áreas seguras.
- **Telemetria:** valide casos simulados de movimento, marcha lenta, zero válido, sensor indisponível, perda de conexão e reconexão. Nunca retenha um valor como se fosse atual após perda de leitura. Não faça o TalkBack repetir anúncios a cada amostra.
- **Diagnóstico:** primeira abertura não mostra “Sem erros”; falha não vira sucesso; leitura válida vazia e leitura com códigos têm resultados distintos; operação não executada não altera o histórico anterior.
- **Navegação:** apenas uma aba selecionada. Consumo acessível por Viagens. O detalhe retorna para a lista preservando o contexto. Ajustes e demo existentes permanecem alcançáveis.
- **Permissões e registros:** verifique negado/concedido, sem GPS, sem rota e sem adaptador, sem dados de exemplo na produção. Valide que editar a interface não apaga templates ou viagens reais.
- **Testes:** rode, se o ambiente permitir, `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`. Use testes unitários para mapeamento estado → rótulo/unidade e testes Compose ou previews para os cenários sem hardware. Não afirme teste com ELM327 ou carro se não aconteceu. Se houver teste em aparelho, faça as interações com o veículo parado e sem enviar comandos de escrita à ECU. Se faltar Android SDK, Gradle, emulador ou hardware, registre qual verificação ficou pendente, sem simular sucesso de build.
- **Entrega do Antigravity:** informe branch, commit-base, arquivos alterados, decisões de UX, resultados exatos dos comandos e pendências. Inclua capturas comparáveis com as pranchas se rodar no emulador/aparelho, e indique diferenças. Sem capturas reais, identifique previews como previews. Ao terminar, deixe o trabalho local para revisão.

