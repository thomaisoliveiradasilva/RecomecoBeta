# Recomeço — Capítulo 1 · De mãos vazias

O [roteiro original](../roteiro%20do%20jogo) permanece intacto. Este guia descreve a campanha implementada para **Novo jogo**. Partidas anteriores mantêm as encomendas antigas.

## Primeiros passos

Você começa dentro da sua casa debaixo da ponte, sem missão ativa. Saia pela porta à esquerda e siga para o vilarejo. Fale com Nico junto às bombas do ferro-velho. Escolha **Aceitar missão**. O pedido aparece no diário quando a conversa termina. Use J para recolher, interagir e dispensar avisos. A placa do píer fica à esquerda da casa do lenhador. Escolha **Vender itens** para começar no primeiro espaço da mochila. Selecione uma pilha e segure U para vender. Para alugar a carroça ou comprar o machado, escolha a opção no diálogo e confirme com J. M abre o diário. As peças reservadas aparecem nele e não ocupam a mochila.

Do oeste para o leste, procure o acesso ao píer, a casa do lenhador, a estação Cortes, o marceneiro, a bancada, a placa do rio, Nico, a feira e a alquimista. No alto ficam o mago, Bento, a placa de reforço e a saída para a montanha.

## Rota de referência

| Etapa | Decisão e consequência | Saldo sem extras |
| --- | --- | ---: |
| P01 | Venda 5 latas e 3 garrafas de vidro ao Nico. O pedido rende 21 moedas pelas peças e 10 de bônus. | 31 |
| P02 | Converse novamente com Nicolas para liberar o machado usado por 24 moedas. Mova-o da mochila para a lateral e equipe-o. | 7 |
| P03 | Fale com o lenhador na vila para receber 15 moedas de adiantamento. Corte árvores na Floresta do Rio. O cabo se parte no primeiro golpe na segunda árvore. | 22 |
| P04 | Pegue a cabeça do machado com J. Abra M e procure Bento no alto da vila. | 22 |
| P05 | Nico entrega um bilhete. Visite o barqueiro e devolva a caixa baixa a Nico. | 22 |
| P06 | Entregue o cabo e a cunha e pague o reparo a Bento. | 10 |
| P07 | Complete três toras na longarina ao lado do lenhador na vila. O serviço paga mais 20 moedas. | 30 |
| P08 | Aprenda a receita com o marceneiro, deposite duas toras, faça as tábuas na bancada da vila e repare a passarela. | 30 |
| P09 | Examine as rochas na montanha. Compre a picareta com Bento e quebre três pedras comuns na montanha. | 8 |
| P10 | Troque as pedras pelo reforço com Nico e pague Bento. | 0 |
| P11 | Quebre três rochas com minério na montanha. Examine a fissura e consulte a alquimista. | 0 |
| P12 | Pegue o cristal na margem. A bancada combina o cristal com dois minérios reservados. Use a carga mágica na fissura. | 0 |
| P13 | Mostre o fragmento ao mago e observe o mapa. O mistério dos selos continua no capítulo seguinte. | 0 |

Cada rocha da missão fornece uma unidade reservada. Os demais recursos caem no chão. A primeira quebra de cada ferramenta acontece por evento. Após os reparos, o machado suporta 160 impactos e a picareta 200. O aviso aparece quando restam 20. Bento cobra 4 moedas pelo reparo de uma ferramenta esgotada.

## Favores e obstáculos

- S01 · Volte ao píer para recolher recicláveis adicionais.
- S02 · Depois de P07, cada lote extra de três toras rende 15 moedas. As duas toras de P08 são reservadas para a ponte.
- S03 · Examine a plataforma do píer. Após P08, volte ao marceneiro pelo serrote e pela corda. Processe duas madeiras na bancada. Leve as tábuas ao marceneiro e use a escada no caixote alto.
- S04 · A placa após Bento oferece reforço por 10 moedas e dois minérios de ferro. Equipe o machado e interaja com a raiz no rio. A resistência passa a 200.
- S05 · Após P10, reutilize a escada no mirante da montanha.
- S06 · Depois de P11, recolha a flor e a gema extra do rio. Volte à alquimista para receber essência e, em outra interação, infundir luz no machado.

O diário registra G01–G07 conforme os pontos são vistos. A passarela e a fissura liberam novas rotas. A escada funciona nos pontos marcados.

## Profissões

Na aba amarela, pressione J. W/S escolhem o ofício, A/D escolhem o ramo e U mantido transfere XP. K volta às abas. A técnica inicial custa 20 XP e cada especialização custa 30. Cortes de madeira ensina duas técnicas. Depois da ponte, leve madeira cortada à estação Cortes para obter tábua e lenha. Os níveis concedem XP adicional ao fabricar produtos associados na construção. Armas supremas e o restante do capítulo 2 ficam para uma etapa futura.

## Validação

O teste em [CapituloCheck.java](../build-check/CapituloCheck.java) usa asserções Java. Ele combina eventos de missão com interações do inventário e do mundo. Para testar gravação em disco, use um diretório temporário exclusivo em user.home e habilite teste.save.isolado. As capturas são geradas na pasta build-check.
