# Registro de decisões

| # | Decisão | Motivo |
|---|---|---|
| D1 | Manter Minecraft 1.21.11 | Roda no PC com Mesa llvmpipe (confirmado pelo F3). |
| D2 | Mod só de cliente | O servidor integrado roda dentro do cliente. |
| D3 | Mixins com `require = 0` e registro do que foi chamado | Um alvo renomeado desliga a função em vez de derrubar o jogo. Não cobre assinatura errada. |
| D4 | Nenhuma thread própria | llvmpipe, jogo e construtores já disputam 4 threads. A única tarefa em segundo plano grava o CSV. |
| D5 | Visibilidade na thread de renderização, com orçamento | Ler o mundo de outra thread não é seguro. |
| D6 | Config inválida só é sobrescrita depois de copiada para `.invalido` | Não perder o que o usuário escreveu. |
| D7 | Versões do template oficial do Fabric (1.21.11); CI com Java 25, bytecode Java 21 | Combinação publicada pelo Fabric. |
| D8 | Depender do Fabric API | Eventos e comandos sem Mixins extras. |
| D9 | Lista fechada de block entities que podem ser ocultadas | Sinalizadores e portais são vistos de longe. |
| D10 | Não alterar salvamento, IA, física nem resolução de texturas | Risco ou perda de fidelidade sem benefício medido. |
| D11 | Mixins de medição e de animação em grupo opcional | São os menos essenciais; um alvo errado não deve impedir o jogo de abrir. |
| D12 | Comparação liga e desliga as otimizações com o jogo aberto, em ordem alternada | Menos trabalho para medir e menos efeito de mudanças ao longo do tempo. |
| D13 | Estabilizador reage a picos em relação ao ritmo recente, não a um FPS fixo | Num PC sempre lento, um alvo fixo cortaria partículas o tempo todo. |
| D14 | Alvos dos Mixins conferidos com os dados do Parchment 1.21.11 e com o código do Sodium e do Fabric API | Não dá para compilar contra o Minecraft neste ambiente; isso reduz o risco, mas não substitui a compilação. |
| D15 | Resolução menor: trocar a tela principal só durante o desenho do mundo e ampliar com o blit do próprio jogo; fora dos perfis e desligada por padrão | Muda a imagem, então só liga se o usuário pedir. Técnica conferida no mod RenderScale (MIT); o código aqui é próprio. |
| D16 | Resolução automática em degraus (100/75/50% do escolhido): baixa após uma janela de 2 s, sobe após cinco; espera dobra se cair logo depois de subir; desligada por padrão | Evitar ficar alternando. Lógica sem Minecraft em AutoScale. |
| D17 | Desfazer a baixa que não render 8% de FPS; com VSync, a folga para subir é medida contra a taxa da tela | Não borrar à toa e não ficar preso em resolução baixa. |
