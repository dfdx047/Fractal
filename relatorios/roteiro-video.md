# Roteiro de Vídeo — Atualização Fractal v0.3-beta

**Formato:** Teleprompter (uma ideia por linha)  
**Público:** Brasil (Português Brasileiro, tom natural e direto, narração sobre gameplay)

---

## Capítulo 1 — Abertura

Saiu uma atualização grande do Fractal, o nosso emulador de Wii U para Android.

Dessa vez o foco não foi só número de FPS no papel.

A gente pegou os problemas que mais incomodavam quem testa o emulador no dia a dia.

Jogos da Ubisoft que davam tela preta ou ficavam estourados.

Desempenho em GPUs ARM Mali, onde muita gente joga em celulares MediaTek e portáteis mais em conta.

Um bug que quebrava Graphic Packs de shader customizado.

Um crash chato no Bayonetta 2.

E o launcher no modo vertical e em tela quadrada, que ainda cortava botões e menus.

Tudo o que eu vou mostrar neste vídeo foi testado de verdade em quatro aparelhos diferentes.

Do mais forte, o AYN Odin 3 com Snapdragon 8 Elite, até o mais modesto, um Xiaomi Mi A3 com Snapdragon 665 e 4 GB de RAM.

---

## Capítulo 2 — O que mudou por baixo do capô

Antes de ir para os jogos, vale entender rapidamente o que entrou nessa atualização.

No lado da GPU Vulkan, o Fractal ganhou otimizações profundas para a arquitetura em tiles das GPUs Mali e para reduzir o custo de CPU por drawcall em todos os aparelhos.

As barreiras de imagem passaram a sincronizar apenas o estágio de fragmento quando possível e foram agrupadas em lote nas cópias de textura.

Uploads de buffer e cópias de imagem agora usam um command buffer de prólogo para não quebrar render passes ativos, com hashing acelerado por CRC32C de hardware ARMv8 e escrita direta sem cópia dupla.

No recompilador PowerPC para ARM64, removemos mais de 372 mil instruções geradas em Breath of the Wild — quase 1,5 megabyte a menos de código em cache — zerando os fallbacks de interpretador em jogos como Darksiders II e Super Mario 3D World.

Também corrigimos o modo Economizar bateria em chips modernos sem núcleos lentos, como o Snapdragon 8 Elite, mantendo as threads fora dos núcleos prime para derrubar o consumo elétrico sem perder FPS.

Tudo isso foi validado em A/B em hardware real, sem causar nenhuma regressão em Adreno ou Mali.

Também trouxemos correções importantes do Cemu oficial para o recompilador PowerPC, temporizador do interpretador, áudio, readback de texturas BC1, Tekken Tag Tournament 2 e oclusão de cena na GPU GX2.

Além disso, corrigimos dois problemas bem práticos encontrados nos testes reais.

O primeiro era um assert antigo no módulo de áudio que derrubava o emulador em build final quando o jogo configurava mixagem de Wii Remote, travando o Bayonetta 2 em cerca de quarenta segundos.

O segundo foi a compatibilidade de Graphic Packs com shaders customizados.

Ao corrigir colisões de shader para Watch Dogs, o cálculo de hash mudou e packs clássicos como o Bloom Fix de Need for Speed Most Wanted U pararam de aplicar na versão base do jogo.

Agora o emulador mantém o hash clássico como fallback automático.

Assim o Watch Dogs fica corrigido e o Bloom Fix volta a funcionar tanto na versão base v0 quanto na versão atualizada v32, sem aquelas árvores noturnas brilhando em branco.

---

## Capítulo 3 — Jogos da Ubisoft

Esse era o pedido número um de vocês: Assassin's Creed IV Black Flag, Watch Dogs e Assassin's Creed III.

Começando pelo Black Flag no AYN Odin 3.

A correção de queries de oclusão na CPU resolveu o descarte prematuro de geometria do motor AnvilNext.

Nos testes de travessia da ponte no Odin 3, o jogo rodou entre 59,5 e 59,8 FPS.

E o mais importante: zero apagões em cinco passagens seguidas, tanto no driver Turnip Gen8 quanto no driver nativo da Qualcomm.

Em Watch Dogs, também no Odin 3 com Turnip Gen8, corrigimos três causas raiz ligadas a colisões de vertex shader, race condition no geometry shader de retângulos e estouro de memória em streamout.

A imagem deixou de ficar estourada e o jogo entregou média de 52,39 FPS, com 1% low de 40,96 FPS e GPU abaixo de 50 por cento.

Ainda existe um brilho verde localizado no piso molhado do estádio que ficou documentado para uma próxima rodada, mas o jogo já está totalmente jogável.

No Assassin's Creed III, resolvemos não só o sumiço de terreno e as rochas azuis, mas também o apagão com explosão de física dos personagens.

Seguindo a pista de física e ragdoll, fizemos uma investigação completa com bissecção e verificador estático até encontrar um bug antigo no alocador de registradores do recompilador herdado do Cemu.

Em segmentos que terminavam em salto condicional, o alocador descartava silenciosamente o carregamento de registradores de ponto flutuante, deixando as funções de descompressão de animações do Havok lendo lixo de memória.

Corrigindo esse bug na causa raiz, o número de leituras não inicializadas caiu para zero em todo o jogo.

No AYN Odin 3, Assassin's Creed III rodou a 60,1 FPS cravados no driver nativo da Qualcomm e a 56,4 FPS de média em cache frio no Turnip Gen8, com zero quadros acima de 50 milissegundos e nenhum apagão ou distorção de personagem.

E no POCO X6 Pro, com GPU Mali-G615, rodou a 31,3 FPS de média durante quatro minutos e meio de exploração contínua na floresta, com terreno e animações intactos.

---

## Capítulo 4 — Salto em Mali: POCO X6 Pro

Se você joga em celular com MediaTek e GPU Mali, essa atualização muda completamente a experiência.

No POCO X6 Pro, com Dimensity 8300-Ultra e Mali-G615, comparamos a versão v0.2-beta com a nova build usando exatamente as mesmas cenas e o driver nativo do sistema.

Em The Legend of Zelda Breath of the Wild, em 960 por 540 com FPS++ ativo, o jogo saiu de 14,6 FPS na versão anterior para 27,8 FPS agora.

É um ganho de mais de 90 por cento, com os quadros acima de 50 milissegundos caindo de 789 para apenas 72.

Mesmo subindo a resolução para 720p, com média de 21,8 FPS, a versão nova ainda fica quase 50 por cento acima do que a v0.2-beta fazia em 540p.

Em Bayonetta 2, além de corrigir o crash de áudio, o desempenho em 720p subiu de 40,8 para 53,8 FPS, com picos de 59 FPS e redução de quase 88 por cento nos engasgos pesados.

Em Need for Speed Most Wanted U versão v32, rodando em 1600 por 900 com o Bloom Fix ativo, saiu de 25,9 para 28,9 FPS, quase cravado nos 30 FPS nativos do jogo, com uso de GPU caindo de 74 para 57 por cento.

E Super Mario 3D World cravou 59,5 FPS em 720p usando apenas 55 por cento da GPU.

Na bateria estendida de estabilidade no mesmo aparelho, Batman Arkham City rodou a 56,5 FPS, Call of Duty Black Ops II a 46,3 FPS, FIFA 13 a 60 FPS em campo com gramado verde limpo, e Twilight Princess HD, ZombiU, Resident Evil Revelations, Deus Ex Human Revolution e LEGO Batman 3 cravaram 30 FPS sem nenhum crash.

Também testamos três variantes do driver PanVK no POCO X6 Pro: faux123, JimVulkan e PanVK Reborn.

O resultado foi bem claro: com as novas otimizações do Fractal, o driver nativo MediaTek venceu todos os PanVK com folga.

Em Bayonetta 2, o driver nativo foi de 67 a 100 por cento mais rápido que os PanVK.

Em Breath of the Wild, entregou exatamente o dobro de FPS do melhor PanVK e sem os cubos verdes de artefato que apareciam no Santuário.

---

## Capítulo 5 — Portátil de tela quadrada: Anbernic RG Cube

No Anbernic RG Cube, que tem Unisoc T820, Mali-G57 e tela quadrada de 720 por 720, as otimizações Mali também apareceram logo de cara.

Comparando v0.2-beta com a nova versão no mesmo trecho de gameplay, Darksiders II saltou de 10,36 para até 15,1 FPS, mais de 45 por cento de ganho, com picos de 17 FPS e consumo de CPU bem menor.

Injustice Gods Among Us subiu para a faixa de 37,8 a 41 FPS com zero quadros acima de 50 milissegundos, e The Amazing Spider-Man 2 ganhou quase 13 por cento usando 77 MB a menos de RAM.

Mas o grande segredo no RG Cube é combinar o driver nativo do sistema com Graphic Packs de resolução em 640 por 360.

Como a área 16 por 9 dentro de uma tela 720 por 720 tem apenas 720 por 405 pixels reais, renderizar em 720p ou 1080p desperdiçava mais de três vezes os pixels que a tela consegue mostrar.

Com o pack de 640 por 360 ativo, Yoshi's Woolly World cravou 60,02 FPS.

Super Mario 3D World foi de 41,42 para 59,88 FPS.

Captain Toad saltou de 41,60 para 59,73 FPS, reduzindo a temperatura do aparelho.

Kirby and the Rainbow Curse subiu de 43,37 para 59,33 FPS, com o toque na tela funcionando normalmente.

E Mario Kart 8 saltou de 29,53 para 53,29 FPS, um ganho de mais de 80 por cento.

A única exceção onde o driver PanVK salvou o jogo no RG Cube foi The Wind Waker HD.

No driver Mali nativo do T820, o 3D ficava em tela vermelha sólida a 11,99 FPS.

Trocando para o PanVK FristOneRR com pack de 640 por 360, o visual ficou 100 por cento limpo e o desempenho subiu para média de 21,58 FPS com picos de 30,95 FPS.

---

## Capítulo 6 — Topo de linha: AYN Odin 3

No AYN Odin 3, com Snapdragon 8 Elite e Adreno 830, a primeira preocupação era garantir zero regressão em hardware que não é Mali.

Não só não houve regressão, como Breath of the Wild em 1080p com FPS++ subiu de 54,56 na v0.2-beta para 60,0 FPS cravados na versão nova, usando o driver Turnip Gen8 V39-patched do Steven, com zero quadros acima de 50 milissegundos.

E o detalhe que mais surpreendeu no Odin 3: ativando o modo Economizar bateria corrigido para chips all-big, o jogo continua cravado em 60 FPS em 1080p, mas o consumo cai em até 21 por cento — quase 3 watts a menos — a carcaça fica mais fria e o 1% low ainda sobe para 54,2 FPS.

Isso também é mais de 20 por cento mais rápido do que o driver nativo da Qualcomm no mesmo aparelho, que bateu 49,64 FPS com a GPU saturada em 99,7 por cento.

Em 720p, Breath of the Wild crava 59,95 FPS constantes.

E mesmo em 1440p 2K, o Odin 3 segura média de 38,33 FPS com picos de 45,96 FPS.

---

## Capítulo 7 — Hardware de entrada: Xiaomi Mi A3 com 4 GB de RAM

Para fechar os testes de hardware, pegamos o aparelho mais fraco da bancada: um Xiaomi Mi A3 com Snapdragon 665, Adreno 610 e apenas 4 GB de RAM.

A missão aqui era achar o ponto de equilíbrio real sem fechar o emulador por falta de memória.

Testamos cinco drivers no Adreno 610 e o Turnip Purple T30 foi o melhor resultado, empatado em FPS com o Turnip Steven 27 e consumindo menos RAM.

Também ficou claro que o Turnip T19 deve ser evitado nesse chip, porque perde quase 24 por cento de desempenho e chega a reiniciar o aparelho em Mario Kart 8.

No Mi A3, o gargalo principal é o fillrate do Adreno 610, então jogos 2D e mais leves com Graphic Pack de resolução fazem milagre.

Shovel Knight em 1080p nativo rodava em câmera lenta a 22,09 FPS.

Ativando o pack de 640 por 360, sobe para 48,96 FPS bem nítidos.

E em 320 por 180, crava 60,00 FPS constantes usando só 544 MB de RAM.

DuckTales Remastered foi ainda mais impressionante: saiu de 11,78 FPS em 1080p nativo para 36,99 FPS em 360p e 50,66 FPS em 180p, mais de quatro vezes o desempenho original.

E Shakedown Hawaii já roda nativamente a 48,48 FPS consumindo apenas 491 MB de RAM.

Já os títulos 3D mais pesados da Nintendo, como Super Mario 3D World e New Super Mario Bros. U, até abrem sem travar por falta de memória em 360p, mas ficam entre 14 e 17 FPS, mostrando onde está o limite físico do Snapdragon 665.

---

## Capítulo 8 — Launcher vertical e tela quadrada

Por último, demos uma boa revisada na interface do Fractal fora da paisagem tradicional.

Quem usa o emulador em pé no celular ou em portáteis quadrados como o RG Cube sofria com o Carrossel cortando os botões de jogar, menus laterais apertando o conteúdo e caixas de opções invadindo a barra de gestos.

Agora o Carrossel adapta automaticamente a proporção da capa em telas compactas, a navegação lateral passa para barra superior em larguras estreitas e os painéis respeitam o contraste e o espaçamento das barras do sistema.

Validamos todas as telas em quatro formatos diferentes: retrato pequeno no Mi A3, quadrado 1 por 1 no RG Cube, retrato alto no POCO X6 Pro e paisagem no Odin 3.

---

## Capítulo 9 — Conclusão

Essa atualização representa um passo bem concreto para o Fractal.

Temos ganhos reais de mais de 90 por cento em GPUs Mali, Breath of the Wild em 1080p cravado a 60 FPS no Odin 3 com até 21 por cento menos consumo de energia no modo bateria, mais de 372 mil instruções removidas do recompilador ARM64, os três grandes jogos da Ubisoft — Black Flag, Watch Dogs e Assassin's Creed III — rodando muito bem no Odin 3, Bayonetta 2 sem o crash de áudio, Graphic Packs de shader funcionando nas versões base e atualizada e uma interface muito mais confortável em qualquer formato de tela.

A versão nova já está disponível no GitHub do projeto para vocês pegarem e testarem nos aparelhos de vocês.

Se encontrarem algum problema em um jogo específico ou quiserem compartilhar como rodou no seu celular ou portátil, deixem nos comentários ou abram uma issue lá no repositório.

Valeu por acompanhar e até o próximo vídeo.

---

## Lista de Cenas de Gameplay para Gravação (Shot List)

### Capítulo 1 — Abertura (montagem rápida, 2–3s por corte)
1. **AYN Odin 3:** *Breath of the Wild* em `1080p` rodando fluido (~58 FPS) com overlay visível.
2. **AYN Odin 3:** *Assassin's Creed IV: Black Flag* atravessando a ponte em Havana a ~60 FPS.
3. **POCO X6 Pro:** *Bayonetta 2* na cena do jato a ~54–59 FPS.
4. **Anbernic RG Cube:** *Super Mario 3D World* ou *Yoshi's Woolly World* a 60 FPS na tela 1:1.
5. **Xiaomi Mi A3:** *Shovel Knight* a 60 FPS cravados.

### Capítulo 2 — O que mudou por baixo do capô
6. **Comparação visual lado a lado (NFS Most Wanted U `v0` no Odin 3):** antes (árvores brancas estouradas no noturno) vs depois (árvores noturnas limpas na ponte a 30 FPS).
7. **POCO X6 Pro:** *Need for Speed Most Wanted U `v32`* na ponte à noite sem bloom estourado (~29–30 FPS).

### Capítulo 3 — Jogos da Ubisoft
8. **AYN Odin 3:** *Assassin's Creed IV: Black Flag* andando pela rua e cruzando a ponte inteira sem apagão (~60 FPS, `Turnip Gen8 V39-patched`).
9. **AYN Odin 3:** *Watch Dogs* saindo do estádio para a área externa andando e girando a câmera (~52 FPS, imagem normal sem superexposição).
10. **AYN Odin 3 e POCO X6 Pro:** *Assassin's Creed III* caminhando pela floresta com Desmond e girando a câmera (`56,4 FPS` médios / `60 FPS` no Odin 3; `31,3 FPS` no POCO X6 Pro), mostrando terreno intacto, zero explosão de ragdoll e zero apagão (comparação rápida com o apagão `#060E17` antigo).

### Capítulo 4 — Salto em Mali (POCO X6 Pro)
11. **POCO X6 Pro (`v0.2-beta` vs `v0.3-beta` lado a lado):** *Breath of the Wild* (`960x540`, Santuário da Ressurreição) saltando de `14,6 FPS` para `27,0 FPS`.
12. **POCO X6 Pro (System Mali vs PanVK lado a lado):** *Breath of the Wild* limpo a `27 FPS` no System Mali vs `13,5 FPS` com cubos verdes no `PanVK faux123`.
13. **POCO X6 Pro:** *Bayonetta 2* prólogo no jato (`53,8 FPS` médios, picos de `59 FPS`, sem crash aos 42s).
14. **POCO X6 Pro:** *Super Mario 3D World* rodando liso a `59,5 FPS` em `720p` (`55%` GPU).

### Capítulo 5 — Anbernic RG Cube (tela quadrada 1:1)
15. **RG Cube:** *Yoshi's Woolly World* (`640x360`, `60,02 FPS`) e *Captain Toad* (`640x360`, `59,73 FPS`).
16. **RG Cube:** *Mario Kart 8* (`640x360`, `53,29 FPS` vs `29,53 FPS` em `720p`).
17. **RG Cube:** *Kirby and the Rainbow Curse* (`640x360`, `59,33 FPS`) desenhando linha de arco-íris na tela de toque.
18. **RG Cube (Mali nativo vs PanVK lado a lado):** *The Wind Waker HD* tela vermelha no Mali `r40p0` (`11,99 FPS`) vs oceano azul limpo no `PanVK-FristOneRR v3.7.0` + `640x360` (`21,58 FPS`, pico `30,95 FPS`).

### Capítulo 6 — AYN Odin 3 (Snapdragon 8 Elite)
19. **AYN Odin 3:** *Breath of the Wild* alternando `720p` (`59,95 FPS`), `1080p` (`58,15 FPS`, Turnip Gen8 vs `49,64 FPS` Qualcomm System) e `1440p 2K` (`38,33 FPS`).

### Capítulo 7 — Xiaomi Mi A3 (Snapdragon 665 / 4 GB RAM)
20. **Xiaomi Mi A3:** *Shovel Knight* comparando `1080p` nativo (`22 FPS`) vs `640x360` (`49 FPS`) vs `320x180` (`60,00 FPS`, `544 MB` RAM).
21. **Xiaomi Mi A3:** *DuckTales Remastered* na Caixa-Forte (`11,78 FPS` em `1080p` -> `50,66 FPS` em `320x180` / `36,99 FPS` em `640x360`).
22. **Xiaomi Mi A3:** *Shakedown: Hawaii* rodando nas ruas a `48,48 FPS` (`491 MB` RAM).

### Capítulo 8 — Launcher vertical e tela quadrada
23. **Gravação de tela da UI (antes vs depois):** Carrossel e Configurações no **Anbernic RG Cube (`720×720`)** e no **Xiaomi Mi A3 (vertical)** mostrando botões visíveis e sem sobreposição.
24. **Passagem rápida:** biblioteca vertical no **POCO X6 Pro (`1220×2712`)** e Configurações em duas colunas no **AYN Odin 3 (`1920×1080`)**.

### Capítulo 9 — Conclusão
25. **Encerramento sobre gameplay fluida:** *Breath of the Wild* no Odin 3 + *Bayonetta 2* no POCO X6 Pro + *Yoshi's Woolly World* no RG Cube.
