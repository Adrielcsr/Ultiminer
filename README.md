# Ultiminer

Mod no estilo FTB Ultimine para Minecraft 26.3 e 26.4 (Fabric e NeoForge).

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
