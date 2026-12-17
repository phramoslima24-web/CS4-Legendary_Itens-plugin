# CS4LegendaryItems (Paper)

Plugin inicial que recria as habilidades descritas no mod `CS4 Legendary Items 1.1.0`.

## Compilação
O projeto usa Paper API `26.3-R0.1-SNAPSHOT` e Java 25. O workflow em `.github/workflows/build.yml` compila automaticamente no GitHub Actions.

1. Envie o conteúdo deste ZIP para um repositório GitHub.
2. Abra a aba **Actions**.
3. Execute **Build CS4LegendaryItems** (ou faça um push).
4. Baixe o artefato `CS4LegendaryItems` gerado pela execução.
5. Coloque o `.jar` em `plugins/` no MineKeep e reinicie o servidor.

## Comando
`/cs4 give <escudo|lampiao|gemeo1|gemeo2|dragao|espada|tridente|pocao|batata|pena|picareta|bota> [jogador]`

A permissão `cs4.admin` é concedida por padrão a operadores.

## Notas da primeira versão
- O Dragão Lendário lança uma bola que cria uma nuvem roxa de bafo no ponto de impacto.
- A nuvem usa dano instantâneo em área e dura cerca de 5 segundos.
- A Poção Lendária cria uma nuvem de cegueira.
- Os itens são identificados por PersistentDataContainer, não apenas pelo nome.
- Este projeto não inclui um pacote de recursos. Os nomes, lore e poderes funcionam, mas os modelos especiais do mod Fabric não são transferidos automaticamente para Java/Bedrock.
- Algumas diferenças de comportamento entre versões de Minecraft, Paper e Geyser precisam ser testadas no servidor real. Esta é uma primeira implementação para teste, não uma conversão binária do mod Fabric.
