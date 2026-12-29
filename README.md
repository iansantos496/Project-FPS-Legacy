# Project FPS Legacy 0.13.0

Mod Fabric (só cliente) para Minecraft **1.21.11**, pensado para um PC em que os gráficos são desenhados pelo processador (Mesa llvmpipe).

**Estado: não compilado com o Minecraft e não testado no jogo. Nenhum ganho de FPS foi medido.**

## Compilar no GitHub
1. Envie o conteúdo deste zip para a raiz do repositório, incluindo a pasta oculta `.github`.
2. Aba **Actions**, workflow **build**.
3. Baixe o artefato **fps-legacy**; o `.jar` está dentro (use o que não termina em `-sources`).

Se o build falhar, copie o trecho do log que começa em `error:` ou `What went wrong`.

## Instalar
Fabric Loader + Fabric API (1.21.11) e o `.jar` na pasta `mods`.

## Comandos
Todos começam com `/fpslegacy`.

| Comando | Faz |
|---|---|
| `status` | Perfil, ajustes e quais partes do mod foram realmente alcançadas |
| `painel` | Liga/desliga o painel: FPS, tempo de quadro, memória, travadas e custo de cada parte |
| `perfil <nome>` | `vanilla_preserved`, `balanced`, `performance`, `custom` |
| `resolucao <25-100>` | Desenha o mundo em resolução menor e amplia; `100` = normal (padrão). Vale em qualquer perfil |
| `ajuste <nome> <valor>` | Muda um item do perfil `custom` |
| `comparar <10-300>` | Mede sozinho sem e com as otimizações (3 vezes cada) e diz se houve diferença |
| `benchmark <10-600>` | Mede uma vez com os ajustes atuais |
| `parar` | Cancela a medição |
| `relatorio` | Mede 5 s e grava `config/fpslegacy-relatorio.txt` |
| `travadas` | Quantas travadas houve e o que aconteceu junto com elas; `travadas zerar` recomeça |

Ajustes: `entidades`, `blocos`, `itens_longe`, `estabilizador`, `animacoes_lentas` (`true`/`false`); `particulas`, `construtores` (número, `0` = sem limite).

## Resolução menor
Em **Opções > Vídeo**, o primeiro controle é "Resolução do mundo". Também dá por comando.

Logo abaixo ficam **Resolução automática** (desligada por padrão) e **Meta de FPS** (20 a 60, padrão 30). Com ela ligada, o mundo vai para 75% ou 50% do controle de cima quando o FPS fica abaixo da meta por alguns segundos, e volta quando há folga. Ela reage, não prevê: travadas curtas não são evitadas. Se uma baixa não render pelo menos 8% de FPS, ela é desfeita e só tenta de novo depois de um tempo.

Comece com `/fpslegacy resolucao 75`; se quiser mais, `50`. O HUD e os menus continuam nítidos, o mundo fica borrado. Desligada (100%) por padrão. Entra no `comparar`. Com Iris instalado, não age. Se der erro, ela se desliga até reiniciar. Contorno de entidades brilhando pode sair diferente.

Para testar, siga [docs/TESTES.md](docs/TESTES.md). O painel mostra também para onde vai o processador.

## Perfis
| | Vanilla Preserved | Balanced (padrão) | Performance |
|---|---|---|---|
| Não desenhar entidades atrás de blocos | sim | sim | sim |
| Não desenhar baús, placas etc. atrás de blocos | sim | sim | sim |
| Partículas novas por tick | sem limite | 500 | 150 |
| Estabilizador (reduz o limite de partículas nos picos) | não | sim | sim |
| Chunks construídos ao mesmo tempo | padrão do jogo | até 2 | 1 |
| Ocultar itens a mais de 48 blocos e orbes a mais de 32 | não | não | sim |
| Todas as texturas animadas (água, lava, fogo, portal etc.) na metade da velocidade | não | não | sim |

- Menos chunks ao mesmo tempo deixa mais processador para desenhar, mas o terreno aparece mais devagar. Só vale depois de reiniciar o jogo.
- `custom` vem **tudo desligado**. Os ajustes ficam em `config/fpslegacy.json`.
- Jogadores, phantoms e entidades com nome ou brilhando nunca são ocultados.

## O que verificar no primeiro teste
1. O jogo abre. Se fechar, envie o `latest.log`.
2. Depois de andar num mundo com mobs, baús e água, `/fpslegacy status` mostra `[ok]`. "Leitura" e "gravação" aparecem como "não chamado" em servidores; o limite de construtores, no `vanilla_preserved` e no `custom` padrão. Isso é normal.
3. Nada some indevidamente: mobs, itens e baús vistos por frestas e cantos.
4. No `performance`, a água anima mais devagar, sem piscar nem ficar parada.

## Como medir
1. Entre num lugar com movimento (mobs, água, baús) e jogue 1 minuto para aquecer.
2. Escolha o perfil, fique parado e rode `/fpslegacy comparar 60` (cerca de 7 min).
3. O resultado aparece no chat. "Dentro da variação" quer dizer que não dá para afirmar ganho.

A comparação mantém o mod instalado nos dois lados e liga/desliga só as otimizações. O limite de construtores de chunk fica fora: para medi-lo, rode `benchmark` com valores diferentes, reiniciando o jogo entre eles. As linhas ficam em `config/fpslegacy-benchmark.csv`.

Os tempos do servidor e de disco só existem em mundos locais. As travadas mostram coincidência no tempo, não prova de causa.

## Em servidores
O mod só muda o que o seu cliente desenha, mas cada servidor tem suas regras sobre mods. Confira antes de usar.

## Ajustes do próprio jogo que vale testar
Como o processador desenha cada pixel: janela menor, distância de renderização menor, nuvens desligadas e sombras de entidades desligadas. Meça antes e depois.
