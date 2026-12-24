# Melodia: onde ficámos

App de música para iPhone, com uma disposição parecida à do Spotify, feita a partir do Metrolist v14.2.0 (GPL-3.0). Uso pessoal. «Melodia» é um nome provisório.

## Ver a app no PC
- `bash scripts/melodia-telemovel.sh` abre uma janela do tamanho de um iPhone.
- `bash scripts/melodia-telemovel.sh headless` corre sem janela e responde em `127.0.0.1:5199` (`/shot`, `/tap?x=&y=`, `/drag`, `/dragshot` (fotografa com o dedo ainda no ecrã), `/type?t=`, `/enter`, `/quit`; medidas em dp).
- Precisa do Java 25.0.5.1 em `~/.jdks/jdk-25.0.5.1+2`. Os dados de teste ficam em `build/melodia-dados`.

## O nosso código
- `shared/src/commonMain/kotlin/com/metrolist/shared/ui/melodia/`: cores, peças, mini-leitor e leitor.
- O resto são encaixes no código do Metrolist; `LocalUseDesktopUi` separa o telemóvel do PC.
- `desktopApp/.../desktop/phone/PhonePreview.kt`: o modo telemóvel no PC, só para testar.
- `.github/workflows/melodia-iphone.yml`: faz o `.ipa`.

## GitHub
- `origin` é o nosso repositório; `metrolist` é o original, só para ler: nunca enviar para lá.
- As automações do Metrolist foram retiradas; só fica `melodia-iphone.yml` (separador Actions, «Run workflow»), que faz o `.ipa`.
- O repositório é público: nada de dados pessoais, e os commits usam o email anónimo do GitHub.

## Estado (24/12/2026)
- **Sexta volta (vista no PC, por instalar):** capa e nome logo ao abrir playlists e álbuns; voltar com o dedo mostra a página anterior (`MelodiaPages.kt`, peça nossa: a da biblioteca prendia-se a meio do gesto); «Adicionar uma música» é uma linha da lista; páginas «Armazenamento» e «Sobre» novas.
- **Corrigido:** na Melodia-4, as páginas compridas das definições não rolavam (a barra antiga guardava o arrastar para si). Ver `CollapsingTopAppBar.kt`.
- Primeiro `.ipa` feito com sucesso (execução 51182657710, desenho antigo). A versão «completa» (todas as otimizações) coube no Mac do GitHub a 23/12, em 1h34, e passa a ser a normal; a «leve» fica de reserva.
- A primeira versão está instalada no iPhone e **toca com dados móveis** (confirmado pelo Duarte a 23/12).
- Quinta volta: menus em vidro, cantos contínuos, letra na cor viva da capa, espaço a mais no topo das páginas corrigido (o ecrã de teste do PC imita agora as margens do iPhone), «Importar do Spotify» no botão Criar.
- **Vidro:** a primeira versão desfocava o ecrã em cada imagem e os menus andavam a 10-15 imagens por segundo no iPhone (vídeo de 23/12). Agora `MelodiaGlass.kt` tira uma fotografia pequena do fundo ao abrir. O PC é forte demais para mostrar este tipo de lentidão: confirmar sempre no iPhone. **Fluido na Melodia-4** (confirmado pelo Duarte a 24/12).
- **Importar:** só com o link de uma playlist pública, até 200 músicas do Spotify. No máximo 2 pesquisas por segundo: a 23/12 a versão rápida (cerca de 12 músicas por segundo) fez a Google bloquear a ligação do PC durante um bocado. Não subir esse ritmo nem repetir importações grandes em testes. O que já se encontrou fica em memória, por isso repetir continua onde ficou.
- Quarta volta: leitor com a cor da capa até ao fundo, barra presa ao descer, cartões do artista e dos créditos.
- Terceira volta ao desenho feita e vista no PC: letra Figtree, ícones Phosphor (`scripts/melodia_icones.py`, já corrido; licenças em `licenses/`), menus «⋮» numa só folha, definições e histórico sem caixas, estatísticas, «Ouvir em conjunto», capas das listas automáticas e capas nos mosaicos de géneros. As opções de tema, letra, separadores e estilo do leitor estão escondidas no telemóvel (`SettingsOrganization.kt`).
- **Ícone próprio** (escolhido pelo Duarte a 24/12): onda de som de cinco colunas redondas, a do meio mais alta e verde, em fundo escuro. O símbolo a branco (`logo.png`) está no Sobre e nas playlists sem capa.
- Segunda volta ao desenho feita e vista no PC: animações, deslizar para a fila, botão verde fixo, menu lateral, «Criar», página de artista.

- O Top 50 de Portugal importou 49 de 50 no PC (23/12). Importar o mesmo link duas vezes cria duas playlists com o mesmo nome.

## Falta
1. A Melodia-5 (commit 5284fc0, versão completa) está pronta em `build/iphone/`, por instalar. No iPhone está a Melodia-4 (commit 693b421). A Apple obriga a renovar a cada 7 dias (AltStore, «Refresh All»).
2. Testar no iPhone: descarregar playlist e ver o anel verde encher, ecrã bloqueado, transições, vibração, cor da capa até ao topo do ecrã.
3. Desenho ainda do Metrolist: retrospetiva e equalizador. A página «Armazenamento» verdadeira só existe no iPhone (no PC vê-se com números inventados).
4. As páginas à parte (letras, canais) não foram todas vistas com o desenho novo.
