# Arise — app de treino estilo Solo Leveling

App Android em Kotlin + Jetpack Compose. Treinar dá XP, sobe de nível e melhora os atributos
(Força, Energia, Agilidade, Vitalidade). Lê o Samsung Health e o Google pelo **Health Connect**.

## Como rodar

1. Instale o **Android Studio** (versão recente).
2. Abra a pasta `Sistema` em *File › Open*. Na primeira vez ele baixa o Gradle e as bibliotecas (alguns minutos).
   A primeira compilação também baixa o `three.min.js` (a biblioteca 3D) para `app/src/main/assets/corpo/`.
   Se a sua rede bloquear esse download, baixe o arquivo de https://cdn.jsdelivr.net/npm/three@0.147.0/build/three.min.js e coloque nessa pasta.
   - Se o Studio sugerir atualizar o Android Gradle Plugin ou alguma biblioteca, pode aceitar.
3. Ligue o celular com a **depuração USB** ativa (ou use um emulador com Android 14+).
4. Clique em ▶ *Run*.

Sem computador: o GitHub Actions compila a cada envio e publica o APK em *Releases* (veja `.github/workflows/gerar-apk.yml`).

## Samsung Health e Google

O Health Connect é a central de saúde do Android: Samsung Health, Google Fit, Fitbit, Strava e relógios
gravam nele, e o Sistema lê de lá. Uma integração cobre todos.

- **Android 14 ou maior:** o Health Connect já vem no sistema.
- **Android 13 ou menor:** instale o app *Health Connect* pela Play Store.
- **Samsung Health:** abra o Samsung Health › Configurações › Health Connect e ative a sincronização.

No app, aba **Status › Conectar Health Connect**. O que vira jogo:

| Dado | Recompensa |
|---|---|
| Corrida, caminhada, bike, natação, HIIT | XP + Energia, carga nas pernas |
| Musculação, calistenia | XP + Força |
| Yoga, alongamento, pilates | XP + Agilidade |
| 8.000 passos no dia | +30 XP + Energia |
| Noite de 7 h ou mais | +20 XP + Vitalidade |
| Dungeon concluída | é gravada como treino e aparece no Samsung Health / Google Fit |

Para testar sem relógio: no app Health Connect dá para inserir dados de exemplo, ou registre uma
caminhada no Samsung Health.

## Telas

- **Cadastro:** nome, idade, peso, altura, nível, objetivo, casa ou academia, aparelhos, dias por semana.
- **Status:** nível, rank, título, XP, atributos, dados de saúde e registro do Sistema.
- **Missão diária:** a do Jin-Woo (flexões, abdominais, agachamentos, corrida) ajustada ao seu nível. Perder um dia só zera a sequência.
- **Dungeons:** os treinos completos do plano, com cronômetro.
- **Corpo:** o modelo 3D com a carga de cada músculo, calculada pelo que você treinou e se recuperando com o tempo. Funciona offline: a biblioteca 3D (three.js) é baixada uma vez na primeira compilação e vai dentro do app.
- **Boss do mês:** teste de flexões, agachamentos e prancha. Vencer é o teste de promoção para subir de Rank.

## Planos passados pelo Claude

O app não tem IA própria: o Claude monta os planos.

1. **Dungeons › Enviar relatório ao Claude**: escreva como foi a semana e compartilhe com o app do Claude (ou salve o arquivo e anexe numa conversa).
2. O Claude responde com o plano em JSON.
3. Na resposta do Claude, toque em compartilhar e escolha **Sistema**. Ou copie e use **Dungeons › Colar plano**, ou salve o .json e use **Abrir arquivo**.
4. O app mostra uma prévia. Ao aceitar, o plano anterior fica guardado (dá para voltar).

O formato completo está em `docs/formato-plano-sistema.md`.

## Onde mexer

| Arquivo | O que tem |
|---|---|
| `data/Biblioteca.kt` | os exercícios: músculos, equipamento, impacto |
| `data/GeradorPlano.kt` | o plano automático inicial (por regras) |
| `data/Arquivos.kt` | leitura do plano do Claude e geração do relatório |
| `data/Jogo.kt` | XP por nível, ranks, títulos, cálculo da carga muscular |
| `saude/SaudeManager.kt` | leitura e gravação no Health Connect |
| `AppViewModel.kt` | regras do jogo e conversão dos dados de saúde em XP |
| `assets/corpo/` | a página do corpo 3D e o modelo |

## Ainda não tem

- **Guilda e ranking com amigos:** precisa de servidor e login (ex.: Firebase).
- **Notificação diária** da missão e **animações** do personagem (precisa do modelo com esqueleto).
- **Publicar na Play Store:** apps que usam o Health Connect passam por uma revisão do Google, com política de privacidade.

O plano de treino é uma sugestão automática e não substitui orientação de um profissional de educação física ou médico.
