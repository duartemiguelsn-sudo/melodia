# Melodia: onde ficámos

App de música para iPhone, com uma disposição parecida à do Spotify, feita a partir do Metrolist v14.2.0 (GPL-3.0). Uso pessoal. «Melodia» é um nome provisório.

## Ver a app no PC
- `bash scripts/melodia-telemovel.sh` abre uma janela do tamanho de um iPhone.
- `bash scripts/melodia-telemovel.sh headless` corre sem janela e responde em `127.0.0.1:5199` (`/shot`, `/tap?x=&y=`, `/drag`, `/type?t=`, `/enter`, `/quit`; medidas em dp).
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

## Falta
1. Instalar no iPhone com o AltStore (a Apple obriga a renovar a cada 7 dias).
2. Testar no iPhone: dados móveis (há uma queixa aberta no Metrolist), descarregar playlist, ecrã bloqueado, transições.
