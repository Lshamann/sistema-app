# Formato do plano do Sistema

O app **Arise** (treino estilo Solo Leveling, Android; o "Sistema" é o narrador dentro do jogo) não tem IA própria. Quem monta os planos é o Claude, neste projeto.

## Como funciona

1. No app, em **Dungeons › Enviar relatório ao Claude**, o jogador exporta um JSON `"formato": "sistema-relatorio"` e cola ou anexa aqui.
2. O Claude analisa e responde com um JSON `"formato": "sistema-plano"`.
3. O jogador importa em **Dungeons › Colar plano / Abrir arquivo**, ou compartilha a resposta do app do Claude direto para o Arise. O app mostra uma prévia, valida e guarda o plano anterior para poder voltar.

## O que vem no relatório

`perfil` (idade, peso, altura, IMC, nível, objetivo, local, equipamentos, dias por semana), `historicoPeso` (pesagens do app e do Health Connect), `comentarioDoJogador`, `jogador` (nível, rank, atributos, sequência), `missoesConcluidasUltimos30Dias`, `historico` (dungeons do app com as reps feitas em cada série, a carga usada e o alvo, ex.: "Flexão: 12, 11, 9 reps [alvo 4×12]"; treinos importados do Samsung Health/Google com minutos; nas dungeons, `desempenho` traz o valor de cada série por id de exercício), `bosses` (flexões máximas, agachamentos em 1 min, prancha), `cargaMuscularAtual` (% de fadiga estimada por músculo), `saude` (passos por dia, cardio na semana, sono), `planoAtual` e `exerciciosDaBiblioteca` (só os que o equipamento dele permite).

## Formato da resposta (versão 1)

```json
{
  "formato": "sistema-plano",
  "versao": 1,
  "autor": "Claude",
  "criadoEm": "2026-11-29",
  "validoAte": "2026-12-27",
  "notas": "Resumo do que mudou e por quê, em 2 ou 3 frases.",
  "missao": [
    { "exercicio": "flexao", "alvo": 30 },
    { "exercicio": "abdominal", "alvo": 30 },
    { "exercicio": "agachamento", "alvo": 40 },
    { "exercicio": "corrida", "alvo": 15 }
  ],
  "treinos": [
    {
      "nome": "Fortaleza de Pedra",
      "foco": "Peito, ombros e tríceps",
      "rank": "D",
      "dia": "Segunda",
      "notas": "Suba 2 kg no supino quando fizer todas as séries.",
      "itens": [
        { "exercicio": "supino", "series": 4, "alvo": 8, "carga": "40 kg", "descansoSeg": 120 },
        { "nome": "Crucifixo na máquina", "tipo": "forca", "musculos": { "Peitoral": 1, "Ombros": 0.3 },
          "unidade": "reps", "series": 3, "alvo": 12, "descansoSeg": 60, "dica": "Cotovelos levemente dobrados." }
      ]
    }
  ]
}
```

Regras que o app valida:

- Cada item tem `exercicio` (id da tabela abaixo) **ou** `nome`. Exercício fora da biblioteca precisa de `nome`, `tipo` (`forca`, `cardio`, `mobilidade`) e `musculos`, senão não aparece no mapa do corpo.
- `musculos`: só os 14 nomes abaixo, com peso de 0 a 1 (1 = principal).
- `unidade`: `reps`, `s` ou `min`. Para `min`, use `series: 1`.
- `series` de 1 a 10, `alvo` de 1 a 1000. Até 7 treinos, até 15 itens por treino, missão com 3 a 5 itens.
- `rank`: E, D, C, B, A ou S (só visual).
- `carga` é texto livre ("40 kg", "elástico forte", "RPE 8"). `descansoSeg` de 0 a 600: o app conta esse descanso após cada série.
- `intervalos` (opcional, para cardio em `min`, ex.: bicicleta): `{ "aquecimentoMin": 5, "forteSeg": 60, "leveSeg": 60, "vezes": 10, "desaquecimentoMin": 5 }`. O cronômetro da dungeon conduz as fases com bipe e vibração. Faça o `alvo` (min) bater com o total.
- `tutorial` (opcional): id da tabela de tutoriais abaixo. Exercícios da biblioteca já acham o tutorial pelo id; use o campo para exercícios personalizados (ex.: `"nome": "Remada invertida na mesa", "tutorial": "remada_invertida"`).
- Sem `missao`, o app mantém a missão atual.
- O app aceita a mensagem inteira: ele pega do primeiro `{` ao último `}`. Mande **um único** JSON por resposta.

## Músculos válidos

Peitoral, Ombros, Tríceps, Bíceps, Antebraços, Trapézio, Dorsais, Lombar, Abdômen, Glúteos, Quadríceps, Posteriores, Panturrilhas, Canelas

## Exercícios da biblioteca

| id | nome | tipo | unidade | equipamento (um deles) | músculos |
|---|---|---|---|---|---|
| `flexao` | Flexão | forca | reps | nenhum | Peitoral, Tríceps, Ombros, Abdômen |
| `flexao_diamante` | Flexão diamante | forca | reps | nenhum | Tríceps, Peitoral, Ombros |
| `flexao_pike` | Flexão pike | forca | reps | nenhum | Ombros, Tríceps, Trapézio |
| `mergulho_cadeira` | Mergulho na cadeira | forca | reps | nenhum | Tríceps, Peitoral, Ombros |
| `agachamento` | Agachamento livre | forca | reps | nenhum | Quadríceps, Glúteos, Posteriores, Lombar |
| `afundo` | Afundo | forca | reps | nenhum | Quadríceps, Glúteos, Posteriores |
| `ponte` | Ponte de glúteo | forca | reps | nenhum | Glúteos, Posteriores, Lombar |
| `panturrilha` | Elevação de panturrilha | forca | reps | nenhum | Panturrilhas |
| `prancha` | Prancha | forca | s | nenhum | Abdômen, Ombros, Lombar |
| `abdominal` | Abdominal | forca | reps | nenhum | Abdômen |
| `superman` | Superman | forca | reps | nenhum | Lombar, Glúteos, Trapézio |
| `burpee` | Burpee | cardio | reps | nenhum | Quadríceps, Peitoral, Ombros, Abdômen |
| `polichinelo` | Polichinelo | cardio | s | nenhum | Panturrilhas, Ombros |
| `corrida` | Corrida | cardio | min | nenhum | Quadríceps, Panturrilhas, Canelas, Posteriores |
| `caminhada` | Caminhada rápida | cardio | min | nenhum | Panturrilhas, Quadríceps, Canelas |
| `alongamento` | Alongamento completo | mobilidade | min | nenhum | — |
| `mobilidade_quadril` | Mobilidade de quadril | mobilidade | min | nenhum | Glúteos |
| `barra` | Barra fixa | forca | reps | barra fixa | Dorsais, Bíceps, Antebraços, Trapézio |
| `barra_supinada` | Barra supinada | forca | reps | barra fixa | Bíceps, Dorsais, Antebraços |
| `elevacao_pernas` | Elevação de pernas na barra | forca | reps | barra fixa | Abdômen, Antebraços |
| `rosca` | Rosca direta | forca | reps | halteres | Bíceps, Antebraços |
| `remada_halter` | Remada unilateral | forca | reps | halteres, kettlebell | Dorsais, Bíceps, Trapézio |
| `desenvolvimento_halter` | Desenvolvimento com halteres | forca | reps | halteres | Ombros, Tríceps, Trapézio |
| `stiff` | Stiff | forca | reps | halteres, kettlebell, barra e anilhas | Posteriores, Glúteos, Lombar |
| `encolhimento` | Encolhimento | forca | reps | halteres, barra e anilhas | Trapézio, Antebraços |
| `goblet` | Agachamento goblet | forca | reps | halteres, kettlebell | Quadríceps, Glúteos, Abdômen |
| `supino_halter` | Supino com halteres | forca | reps | halteres | Peitoral, Tríceps, Ombros |
| `swing` | Kettlebell swing | forca | reps | kettlebell | Glúteos, Posteriores, Lombar, Ombros |
| `remada_elastico` | Remada com elástico | forca | reps | elástico | Dorsais, Bíceps |
| `face_pull` | Face pull com elástico | forca | reps | elástico, polia | Trapézio, Ombros |
| `hand_grip` | Hand grip | forca | reps | hand grip | Antebraços |
| `hand_grip_isometrico` | Hand grip isométrico | forca | s | hand grip | Antebraços |
| `pular_corda` | Pular corda | cardio | s | corda | Panturrilhas, Ombros, Antebraços |
| `supino` | Supino reto | forca | reps | barra e anilhas | Peitoral, Tríceps, Ombros |
| `agachamento_barra` | Agachamento com barra | forca | reps | barra e anilhas | Quadríceps, Glúteos, Lombar, Posteriores |
| `terra` | Levantamento terra | forca | reps | barra e anilhas | Posteriores, Glúteos, Lombar, Trapézio, Antebraços, Dorsais |
| `remada_curvada` | Remada curvada | forca | reps | barra e anilhas | Dorsais, Trapézio, Bíceps, Lombar |
| `desenvolvimento_barra` | Desenvolvimento militar | forca | reps | barra e anilhas | Ombros, Tríceps |
| `leg_press` | Leg press | forca | reps | máquinas | Quadríceps, Glúteos |
| `mesa_flexora` | Mesa flexora | forca | reps | máquinas | Posteriores |
| `panturrilha_maquina` | Panturrilha na máquina | forca | reps | máquinas | Panturrilhas |
| `puxada` | Puxada na polia | forca | reps | polia | Dorsais, Bíceps |
| `triceps_polia` | Tríceps na polia | forca | reps | polia | Tríceps |
| `esteira` | Esteira | cardio | min | esteira | Quadríceps, Panturrilhas, Canelas |
| `bicicleta` | Bicicleta | cardio | min | bicicleta | Quadríceps, Panturrilhas, Glúteos |

## Tutoriais extras (para exercícios personalizados)

O app tem tutorial (passo a passo, e imagens quando indicado) para todos os exercícios da biblioteca e também para estes:

| tutorial | exercício | imagens |
|---|---|---|
| `flexao_inclinada` | Flexão inclinada | sim |
| `flexao_declinada` | Flexão declinada | sim |
| `agachamento_salto` | Agachamento com salto | sim |
| `agachamento_bulgaro` | Agachamento búlgaro | sim |
| `ponte_unilateral` | Ponte de glúteo unilateral | sim |
| `prancha_lateral` | Prancha lateral | sim |
| `abdominal_completo` | Abdominal completo | sim |
| `elevacao_pernas_deitado` | Elevação de pernas deitado | sim |
| `flutter` | Tesoura (flutter kick) | sim |
| `hollow` | Hollow hold | não |
| `ytw` | Y-T-W no chão | não |
| `escalador` | Escalador | sim |
| `remada_invertida` | Remada invertida na mesa | sim |
| `coice_gluteo` | Coice de glúteo | sim |
| `cadeirinha` | Cadeirinha na parede | não |
| `postura_crianca` | Postura da criança | sim |
| `alongamento_posterior` | Alongamento de posterior | sim |
| `alongamento_quadriceps` | Alongamento de quadríceps | sim |
| `gato` | Gato e vaca | sim |
| `hand_grip` | Hand grip | não |
| `hand_grip_isometrico` | Hand grip isométrico | não |

## Como montar um bom plano

- Respeite os dias por semana, o local e os equipamentos do perfil. Prefira ids de `exerciciosDaBiblioteca`.
- Leia `comentarioDoJogador` primeiro. Dor articular ou lesão: tire o exercício que agrava, reduza volume e recomende procurar um profissional; não prescreva reabilitação.
- Progressão: compare as reps feitas com o alvo no `historico` (o app já sugere +1 a 2 reps ou +5 s quando o alvo é batido em 2 sessões seguidas). Se ele completou todas as séries com folga, suba carga ou repetições aos poucos (cerca de 5 a 10%). Se abandonou dungeons ou a carga muscular está alta (acima de 70%) em vários músculos, reduza volume.
- IMC 30 ou mais, ou idade 55 ou mais: evite impacto (saltos, corrida); use caminhada, bicicleta, elíptico.
- Use o histórico do Samsung Health/Google para equilibrar cardio e força.
- A cada 4 a 6 semanas, uma semana mais leve (deload).
- Explique em `notas`, de forma curta, o que mudou e por quê. Na resposta, além do JSON, um resumo legível do plano.
- Os planos são sugestões e não substituem um profissional de educação física ou médico.
