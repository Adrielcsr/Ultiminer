# Ultiminer

Mod no estilo FTB Ultimine para Minecraft 26.3 e 26.4 (Fabric e NeoForge).

## Download
**[Baixar a versão mais recente](https://github.com/Adrielcsr/Ultiminer/releases/latest)**

Na página da release, em *Assets*, baixe o jar que combina com o seu loader e a sua versão do Minecraft:

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.3 | `ultiminer-<versão>-fabric-26.3.jar` | `ultiminer-<versão>-neoforge-26.3.jar` |
| 26.4 | `ultiminer-<versão>-fabric-26.4.jar` | `ultiminer-<versão>-neoforge-26.4.jar` |

- **Fabric:** precisa também do [Fabric API](https://modrinth.com/mod/fabric-api).
- **NeoForge:** não precisa de mais nada.
- Coloque o jar na pasta `mods`. Em servidor, o mod precisa estar no servidor e em todos os jogadores.

Todas as versões ficam em [Releases](https://github.com/Adrielcsr/Ultiminer/releases).

## Como usar
- Segure a tecla `` ` `` (crase) e quebre um bloco. Dá para trocar a tecla em Opções > Controles > Ultiminer.
- Com a tecla segurada, o scroll do mouse troca o modo:
  - **Mesmo tipo**: blocos iguais conectados, incluindo diagonais (veios de minério, árvores)
  - **Área 3x3**: plano 3x3 de frente para o lado que você quebrou
  - **Túnel 1x2**: túnel da altura do jogador indo para frente
  - **Escada**: desce (olhando para baixo) ou sobe (olhando para cima) na direção em que você olha
  - **Personalizado**: forma (caixa, túnel, escada ou linha), largura, altura, comprimento e filtro (todos os blocos ou só o mesmo tipo)
- Minérios de pedra e de deepslate do mesmo tipo quebram juntos (ex.: ferro e ferro de deepslate).
- Baús, barris e outros containers com itens só quebram com o Ultiminer se você estiver agachado.
- **Colheita**: com a tecla ativa, clique com o botão direito numa plantação para colher tudo que está maduro e replantar automaticamente.
- Enquanto você segura a tecla, aparece o contorno dos blocos e a contagem na barra de ação.

## Gerenciador (tecla \\)
Aperte `\` no jogo para abrir o gerenciador:
- **Contorno**: liga/desliga, brilho, animação (onda, pulso, arco-íris, fixa), cores, temas prontos, espessura e velocidade
- **Informações**: estilo (painel, barra de ação, perto da mira, desligado), posição na tela, fonte, sombra, cor do texto, tamanho e opacidade
- **Modos**: modo padrão e tamanho da área personalizada
- **Geral**: ativação (segurar ou liga/desliga), limite do contorno e atalhos

## Instalação
O mod precisa estar no servidor e no PC de cada jogador.
- Fabric: `ultiminer-1.0.0-fabric-<versão>.jar` + Fabric API
- NeoForge: `ultiminer-1.0.0-neoforge-<versão>.jar`

## Configs
- `config/ultiminer-server.properties`: maxBlocks, maxRange, maxAreaSize, exhaustionPerBlock, requireCorrectTool, protectTool, stopWhenHungry, gatherDrops
- `config/ultiminer-client.properties`: areaWidth, areaHeight, areaDepth, showPreview, previewLimit, outlineColor, outlineColorAlt, animatedOutline

## Estrutura
- `common/`: lógica compartilhada (formas, servidor, cliente, configs, pacote de rede)
- `fabric-26.3/`, `fabric-26.4/`, `neoforge-26.3/`, `neoforge-26.4/`: um projeto Gradle por loader e versão

## Compilar
Precisa de JDK 25. Entre na pasta do loader/versão e rode `./gradlew build` (no Windows, `gradlew.bat build`).
O jar sai em `build/libs/`.

## Publicar uma versão nova
A release é gerada automaticamente pelo GitHub Actions (`.github/workflows/release.yml`):
envie uma tag `vX.Y.Z` (`git tag -a v1.3.0 -m "..."` e `git push origin v1.3.0`) e os 4 jars são compilados e anexados à release.
Também dá para rodar na mão em *Actions > Release > Run workflow*, informando a tag.
