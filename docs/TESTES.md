# Roteiro de testes

Faça na ordem. Se um passo falhar, pare e me envie o que o passo pede.

## 1. Compilar
1. Envie o conteúdo do zip para um repositório no GitHub, **incluindo a pasta `.github`** (ela pode ficar escondida no Windows).
2. Aba **Actions**, espere o `build` terminar.
3. Falhou: abra o passo vermelho, copie as primeiras linhas com `error` e me envie.
4. Passou: baixe `fps-legacy` no fim da página. Use o `.jar` sem `-sources` no nome.

## 2. Abrir o jogo
Precisa de Fabric Loader e Fabric API para 1.21.11. Coloque o `.jar` em `mods`.
Se fechar sozinho, me envie `logs/latest.log`.

## 3. Conferir se o mod age (mundo local, criativo, cópia ou mundo novo)
1. Ande perto de mobs, baús, placas e água por 2 minutos.
2. `/fpslegacy perfil performance`
3. `/fpslegacy painel`
4. `/fpslegacy relatorio` e me envie o arquivo `config/fpslegacy-relatorio.txt`.

## 4. Conferir o visual
Anote o que acontecer de estranho:
- Mob, item, baú ou placa sumindo à vista (olhe por cantos, frestas, portas e escadas).
- Água, lava ou fogo parados ou piscando (no `performance` é normal ficarem mais lentos).

## 5. Resolução menor
1. Em Opções > Vídeo, ponha "Resolução do mundo" em 75% (ou `/fpslegacy resolucao 75`): o mundo fica borrado e o HUD nítido.
2. Segure um item, entre na água, olhe para um bloco (contorno) e abra o inventário.
3. Redimensione a janela e aperte F11.
4. Ligue "Resolução automática" (meta 30) e jogue num lugar pesado e num leve: veja se muda sem engasgar nem ficar piscando.
5. Tela preta ou errada: `/fpslegacy resolucao 100` e me envie o `latest.log`.

## 6. Medir
Em Opções > Vídeo, desligue o VSync e ponha o FPS máximo em Ilimitado. Feche outros programas. Mesmo lugar, mesma direção, sem mexer no mouse. Cada comparação leva cerca de 7 minutos.

| Teste | Antes de comparar |
|---|---|
| A | `perfil performance`, `resolucao 100` |
| B | `perfil performance`, `resolucao 75` |
| C | `perfil performance`, `resolucao 50` |

Em cada um: `/fpslegacy comparar 60`, depois `/fpslegacy relatorio`, e copie o relatório com outro nome (`A.txt`, `B.txt`, `C.txt`), porque o próximo grava por cima.
Me envie os três e o `config/fpslegacy-benchmark.csv`.

## O que cada número de CPU quer dizer
- **principal**: o jogo preparando o quadro.
- **servidor**: o mundo local (mobs, redstone, física).
- **chunks e tarefas**: montagem do terreno e outros trabalhos de fundo.
- **fora do Java**: quase sempre o llvmpipe desenhando, junto com a limpeza de memória.

Com eles dá para decidir o que otimizar depois, em vez de adivinhar.
