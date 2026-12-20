package com.example.data

import com.example.R

data class MovieSceneBeat(
    val sceneTag: String,
    val speaker: String,
    val role: String,
    val emotion: String,
    val text: String,
    val backdropRes: Int,
    val portraitRes: Int?,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val isTitleCard: Boolean = false,
    val titleCardHeading: String = "",
    val titleCardSub: String = ""
)

object StoryMovieScript {
    const val MOVIE_TITLE = "APEX 3D: LENDA DO ASFALTO"
    const val MOVIE_SUBTITLE = "Um filme em 3 atos • Início, Meio e Fim"

    val cast: List<StoryCharacter> = listOf(
        StoryCharacter(
            id = "lia",
            name = "Lia Mendes",
            role = "Engenheira-Chefe & Amiga",
            carLabel = "Oficina do Porto",
            bio = "Cresceu ajustando turbos com seu irmão. Acredita em você quando ninguém mais apostava na sua volta às ruas.",
            quote = "A pista nunca esquece quem corre com o coração.",
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.0f, accentG = 0.90f, accentB = 1.0f,
            arcLabel = "ATO I • II • III"
        ),
        StoryCharacter(
            id = "vega",
            name = "Vega",
            role = "Rival das Docas",
            carLabel = "Silvia S15 Spec-R",
            bio = "Piloto de reflexos rápidos que domina as curvas molhadas do Porto e desconfia de todo recém-chegado.",
            quote = "Reputação aqui não se compra, se conquista no limite.",
            portraitRes = R.drawable.img_char_kai,
            accentR = 1.0f, accentG = 0.45f, accentB = 0.14f,
            arcLabel = "ATO I"
        ),
        StoryCharacter(
            id = "kaito",
            name = "Kaito",
            role = "Mestre do Touge",
            carLabel = "RX-7 Spirit R",
            bio = "Lenda das curvas entre cerejeiras. Para ele, a derrapagem perfeita diz mais que qualquer cronômetro.",
            quote = "Velocidade sem estilo é só pressa.",
            portraitRes = R.drawable.img_char_soren,
            accentR = 1.0f, accentG = 0.34f, accentB = 0.72f,
            arcLabel = "ATO I"
        ),
        StoryCharacter(
            id = "bruno",
            name = "Bruno",
            role = "Chefe do Porto",
            carLabel = "Charger R/T 70",
            bio = "Guardião do passe para a Metrópole. Correu contra seu irmão anos atrás e respeita coragem acima de tudo.",
            quote = "Ninguém sai das Docas sem encarar meu V8.",
            portraitRes = R.drawable.img_char_kai,
            accentR = 1.0f, accentG = 0.24f, accentB = 0.24f,
            arcLabel = "ATO I"
        ),
        StoryCharacter(
            id = "nadia",
            name = "Nadia",
            role = "Hacker da Equipe",
            carLabel = "Neon EV-X",
            bio = "Infiltrada nas câmeras e nos radares da Metrópole. É ela quem descobre os arquivos ocultos do Sindicato.",
            quote = "Eu apago seus rastros. Você só precisa não tirar o pé.",
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.78f, accentG = 0.32f, accentB = 1.0f,
            arcLabel = "ATO II"
        ),
        StoryCharacter(
            id = "soren",
            name = "Soren",
            role = "Líder da Noite",
            carLabel = "Skyline R34 GT-R",
            bio = "Enigmático comandante do asfalto noturno. Conhece o verdadeiro motivo pelo qual a Cidadela foi trancada.",
            quote = "A verdade é mais perigosa que qualquer curva na chuva.",
            portraitRes = R.drawable.img_char_soren,
            accentR = 0.18f, accentG = 0.64f, accentB = 1.0f,
            arcLabel = "ATO II"
        ),
        StoryCharacter(
            id = "dante",
            name = "Dante",
            role = "Vice-Líder Apex",
            carLabel = "Toro SVJ V12",
            bio = "Frio, ambicioso e impecável nas retas do Circuito Neon. É o último obstáculo antes do confronto final.",
            quote = "O trono não cabe dois nomes.",
            portraitRes = R.drawable.img_char_kai,
            accentR = 1.0f, accentG = 0.22f, accentB = 0.70f,
            arcLabel = "ATO III"
        ),
        StoryCharacter(
            id = "marcus",
            name = "Marcus Apex",
            role = "Lenda Suprema",
            carLabel = "F1 Silver Arrow",
            bio = "Invicto há dez anos na Cidadela. Fechou a cidade livre esperando um piloto capaz de herdar seu legado.",
            quote = "Mostre que a nova geração merece as chaves desta cidade.",
            portraitRes = R.drawable.img_char_marcus,
            accentR = 1.0f, accentG = 0.86f, accentB = 0.22f,
            arcLabel = "ATO III • FINAL"
        )
    )

    val prologueScenes: List<MovieSceneBeat> = listOf(
        MovieSceneBeat(
            sceneTag = "PRÓLOGO • CENA 1",
            speaker = "NARRADOR",
            role = "Abertura",
            emotion = "Épico",
            text = "Há cinco anos, os portões da Cidadela Apex foram fechados após uma corrida final que desapareceu dos arquivos da cidade.",
            backdropRes = R.drawable.img_story_poster,
            portraitRes = null,
            accentR = 1.0f, accentG = 0.78f, accentB = 0.24f,
            isTitleCard = true,
            titleCardHeading = "APEX 3D: LENDA DO ASFALTO",
            titleCardSub = "INÍCIO • ATO I — O RETORNO ÀS DOCAS"
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. COSTA SOLAR — 05:42]",
            speaker = "NARRADOR",
            role = "Narração",
            emotion = "Misterioso",
            text = "Sob as luzes frias do amanhecer, apenas um nome ainda ecoava nos rádios do Porto: a lenda de Marcus Apex — e o piloto que desapareceu tentando vencê-lo.",
            backdropRes = R.drawable.img_story_poster,
            portraitRes = null,
            accentR = 0.0f, accentG = 0.88f, accentB = 1.0f
        ),
        MovieSceneBeat(
            sceneTag = "[INT. GARAGEM DO PORTO — 21:15]",
            speaker = "Lia Mendes",
            role = "Engenheira-Chefe",
            emotion = "Determinada",
            text = "Você finalmente voltou... Passei o último ano inteiro reconstruindo o carro do seu irmão. Cada parafuso, cada mapa de nitro. Ele está pronto.",
            backdropRes = R.drawable.img_track_distrito_porto,
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.0f, accentG = 0.90f, accentB = 1.0f
        ),
        MovieSceneBeat(
            sceneTag = "[INT. GARAGEM DO PORTO — 21:16]",
            speaker = "Lia Mendes",
            role = "Engenheira-Chefe",
            emotion = "Confiante",
            text = "O Sindicato controla as ruas da Metrópole e trancou a cidade aberta. Para reabrir tudo, precisamos vencer os chefes do Porto, da Noite e da Cidadela.",
            backdropRes = R.drawable.img_track_distrito_porto,
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.0f, accentG = 0.90f, accentB = 1.0f
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. DOCAS DO PORTO — 22:00]",
            speaker = "Vega",
            role = "Rival das Docas",
            emotion = "Desafiador",
            text = "Olha só quem apareceu com cheiro de tinta fresca. Se quer passar daqui, vai ter que engolir poeira na primeira curva!",
            backdropRes = R.drawable.img_track_distrito_porto,
            portraitRes = R.drawable.img_char_kai,
            accentR = 1.0f, accentG = 0.45f, accentB = 0.14f
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. LINHA DE LARGADA — AGORA]",
            speaker = "Lia Mendes",
            role = "No Rádio",
            emotion = "Vibrante",
            text = "Respira fundo. Luz verde em segundos. Hoje a sua história começa — e a cidade inteira vai ouvir seu motor!",
            backdropRes = R.drawable.img_story_poster,
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.0f, accentG = 0.94f, accentB = 0.56f
        )
    )

    val epilogueScenes: List<MovieSceneBeat> = listOf(
        MovieSceneBeat(
            sceneTag = "EPÍLOGO • O FIM DO FILME",
            speaker = "NARRADOR",
            role = "Conclusão",
            emotion = "Emocionante",
            text = "Quando a bandeira quadriculada cortou o céu dourado da Cidadela, o silêncio durou um segundo — antes que milhares de vozes rugissem o seu nome.",
            backdropRes = R.drawable.img_track_cidadela_apex,
            portraitRes = null,
            accentR = 1.0f, accentG = 0.86f, accentB = 0.22f,
            isTitleCard = true,
            titleCardHeading = "A NOVA LENDA",
            titleCardSub = "FINAL DO FILME • ATO III ENCERRADO"
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. PÓDIO DA CIDADELA — PÔR DO SOL]",
            speaker = "Marcus Apex",
            role = "Lenda Suprema",
            emotion = "Honrado",
            text = "Há cinco anos eu fechei os portões esperando alguém que corresse com honra, não apenas por dinheiro. Seu irmão teria muito orgulho de você.",
            backdropRes = R.drawable.img_track_cidadela_apex,
            portraitRes = R.drawable.img_char_marcus,
            accentR = 1.0f, accentG = 0.86f, accentB = 0.22f
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. PÓDIO DA CIDADELA — PÔR DO SOL]",
            speaker = "Soren",
            role = "Líder da Noite",
            emotion = "Respeitoso",
            text = "O Sindicato acabou hoje. Os bloqueios nas pontes foram retirados. Do Porto à Cidadela, o asfalto voltou a ser livre.",
            backdropRes = R.drawable.img_track_noite_metropole,
            portraitRes = R.drawable.img_char_soren,
            accentR = 0.18f, accentG = 0.64f, accentB = 1.0f
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. MIRANTE DA METRÓPOLE — ANOITECER]",
            speaker = "Lia Mendes",
            role = "Engenheira-Chefe",
            emotion = "Triunfante",
            text = "Olha lá embaixo... todas as luzes acesas só pra gente! A Metrópole inteira e as 3 pistas secretas agora são suas no Modo Livre!",
            backdropRes = R.drawable.img_map_cidade_livre,
            portraitRes = R.drawable.img_char_lia,
            accentR = 0.0f, accentG = 0.94f, accentB = 0.52f
        ),
        MovieSceneBeat(
            sceneTag = "[EXT. AVENIDA CENTRAL — HORIZONTE]",
            speaker = "NARRADOR",
            role = "Epílogo",
            emotion = "Inspirador",
            text = "Algumas corridas terminam na linha de chegada. As maiores começam quando o mapa inteiro se abre à sua frente.",
            backdropRes = R.drawable.img_story_poster,
            portraitRes = null,
            accentR = 0.0f, accentG = 0.88f, accentB = 1.0f,
            isTitleCard = true,
            titleCardHeading = "FIM",
            titleCardSub = "MODO LIVRE DESBLOQUEADO • Obrigado por jogar!"
        )
    )

    val endCredits: List<Pair<String, String>> = listOf(
        "FILME INTERATIVO" to "APEX 3D: LENDA DO ASFALTO",
        "ELENCO PRINCIPAL" to "Lia Mendes • Marcus Apex • Soren • Nadia",
        "RIVAIS DO ASFALTO" to "Vega • Kaito • Bruno • Ramiro • Helena • Dante",
        "ROTEIRO & ATOS" to "Ato I: Porto • Ato II: Metrópole • Ato III: Cidadela",
        "MODELOS 3D REALISTAS" to "CC BY 4.0 (Sketchfab) & Three.js",
        "TRILHA & EFEITOS" to "Apex Sound Engine",
        "MODO DESBLOQUEADO" to "Cidade Livre + 3 Pistas Secretas",
        "VOCÊ" to "Piloto Lendário"
    )

    private fun portraitForSpeaker(speaker: String): Int? {
        val s = speaker.lowercase()
        return when {
            s.contains("lia") || s.contains("nadia") || s.contains("helena") -> R.drawable.img_char_lia
            s.contains("marcus") -> R.drawable.img_char_marcus
            s.contains("soren") || s.contains("kaito") -> R.drawable.img_char_soren
            s.contains("narrador") -> null
            else -> R.drawable.img_char_kai
        }
    }

    fun chapterIntroScenes(chapter: StoryChapter): List<MovieSceneBeat> {
        val track = GameCatalog.trackById(chapter.trackId)
        val banner = track.bannerRes
        val actPhase = when (chapter.act) {
            1 -> "INÍCIO"
            2 -> "MEIO • VIRADA"
            else -> "FIM • CLÍMAX"
        }
        val titleBeat = MovieSceneBeat(
            sceneTag = "CAPÍTULO ${chapter.order} • $actPhase",
            speaker = "NARRADOR",
            role = chapter.actTitle,
            emotion = "Cinematográfico",
            text = "Rival principal: ${chapter.rivalName} (${chapter.rivalCarLabel}). Meta: ${chapter.objectiveLabel}.",
            backdropRes = banner,
            portraitRes = null,
            accentR = 1.0f, accentG = 0.78f, accentB = 0.24f,
            isTitleCard = true,
            titleCardHeading = chapter.title.uppercase(),
            titleCardSub = "${chapter.actTitle} • ${track.name}"
        )

        val extraBeats: List<MovieSceneBeat> = when (chapter.id) {
            "ch_1_1" -> listOf(
                MovieSceneBeat("[EXT. DOCAS DO PORTO — 22:08]", "Lia Mendes", "Engenheira-Chefe", "Incentivando", "É sua primeira noite oficial. Mantém a cabeça fria no piso úmido e prova que o seu carro voltou para ficar.", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f),
                MovieSceneBeat("[EXT. GRID DAS DOCAS — 22:09]", "Vega", "Rival das Docas", "Provocando", "Mais um novato querendo o trono? Segura essas curvas se conseguir! Hoje o Porto é meu.", banner, R.drawable.img_char_kai, 1.0f, 0.45f, 0.14f),
                MovieSceneBeat("[INT. COCKPIT — LARGADA]", "Lia Mendes", "No Rádio", "Focada", "Garante o pódio, fica entre os três primeiros e o seu nome entra no radar da cidade inteira!", banner, R.drawable.img_char_lia, 0.0f, 0.94f, 0.56f)
            )
            "ch_1_2" -> listOf(
                MovieSceneBeat("[EXT. SERRA DAS CEREJEIRAS — 06:10]", "Lia Mendes", "No Rádio", "Animada", "Os rádios não param de falar de você. Agora o Mestre do Touge pediu uma prova de controle nas pétalas.", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f),
                MovieSceneBeat("[EXT. CURVA DE PEDRA — 06:12]", "Kaito", "Mestre do Touge", "Sereno", "Velocidade sem estilo não vale nada na serra. Joga a traseira, domina o drift e me mostra respeito pela pista.", banner, R.drawable.img_char_soren, 1.0f, 0.34f, 0.72f),
                MovieSceneBeat("[INT. COCKPIT — SERRA]", "Kaito", "Mestre do Touge", "Desafiador", "Quatrocentos pontos de fumaça limpa. Se conseguir, abro o caminho até o Chefe das Docas.", banner, R.drawable.img_char_soren, 1.0f, 0.34f, 0.72f)
            )
            "ch_1_3" -> listOf(
                MovieSceneBeat("[EXT. TERMINAL DE CARGAS — 23:40]", "Bruno", "Chefe do Porto", "Sério", "Eu conheci seu irmão. Ele era bom demais pra desistir... mas hoje o passe para a Metrópole ainda está no meu bolso.", banner, R.drawable.img_char_kai, 1.0f, 0.24f, 0.24f),
                MovieSceneBeat("[EXT. LINHA DE LARGADA — 23:42]", "Lia Mendes", "No Rádio", "Tensa", "É duelo direto pelo passe da Metrópole! Segura firme na saída dos contêineres e usa o nitro na reta final.", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f),
                MovieSceneBeat("[INT. CHARGER R/T — 23:43]", "Bruno", "Chefe do Porto", "Determinado", "Chega de conversa. Chega em primeiro ou volta pra casa!", banner, R.drawable.img_char_kai, 1.0f, 0.24f, 0.24f)
            )
            "ch_2_1" -> listOf(
                MovieSceneBeat("[EXT. VIADUTO CENTRAL — 01:05]", "NARRADOR", "Virada • Ato II", "Sombrio", "Você entrou na Metrópole — mas algo mudou. Os refletores do Sindicato vigiam cada esquina molhada pela chuva.", banner, null, 0.78f, 0.30f, 1.0f),
                MovieSceneBeat("[INT. VAN DE COMANDO — 01:06]", "Nadia", "Hacker da Equipe", "Alerta", "Entrei no sistema da cidade. Eles trancaram a Cidadela e o mapa livre por ordem direta de alguém lá em cima.", banner, R.drawable.img_char_lia, 0.78f, 0.30f, 1.0f),
                MovieSceneBeat("[EXT. AVENIDA NEON — 01:08]", "Nadia", "No Rádio", "Urgente", "Asfalto liso e câmeras ligadas! Fica no Top 3 enquanto eu apago o sinal do seu carro.", banner, R.drawable.img_char_lia, 0.78f, 0.30f, 1.0f)
            )
            "ch_2_2" -> listOf(
                MovieSceneBeat("[EXT. DUNAS DE FOGO — 16:40]", "Lia Mendes", "No Rádio", "Alarmada", "O Sindicato bloqueou o túnel da cidade! Só resta atravessar o deserto antes que fechem a janela da semifinal.", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f),
                MovieSceneBeat("[EXT. TRILHA DE AREIA — 16:41]", "Ramiro", "Caçador das Dunas", "Agressivo", "Ninguém cruza minhas dunas correndo contra o relógio. Segura o volante na poeira!", banner, R.drawable.img_char_kai, 1.0f, 0.60f, 0.12f),
                MovieSceneBeat("[INT. COCKPIT — DESERTO]", "Lia Mendes", "No Rádio", "Firme", "Noventa e cinco segundos ou menos. Acelera fundo!", banner, R.drawable.img_char_lia, 0.0f, 0.94f, 0.56f)
            )
            "ch_2_3" -> listOf(
                MovieSceneBeat("[EXT. VIADUTO DA CHUVA — 02:30]", "Soren", "Líder da Noite", "Enigmático", "Você acha que Marcus Apex é seu inimigo... mas nunca perguntou quem salvou a cidade do Sindicato há cinco anos.", banner, R.drawable.img_char_soren, 0.18f, 0.64f, 1.0f),
                MovieSceneBeat("[EXT. VIADUTO DA CHUVA — 02:31]", "Lia Mendes", "No Rádio", "Surpresa", "Espera... o quê? Soren está escondendo a gravação da corrida final!", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f),
                MovieSceneBeat("[EXT. GRID MOLHADO — 02:32]", "Soren", "Líder da Noite", "Frio", "Vença-me em primeiro na chuva e eu abro as portas da Cidadela para você descobrir a verdade.", banner, R.drawable.img_char_soren, 0.18f, 0.64f, 1.0f)
            )
            "ch_3_1" -> listOf(
                MovieSceneBeat("[EXT. SUBIDA DA CIDADELA — 17:10]", "NARRADOR", "Clímax • Ato III", "Solene", "O sol começa a se pôr sobre os viadutos dourados. Os portões da Cidadela Apex se abrem pela primeira vez em cinco anos.", banner, null, 1.0f, 0.82f, 0.18f),
                MovieSceneBeat("[EXT. SERPENTINA DOURADA — 17:12]", "Helena", "Campeã Regional", "Exigente", "Aqui no alto não basta correr rápido. Quero precisão cirúrgica — setecentos pontos de drift perfeito!", banner, R.drawable.img_char_lia, 1.0f, 0.82f, 0.18f),
                MovieSceneBeat("[INT. COCKPIT — CIDADELA]", "Lia Mendes", "No Rádio", "Emocionada", "Falta muito pouco pra chegarmos em Marcus. Confia no carro!", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f)
            )
            "ch_3_2" -> listOf(
                MovieSceneBeat("[EXT. CIRCUITO NEON — 19:50]", "Dante", "Vice-Líder Apex", "Arrogante", "Marcus só aceita um desafiante no pôr do sol final. E essa vaga é minha, custe o que custar.", banner, R.drawable.img_char_kai, 1.0f, 0.22f, 0.70f),
                MovieSceneBeat("[INT. PIT LANE — 19:51]", "Soren", "Aliado", "Sério", "Ele vai fechar todas as linhas. Usa o drift pra sair mais forte das curvas internas.", banner, R.drawable.img_char_soren, 0.18f, 0.64f, 1.0f),
                MovieSceneBeat("[EXT. LARGADA NEON — 19:52]", "Lia Mendes", "No Rádio", "Vibrante", "Semifinal! Só a vitória em 1º lugar nos coloca diante da lenda!", banner, R.drawable.img_char_lia, 0.0f, 0.94f, 0.56f)
            )
            "ch_3_3" -> listOf(
                MovieSceneBeat("[EXT. TOPO DA CIDADELA — 18:18]", "Marcus Apex", "Lenda Suprema", "Épico", "Eu esperei cinco anos por este momento. Quando fechei a cidade, jurei que só devolveria as chaves para alguém digno.", banner, R.drawable.img_char_marcus, 1.0f, 0.86f, 0.22f),
                MovieSceneBeat("[EXT. TOPO DA CIDADELA — 18:19]", "Lia Mendes", "No Rádio", "Comovida", "Tudo o que passamos — as Docas, a chuva, o deserto — nos trouxe aqui. Vai lá e escreve o seu nome na história!", banner, R.drawable.img_char_lia, 0.0f, 0.94f, 0.52f),
                MovieSceneBeat("[EXT. RETA FINAL — 18:20]", "Marcus Apex", "Lenda Suprema", "Determinado", "Três voltas. Sem desculpas. Vença-me agora e toda a cidade será sua no Modo Livre!", banner, R.drawable.img_char_marcus, 1.0f, 0.86f, 0.22f)
            )
            else -> chapter.introLines.map { line ->
                MovieSceneBeat(
                    sceneTag = chapter.actTitle,
                    speaker = line.speaker,
                    role = line.role,
                    emotion = line.emotion,
                    text = line.text,
                    backdropRes = banner,
                    portraitRes = portraitForSpeaker(line.speaker),
                    accentR = line.accentR,
                    accentG = line.accentG,
                    accentB = line.accentB
                )
            }
        }
        return listOf(titleBeat) + extraBeats
    }

    fun chapterOutroScenes(chapter: StoryChapter): List<MovieSceneBeat> {
        if (chapter.id == "ch_3_3") return epilogueScenes
        val banner = GameCatalog.trackById(chapter.trackId).bannerRes
        val extra: List<MovieSceneBeat> = when (chapter.id) {
            "ch_1_1" -> listOf(
                MovieSceneBeat("[EXT. DOCAS DO PORTO — 22:18]", "Vega", "Rival das Docas", "Surpreso", "Ok... talvez você não seja um novato qualquer. Mas espera só conhecer o Kaito lá em cima na serra.", banner, R.drawable.img_char_kai, 1.0f, 0.45f, 0.14f),
                MovieSceneBeat("[INT. GARAGEM — 22:30]", "Lia Mendes", "Engenheira-Chefe", "Radiante", "Mandou bem demais! Seu nome já está circulando nos rádios da costa. O próximo desafio nos espera nas Cerejeiras!", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f)
            )
            "ch_1_2" -> listOf(
                MovieSceneBeat("[EXT. MIRANTE DAS CEREJEIRAS]", "Kaito", "Mestre do Touge", "Respeitoso", "Que controle limpo... Agora sim você conquistou o respeito do Porto. Vai encarar o Bruno.", banner, R.drawable.img_char_soren, 1.0f, 0.34f, 0.72f)
            )
            "ch_1_3" -> listOf(
                MovieSceneBeat("[EXT. PORTÃO DA METRÓPOLE — 23:55]", "Bruno", "Chefe do Porto", "Honrado", "Você tem o mesmo fogo do seu irmão. Toma a credencial da Noite na Metrópole — e cuidado com o Soren.", banner, R.drawable.img_char_kai, 1.0f, 0.24f, 0.24f),
                MovieSceneBeat("[ATO I CONCLUÍDO]", "NARRADOR", "Transição", "Épico", "Com o Porto aos seus pés, a viagem segue para o coração sombrio da Metrópole.", R.drawable.img_track_noite_metropole, null, 0.78f, 0.30f, 1.0f, isTitleCard = true, titleCardHeading = "ATO II DESBLOQUEADO", titleCardSub = "MEIO • SOMBRAS DA METRÓPOLE")
            )
            "ch_2_1" -> listOf(
                MovieSceneBeat("[INT. VAN DE COMANDO — 01:18]", "Nadia", "Hacker da Equipe", "Aliviada", "Radares apagados e você passou limpo! Encontrei uma rota pelo deserto para furar o bloqueio do Sindicato.", banner, R.drawable.img_char_lia, 0.78f, 0.30f, 1.0f)
            )
            "ch_2_2" -> listOf(
                MovieSceneBeat("[EXT. OÁSIS DOURADO — 16:52]", "Lia Mendes", "No Rádio", "Eufórica", "Tempo surreal! Conseguimos entrar na janela da corrida noturna contra o Soren!", banner, R.drawable.img_char_lia, 0.0f, 0.90f, 1.0f)
            )
            "ch_2_3" -> listOf(
                MovieSceneBeat("[EXT. VIADUTO DA CHUVA — 02:45]", "Soren", "Líder da Noite", "Impressionado", "Aqui está a gravação. Marcus protegeu a cidade do Sindicato esperando um sucessor à altura. As luzes da Cidadela estão acesas para você.", banner, R.drawable.img_char_soren, 0.18f, 0.64f, 1.0f),
                MovieSceneBeat("[ATO II CONCLUÍDO]", "NARRADOR", "Transição", "Épico", "O mistério foi revelado. Agora resta subir até o topo da Cidadela e enfrentar a Lenda Suprema.", R.drawable.img_track_cidadela_apex, null, 1.0f, 0.82f, 0.18f, isTitleCard = true, titleCardHeading = "ATO III DESBLOQUEADO", titleCardSub = "CLÍMAX • COROA DA CIDADELA")
            )
            "ch_3_1" -> listOf(
                MovieSceneBeat("[EXT. ALTO DA CIDADELA]", "Helena", "Campeã Regional", "Admirada", "Você domina o asfalto como poucos. Falta apenas a semifinal antes do duelo final.", banner, R.drawable.img_char_lia, 1.0f, 0.82f, 0.18f)
            )
            "ch_3_2" -> listOf(
                MovieSceneBeat("[EXT. CIRCUITO NEON — 20:05]", "Dante", "Vice-Líder Apex", "Rendido", "Nunca vi alguém fechar aquela última curva assim... O trono te espera no pôr do sol da Cidadela.", banner, R.drawable.img_char_kai, 1.0f, 0.22f, 0.70f)
            )
            else -> chapter.outroLines.map { line ->
                MovieSceneBeat(chapter.title, line.speaker, line.role, line.emotion, line.text, banner, portraitForSpeaker(line.speaker), line.accentR, line.accentG, line.accentB)
            }
        }
        return extra
    }
}
