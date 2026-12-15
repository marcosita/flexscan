package br.com.isol.flexscan.domain.model

/**
 * Dicionário local de códigos de falha OBD2 (P0xxx) traduzidos para português
 * com descrição técnica e causa provável.
 */
object DtcDictionary {

    data class DtcEntry(
        val title: String,
        val description: String,
        val probableCause: String
    )

    private val entries: Map<String, DtcEntry> = mapOf(
        "P0100" to DtcEntry(
            "Falha no Circuito do Sensor MAF",
            "Sinal fora da faixa esperada no medidor de fluxo de massa de ar.",
            "Conector oxidado, fio rompido ou sensor MAF sujo/defeituoso."
        ),
        "P0101" to DtcEntry(
            "Faixa/Desempenho do Sensor MAF",
            "Leitura do fluxo de ar incompatível com abertura de borboleta e RPM.",
            "Entrada de ar falsa após o MAF, filtro de ar obstruído ou sensor contaminado."
        ),
        "P0106" to DtcEntry(
            "Faixa/Desempenho do Sensor MAP",
            "Pressão absoluta do coletor incoerente com a carga do motor.",
            "Mangueira de vácuo solta/rachada ou sensor MAP defeituoso."
        ),
        "P0110" to DtcEntry(
            "Falha no Sensor de Temperatura do Ar (IAT)",
            "Circuito do sensor de temperatura do ar admitido com leitura inválida.",
            "Sensor IAT desconectado, em curto ou com resistência alterada."
        ),
        "P0115" to DtcEntry(
            "Falha no Sensor de Temperatura do Líquido (ECT)",
            "Sinal inválido no sensor de temperatura do arrefecimento.",
            "Chicote danificado ou sensor ECT com defeito."
        ),
        "P0120" to DtcEntry(
            "Falha no Sensor de Posição da Borboleta (TPS)",
            "Tensão do sensor TPS A fora dos limites operacionais.",
            "Corpo de borboleta (TBI) sujo, mau contato ou trilha desgastada."
        ),
        "P0130" to DtcEntry(
            "Falha no Circuito da Sonda Lambda (B1S1)",
            "Leitura irregular no sensor de oxigênio pré-catalisador (Banco 1).",
            "Sonda lambda envelhecida, contaminação por combustível ruim ou chicote."
        ),
        "P0133" to DtcEntry(
            "Resposta Lenta da Sonda Lambda (B1S1)",
            "Sonda pré-catalisador demorando a alternar entre mistura rica e pobre.",
            "Sonda lambda carbonizada, vazamento no escapamento ou baixa pressão de combustível."
        ),
        "P0171" to DtcEntry(
            "Sistema Muito Pobre (Banco 1)",
            "Correção de combustível (LTFT/STFT) no limite positivo por excesso de ar ou falta de combustível.",
            "Entrada de ar falso no coletor, baixa pressão na bomba de combustível ou bico injetor obstruído."
        ),
        "P0172" to DtcEntry(
            "Sistema Muito Rico (Banco 1)",
            "Excesso de combustível detectado pela sonda lambda na queima.",
            "Bico injetor gotejando, regulador de pressão travado, sensor MAF/MAP alterado ou etanol não reconhecido."
        ),
        "P0300" to DtcEntry(
            "Falha de Ignição Aleatória/Múltipla (Misfire)",
            "Combustão falhando em múltiplos cilindros de forma aleatória.",
            "Velas gastas, bobinas de ignição, combustível adulterado ou baixa compressão."
        ),
        "P0301" to DtcEntry(
            "Falha de Ignição no Cilindro 1",
            "Misfire detectado especificamente no cilindro 1.",
            "Vela de ignição, bobina individual, cabo ou bico injetor do cilindro 1."
        ),
        "P0302" to DtcEntry(
            "Falha de Ignição no Cilindro 2",
            "Misfire detectado especificamente no cilindro 2.",
            "Vela de ignição, bobina individual, cabo ou bico injetor do cilindro 2."
        ),
        "P0303" to DtcEntry(
            "Falha de Ignição no Cilindro 3",
            "Misfire detectado especificamente no cilindro 3.",
            "Vela de ignição, bobina individual, cabo ou bico injetor do cilindro 3."
        ),
        "P0304" to DtcEntry(
            "Falha de Ignição no Cilindro 4",
            "Misfire detectado especificamente no cilindro 4.",
            "Vela de ignição, bobina individual, cabo ou bico injetor do cilindro 4."
        ),
        "P0325" to DtcEntry(
            "Falha no Sensor de Detonação (Knock Sensor)",
            "ECU não recebe sinal do sensor de batida de pino.",
            "Sensor de detonação desconectado, torque incorreto ou chicote rompido."
        ),
        "P0335" to DtcEntry(
            "Falha no Sensor de Rotação (CKP)",
            "Ausência ou ruído no sinal do sensor de posição do virabrequim.",
            "Sensor CKP defeituoso, roda fônica danificada ou folga excessiva."
        ),
        "P0420" to DtcEntry(
            "Eficiência do Catalisador Abaixo do Limite",
            "Sonda pós-catalisador indica perda de capacidade de conversão de gases.",
            "Catalisador saturado/danificado, combustível de má qualidade ou vazamento no escape."
        ),
        "P0442" to DtcEntry(
            "Pequeno Vazamento no Sistema EVAP",
            "Vazamento de vapor de combustível detectado no cânister.",
            "Tampa do tanque mal fechada/vedação gasta ou mangueira do cânister ressecada."
        ),
        "P0455" to DtcEntry(
            "Grande Vazamento no Sistema EVAP",
            "Perda acentuada de pressão/vácuo no sistema de controle evaporativo.",
            "Tampa do tanque ausente/solta ou válvula de purga travada aberta."
        ),
        "P0500" to DtcEntry(
            "Falha no Sensor de Velocidade do Veículo (VSS)",
            "ECU não detecta sinal de velocidade com o veículo em movimento.",
            "Sensor VSS da transmissão ou módulo ABS com falha de comunicação."
        ),
        "P0562" to DtcEntry(
            "Tensão Baixa no Sistema Elétrico",
            "Tensão de alimentação da ECU abaixo de 11,0 V durante funcionamento.",
            "Bateria descarregada, alternador com baixa geração ou aterramento deficiente."
        ),
        "P0606" to DtcEntry(
            "Falha Interna no Processador da ECU",
            "Erro de autodiagnóstico na unidade de controle do motor.",
            "Instabilidade elétrica severa ou falha de hardware/software na ECU."
        ),
        "P0700" to DtcEntry(
            "Solicitação de Falha no Módulo de Transmissão (TCU)",
            "O módulo do câmbio automático solicitou o acendimento da luz de anomalia.",
            "Verificar códigos específicos armazenados na TCU (sensores de rotação/solenoides)."
        )
    )

    fun lookup(code: String, severity: DtcSeverity): DtcInfo {
        val normalized = code.trim().uppercase()
        val entry = entries[normalized]
        return if (entry != null) {
            DtcInfo(
                code = normalized,
                title = entry.title,
                description = entry.description,
                probableCause = entry.probableCause,
                severity = severity
            )
        } else {
            DtcInfo(
                code = normalized,
                title = "Código de Falha Genérico ($normalized)",
                description = "Código registrado pela ECU conforme padrão OBD2 SAE J2012.",
                probableCause = "Consulte o manual técnico do fabricante para diagnóstico detalhado do circuito.",
                severity = severity
            )
        }
    }
}

