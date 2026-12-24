# Melodia: design

Referência: a app do Spotify no iPhone (disposição e gestos). Sem o logótipo, a letra nem os ficheiros dela.

- **Cores:** fundo `#121212`, blocos `#2A2A2A`, texto branco, secundário `#B3B3B3`. Verde `#1ED760` só para tocar e para o que está ativo. A cor da capa pinta o mini-leitor, o leitor e o topo das playlists.
- **Cantos:** capas 4 dp, capa grande 8 dp, artistas em círculo.
- **Letra:** Figtree (licença livre), a mesma no PC e no iPhone. Títulos de ecrã 24, de secção 22, linhas 13 a 16. Títulos um pouco mais apertados.
- **Ícones:** Phosphor (licença livre), traço para o normal e cheio só para o que está ativo. Três pontos na horizontal.
- **Verde:** só no que toca, no que está ligado e no botão principal. Títulos de secção são brancos.
- **Sem caixas dentro de caixas:** listas, definições e histórico são linhas lisas sobre o fundo; ao tocar, a linha clareia. Sem selos recortados, sem setas em todas as linhas, sem barra de scroll.
- **Menus «⋮»:** uma folha de baixo com a capa e o nome em cima e uma só lista de linhas de 52 dp, da ação mais usada para a menos usada. Escolher entre opções e ordenar usa a mesma folha, com um visto verde na escolhida.
- **Barra de cima:** 52 dp, título de 16 ao centro.
- **Início:** os atalhos vêm logo no topo (artistas em círculo); a retrospetiva é um filtro, só em dezembro (Hick).
- **Folhas (menus que sobem):** vidro, como no iPhone. Flutuam a 8 dp das margens, cantos de 36 dp, fundo desfocado (24 dp) e escurecido a 72 %, fio de luz na borda. Uma lista comprida puxada até cima enche o ecrã e fica opaca. O vidro é só para o que flutua por cima da app; barra, leitor pequeno e cartões ficam opacos.
- **Cantos contínuos:** a partir de 6 dp usa `continuousCorners()` em vez de `RoundedCornerShape`: a curva entra aos poucos na reta, sem quina. Pílulas e capas de 4 dp ficam normais.
- **Cartão da letra:** cor viva da capa (`lyricsTint`), o que já se cantou a branco e o que falta a preto.
- **Armazenamento:** uma só barra dividida pelo que ocupa espaço (descarregadas a verde, cópias e imagens em cinzentos) e por baixo a legenda, que também serve para apagar (Miller: tudo num grupo).
- **Sobre:** ícone, versão, três ligações e quem fez o Metrolist, em linhas lisas (Hick).
- **Ícone da app:** onda de som com cinco colunas de pontas redondas em fundo `#121212`; a do meio é a mais alta e a única verde (Von Restorff). Alturas 72, 124, 188, 124, 72, largura 28, passo 45, numa grelha de 256 reduzida a 80 %.
- **Playlists próprias:** «Adicionar uma música» é a primeira linha da lista, do tamanho de uma música. Nada flutua por cima das músicas.
- **Margens do ecrã:** a página que recebe `routePadding` tem de o consumir (`consumeWindowInsets`), senão a barra das horas conta duas vezes. O ecrã de teste do PC imita as margens do iPhone (59 e 34 dp).
- **Palavras:** «playlist», «Ir para o artista», tratar por «tu».
- **Barra de baixo:** Início, Pesquisar, Biblioteca, sempre visível.

## Leis
- Jakob: tudo onde o Spotify o tem. Fitts: tocar é o maior botão, perto do polegar.
- Hick: sem botões flutuantes; ordenar é uma linha discreta. Von Restorff: um só verde forte por ecrã.
- Doherty: cada toque encolhe logo (90 ms).

## Movimento
- **Ecrãs** (tempos medidos numa gravação do Spotify): abrir entra da direita em 340 ms e a página antiga recua um quarto; voltar sai pela direita em 290 ms. O cabeçalho viaja com a página. Entre separadores a antiga sai logo e a nova aparece em 240 ms.
- **Voltar com o dedo:** arrastar da margem esquerda leva a página atual com o dedo e mostra por baixo a anterior, no sítio onde estava (orientar, interrompível). Larga-se depois de um terço do ecrã, ou com um gesto rápido; senão volta ao lugar.
- **Abrir uma playlist ou um álbum:** a capa e o nome já se conhecem do sítio onde se tocou, por isso entram com a página (Doherty). As linhas por carregar só aparecem se a rede demorar mais de 200 ms.
- **Menu lateral:** tocar na fotografia empurra a página para a direita (300 ms); arrastar ou tocar fora fecha.
- **Criar:** a janela sobe da barra e o «+» roda até ser «×» (sai da origem).
- **Leitor, ao descer:** a cor da capa enche a primeira página; por baixo há letra, perfil do artista e créditos. Quando os botões saem do ecrã, uma barra com título e pausa fica presa em cima (Fitts), em 160 ms. O tempo da direita é o que falta.
- **Leitor:** cresce a partir do mini-leitor (sai da origem) e arrasta-se com o dedo (interrompível). Arrastar a capa muda de música. Letra e fila sobem em 350 ms e saem em 230 ms.
- **Playlist e álbum:** ao rolar, a capa encolhe e apaga-se presa ao dedo, a cor passa para a barra de cima e o botão verde fica preso por baixo dela (Fitts).
- **Deslizar uma música para a direita** põe-na na fila: verde por trás, ícone que cresce quando já se pode largar, resistência depois desse ponto. Os 32 dp da esquerda são do gesto de voltar.
- **Filtros:** escolher um recolhe os outros e mostra um «×» (Hick).
- **Descarregar:** anel verde que se enche e visto que salta no fim (gradiente de meta, pico e fim).
- **Gosto:** o verde enche a partir do centro e o visto salta (follow-through). Tocar/pausar troca de forma a partir do centro. As setas dão um passo para o lado da música.
- **A tocar:** barras verdes antes do título. Sem rodar nem mudar a forma das capas.
- **Vibração (só no iPhone):** leve ao tocar e saltar, média ao ligar gosto/aleatório/repetir, um clique ao passar o ponto de largar, confirmação no fim.
- **Listas** desvanecem-se antes do mini-leitor.
