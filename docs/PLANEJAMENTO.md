# Project FPS Legacy — Técnica

Alvo: i5-2500S (4 núcleos, 4 threads), Intel HD 2000, 8 GB DDR3, SSD, Windows 10, monitor 1440×900.

## 1. Ambiente real
O F3 mostrou `llvmpipe (LLVM 11.0, 256 bits)`, OpenGL 4.5, Mesa 21.0.3: **o processador desenha tudo**. A HD 2000 não participa. Consequências:

- O desenho disputa as 4 threads com o jogo, o servidor integrado e a construção de chunks.
- Cada pixel, vértice e partícula custa processador.
- Criar mais threads piora a disputa.

## 2. Arquitetura
```
dev.fpslegacy
├── config       perfis (Tuning) e arquivo
├── culling      teste de visibilidade, cache com orçamento, ligação com o jogo
├── particle     limite por tick e estabilizador
├── animation    relógio das animações
├── monitor      quadros, tempos, travadas, painel, benchmark e comparação
├── command      /fpslegacy
├── diagnostics  placa e pontos alcançados
├── mixin        6 Mixins principais
└── optionalmixin  3 Mixins em grupo opcional (required = false)
```

## 3. Pontos de extensão
| Mixin | Alvo | Uso |
|---|---|---|
| `EntityRendererMixin` | `shouldRender` | ocultar |
| `BlockEntityRenderDispatcherMixin` | `tryExtractRenderState` | ocultar |
| `ParticleEngineMixin` | `add` | limitar |
| `RenderBuffersMixin` | `SectionBufferBuilderPool.allocate` no construtor | limitar construtores de chunk |
| `SectionCompilerMixin` | `compile` | só medir |
| `RegionFileStorageMixin` | `read`, `write` | só medir (terreno, entidades e POI) |
| `AnimationStateMixin` (opcional) | `SpriteContents$AnimationState.tick`, `needsToDraw` | animar em ticks alternados |
| `LevelRendererTimingMixin` (opcional) | `extractVisibleEntities`, `extractVisibleBlockEntities` | só medir |
| `ParticleTimingMixin` (opcional) | `ParticleEngine.extract` | só medir |

Fabric API: fim do quadro, tick do cliente e do servidor, HUD e comandos.

Os nomes foram conferidos em código público do 1.21.11 (Fabric API, patches do NeoForge e do Paper, Sodium). Isso não substitui compilar.

## 4. Visibilidade
15 pontos da caixa (centro, cantos, faces) são ligados à câmera, bloco a bloco. Se todos baterem em bloco sólido, o objeto não é desenhado. Resultado guardado por 100 ms (oculto) ou 200 ms (visível), com no máximo 1 ms por quadro para entidades e 0,5 ms para block entities. Na dúvida, desenha.

Limite conhecido: algo visível apenas por uma fresta que nenhum dos pontos alcança pode sumir.

## 5. Módulos do plano original
| Módulo | Situação |
|---|---|
| Visibilidade, entidades, block entities | feito; o terreno continua com o filtro do jogo |
| Partículas | limite de partículas novas |
| Estabilizador | ajusta o limite de partículas nos picos |
| Texturas | animações mais lentas no Performance; resolução intocada |
| Chunks e scheduler | só o limite de construtores e o orçamento por quadro; o jogo já prioriza e cancela |
| Monitor e diagnóstico | feito: custo por parte, travadas, comparação, CPU por grupo de threads e relatório; sem filas pendentes |
| Armazenamento | só medição; alterar a gravação arrisca o mundo sem benefício demonstrado |
| Servidor integrado | só medição do tick; mudar mudaria mecânicas |
| Memória | só diagnóstico (pausas de coleta de lixo) |
| Smart rendering | resolução menor opcional, desligada por padrão |
| Iluminação | não feito; sem medições que indiquem o que mudar |

## 6. Benchmarks
Ver README. Um módulo só fica se o ganho for maior que a variação entre execuções.

## 7. Riscos
- Primeiro build pode falhar por um nome ou assinatura diferente.
- `loom_version` é SNAPSHOT e pode mudar.
- Sodium: o limite de construtores se desliga; o restante não foi avaliado junto com ele.
- Mixins presos ao 1.21.11.
