package lila.quote

import play.api.libs.json.*

import scala.util.Random

final class Quote(val text: String, val author: String)

object Quote:

  // showdrez-play: português para quem usa o site em português; nos outros idiomas, o original em inglês
  def one(seed: String)(using lang: play.api.i18n.Lang): Quote =
    val quotes = if lang.language == "pt" then all else QuoteEn.all
    quotes(Random(seed.hashCode).nextInt(quotes.size))

  // courtesy of http://www.chess-poster.com/english/notes_and_facts/chess_quotes.htm
  // and other various sources
  // showdrez-play: todas traduzidas para pt-BR
  val all = Vector(
    Quote("Quando vir um bom lance, procure outro melhor.", "Emanuel Lasker"),
    Quote("Nada empolga mais um Grande Mestre calejado do que uma novidade teórica.", "Dominic Lawson"),
    Quote("A cravada é mais poderosa que a espada.", "Fred Reinfeld"),
    Quote(
      "Não conseguimos resistir ao fascínio do sacrifício, pois a paixão pelos sacrifícios faz parte da natureza do enxadrista.",
      "Rudolf Spielmann"
    ),
    Quote("Tudo o que eu quero fazer, sempre, é jogar xadrez.", "Bobby Fischer"),
    Quote(
      "Uma vitória obtida com uma combinação incorreta, por mais vistosa que seja, me enche de horror artístico.",
      "Wilhelm Steinitz"
    ),
    Quote(
      "O tabuleiro é o mundo, as peças são os fenômenos do Universo, as regras do jogo são o que chamamos de leis da Natureza, e o jogador do outro lado está oculto de nós.",
      "Thomas Huxley"
    ),
    Quote(
      "Compensação adequada por um sacrifício é ter uma combinação correta que leve a uma posição ganha; compensação adequada por uma capivarada é ver o adversário jogar fora a vitória que já tinha nas mãos.",
      "Bruce A. Moon"
    ),
    Quote("A estratégia exige reflexão; a tática exige observação.", "Max Euwe"),
    Quote("Não acredito em psicologia. Acredito em bons lances.", "Bobby Fischer"),
    Quote(
      "A vida é uma espécie de xadrez, com luta, competição, bons e maus acontecimentos.",
      "Benjamin Franklin"
    ),
    Quote("Até o rei mais preguiçoso foge em disparada diante de um xeque duplo!", "Aron Nimzowitsch"),
    Quote(
      "As combinações sempre foram o aspecto mais intrigante do xadrez. Os mestres as procuram, o público as aplaude, os críticos as elogiam. É porque as combinações são possíveis que o xadrez é mais do que um exercício matemático sem vida. Elas são a poesia do jogo; são para o xadrez o que a melodia é para a música. Representam o triunfo da mente sobre a matéria.",
      "Reuben Fine"
    ),
    Quote("O xadrez é um conto de fadas de 1001 erros.", "Savielly Tartakower"),
    Quote(
      "O xadrez em nada é inferior ao violino, e temos um grande número de violinistas profissionais.",
      "Mikhail Botvinnik"
    ),
    Quote("Só o jogador que tem a iniciativa tem o direito de atacar.", "Wilhelm Steinitz"),
    Quote("Vence a partida quem comete o penúltimo erro.", "Savielly Tartakower"),
    Quote(
      "Seu corpo precisa estar em plena forma. Seu xadrez se deteriora junto com o corpo. Não dá para separar o corpo da mente.",
      "Bobby Fischer"
    ),
    Quote(
      "Dizem que a vida não é longa o bastante para o xadrez, mas a culpa disso é da vida, não do xadrez.",
      "William Ewart Napier"
    ),
    Quote(
      "Acrescentei estes princípios à lei: coloque os cavalos em ação antes de desenvolver os dois bispos.",
      "Emanuel Lasker"
    ),
    Quote("A vida é como uma partida de xadrez: muda a cada lance.", "Provérbio chinês"),
    Quote("Não se pode jogar xadrez tendo bom coração.", "Provérbio francês"),
    Quote(
      "São só você e seu adversário diante do tabuleiro, e você está tentando provar alguma coisa.",
      "Bobby Fischer"
    ),
    Quote(
      "O objetivo da escola moderna não é tratar cada posição segundo uma lei geral, mas segundo o princípio inerente à própria posição.",
      "Richard Réti"
    ),
    Quote("Os peões são a alma do xadrez.", "François-André Philidor"),
    Quote(
      "Para melhorar o seu jogo, você deve estudar os finais antes de tudo, pois, enquanto os finais podem ser estudados e dominados isoladamente, o meio-jogo e a abertura devem ser estudados em relação ao final.",
      "José Raúl Capablanca"
    ),
    Quote("Sem erro não pode haver brilhantismo.", "Emanuel Lasker"),
    Quote("O xadrez é como uma guerra no tabuleiro.", "Bobby Fischer"),
    Quote("Xadrez se joga com a cabeça, não com as mãos!", "Renaud e Kahn"),
    Quote("Muitos se tornaram mestres de xadrez; ninguém se tornou o mestre do xadrez.", "Siegbert Tarrasch"),
    Quote(
      "O aspecto mais importante de uma posição de xadrez é a atividade das peças. Isso é absolutamente fundamental em todas as fases da partida: abertura, meio-jogo e, principalmente, final. O que mais limita a atividade de uma peça é a estrutura de peões.",
      "Michael Stean"
    ),
    Quote("É preciso ter espírito de luta. É preciso forçar os lances e correr riscos.", "Bobby Fischer"),
    Quote(
      "Se pudéssemos olhar dentro da cabeça de um enxadrista, veríamos ali todo um mundo de sentimentos, imagens, ideias, emoção e paixão.",
      "Alfred Binet"
    ),
    Quote("Aberturas ensinam aberturas. Finais ensinam xadrez!", "Stephan Gerzadowicz"),
    Quote("Meu estilo fica em algum ponto entre o de Tal e o de Petrosian.", "Samuel Reshevsky"),
    Quote(
      "Jogue a abertura como um livro, o meio-jogo como um mágico e o final como uma máquina.",
      "Rudolf Spielmann"
    ),
    Quote(
      "O xadrez é isso. Um dia você dá uma lição no adversário; no dia seguinte, é ele quem dá uma em você.",
      "Bobby Fischer"
    ),
    Quote("Alguma parte de um erro está sempre certa.", "Savielly Tartakower"),
    Quote("No xadrez, o pensamento metódico é mais útil do que a inspiração.", "Cecil Purdy"),
    Quote("Na dúvida... jogue xadrez!", "Walter Tevis"),
    Quote("Quem é o meu adversário esta noite? Esta noite, jogo contra as peças pretas.", "Akiba Rubinstein"),
    Quote("A excelência no xadrez é um dos sinais de uma mente ardilosa.", "Sir Arthur Conan Doyle"),
    Quote("Um dia ruim de xadrez é melhor do que qualquer dia bom de trabalho.", "Anônimo"),
    Quote("O xadrez é a arte da análise.", "Mikhail Botvinnik"),
    Quote("Os erros estão lá, esperando para ser cometidos.", "Savielly Tartakower"),
    Quote("Responder a 1.e4 com 1...e5 deixa as pretas sempre tentando entrar no jogo.", "Howard Staunton"),
    Quote("Jogador surpreendido, meio vencido.", "Provérbio"),
    Quote(
      "A força de um peão passado aumenta à medida que diminui o número de peças no tabuleiro.",
      "José Raúl Capablanca"
    ),
    Quote("A essência do xadrez é pensar sobre o que é o xadrez.", "David Bronstein"),
    Quote("Sou o melhor jogador do mundo e estou aqui para provar isso.", "Bobby Fischer"),
    Quote(
      "O xadrez é uma estufa onde os frutos do caráter podem amadurecer mais plenamente do que na vida.",
      "Edward Morgan Forster"
    ),
    Quote(
      "Metade das variantes calculadas numa partida de torneio acaba sendo completamente supérflua. Infelizmente, ninguém sabe de antemão qual metade.",
      "Jan Timman"
    ),
    Quote("Boas posições não ganham partidas; bons lances, sim.", "Gerald Abrahams"),
    Quote("Se ganho um torneio, ganho sozinho. Quem joga sou eu. Ninguém me ajuda.", "Bobby Fischer"),
    Quote("O que seria do xadrez sem os erros bobos?", "Kurt Richter"),
    Quote("Antes do final, os deuses colocaram o meio-jogo.", "Siegbert Tarrasch"),
    Quote("O xadrez era a língua materna de Capablanca.", "Richard Réti"),
    Quote(
      "Alekhine é um poeta que cria uma obra de arte a partir de algo que mal inspiraria outro homem a mandar um cartão-postal para casa.",
      "Max Euwe"
    ),
    Quote(
      "Durante uma competição, o mestre de xadrez deve ser uma mistura de fera e monge.",
      "Alexander Alekhine"
    ),
    Quote("Ninguém jamais ganhou uma partida abandonando.", "Savielly Tartakower"),
    Quote("O poder defensivo de uma peça cravada é apenas imaginário.", "Aron Nimzowitsch"),
    Quote("Terminado o jogo, o rei e o peão voltam para a mesma caixa.", "Ditado irlandês"),
    Quote(
      "Para se tornar um grande enxadrista, são necessárias boa memória, concentração, imaginação e uma vontade forte.",
      "Bobby Fischer"
    ),
    Quote("Todo mestre de xadrez já foi um principiante.", "Irving Chernev"),
    Quote("Não é preciso jogar bem; basta jogar melhor que o adversário.", "Siegbert Tarrasch"),
    Quote("O xadrez é, acima de tudo, uma luta!", "Emanuel Lasker"),
    Quote("O xeque descoberto é o bombardeiro de mergulho do tabuleiro.", "Reuben Fine"),
    Quote(
      "Conheço pessoas que têm toda a força de vontade do mundo e, mesmo assim, não conseguem jogar um bom xadrez.",
      "Bobby Fischer"
    ),
    Quote(
      "Uma partida de xadrez é um diálogo, uma conversa entre o jogador e seu adversário. Cada lance do adversário pode conter ameaças ou ser uma capivarada, mas ninguém consegue se defender das ameaças nem aproveitar os erros se antes não se perguntar: o que o meu adversário está planejando depois de cada lance?",
      "Bruce A. Moon"
    ),
    Quote("A partida mais difícil de ganhar é a partida ganha.", "Emanuel Lasker"),
    Quote("A arma mais poderosa do xadrez é ter o próximo lance.", "David Bronstein"),
    Quote("Quem teme um peão da dama isolado deveria desistir do xadrez.", "Siegbert Tarrasch"),
    Quote("Cada pessoa encara o abandono de um jeito.", "Bobby Fischer"),
    Quote("O xadrez não é como a vida... ele tem regras!", "Mark Pasternak"),
    Quote("É sempre melhor sacrificar as peças do adversário.", "Savielly Tartakower"),
    Quote("Para não perder uma peça, muita gente já perdeu a partida.", "Savielly Tartakower"),
    Quote("Tudo o que importa no tabuleiro são os bons lances.", "Bobby Fischer"),
    Quote("Ajude suas peças para que elas possam ajudar você.", "Paul Morphy"),
    Quote("Num gambito, você entrega um peão para conseguir uma partida perdida.", "Samuel Standidge Boden"),
    Quote("Não basta ser um bom jogador; é preciso também jogar bem.", "Siegbert Tarrasch"),
    Quote("A melhor forma de refutar um sacrifício é aceitá-lo.", "Wilhelm Steinitz"),
    Quote("A tática nasce de uma posição superior.", "Bobby Fischer"),
    Quote(
      "Mais tarde, comecei a me sair bem nas partidas decisivas. Talvez porque tenha percebido uma verdade muito simples: não era só eu que estava nervoso, meu adversário também estava.",
      "Mikhail Tal"
    ),
    Quote("Xadrez é vida.", "Bobby Fischer"),
    Quote("O xadrez é uma bela amante.", "Bent Larsen"),
    Quote("Alguns sacrifícios são corretos; os outros são meus.", "Mikhail Tal"),
    Quote("O melhor na prática: 1.e4.", "Bobby Fischer"),
    Quote("Um plano ruim é melhor do que plano nenhum.", "Frank Marshall"),
    Quote(
      "Os livros de xadrez devem ser usados como usamos os óculos: para ajudar a visão, embora alguns jogadores os usem como se eles dessem a visão.",
      "José Raúl Capablanca"
    ),
    Quote("Existem dois tipos de sacrifícios: os corretos e os meus.", "Mikhail Tal"),
    Quote("Morphy foi provavelmente o maior gênio de todos.", "Bobby Fischer"),
    Quote(
      "Meus adversários também fazem bons lances. Às vezes não levo isso em consideração.",
      "Bobby Fischer"
    ),
    Quote(
      "O jogador de combinações pensa para a frente: parte da posição dada e experimenta mentalmente os lances forçados.",
      "Emanuel Lasker"
    ),
    Quote(
      "Uma partida de xadrez se divide em três etapas: a primeira, quando você espera ter vantagem; a segunda, quando acredita ter vantagem; e a terceira... quando sabe que vai perder!",
      "Savielly Tartakower"
    ),
    Quote("O xadrez exige concentração total.", "Bobby Fischer"),
    Quote(
      "O xadrez, como o amor, como a música, tem o poder de fazer as pessoas felizes.",
      "Siegbert Tarrasch"
    ),
    Quote("Todas as minhas partidas são de verdade.", "Bobby Fischer"),
    Quote("Xadrez é tudo: arte, ciência e esporte.", "Anatoly Karpov"),
    Quote("O xadrez é a arte que expressa a ciência da lógica.", "Mikhail Botvinnik"),
    Quote("Nem todos os artistas são enxadristas, mas todos os enxadristas são artistas.", "Marcel Duchamp"),
    Quote("Xadrez é imaginação.", "David Bronstein"),
    Quote(
      "O xadrez é de trinta a quarenta por cento psicologia. Contra um computador, isso não existe. Não consigo confundi-lo.",
      "Judit Polgar"
    ),
    Quote(
      "No tabuleiro de xadrez, a mentira e a hipocrisia não sobrevivem por muito tempo.",
      "Emanuel Lasker"
    ),
    Quote("O xadrez é uma guerra no tabuleiro. O objetivo é esmagar a mente do adversário.", "Bobby Fischer"),
    Quote(
      "O peão passado é um criminoso que deve ser mantido a sete chaves. Medidas brandas, como a vigilância policial, não bastam.",
      "Aron Nimzowitsch"
    ),
    Quote(
      "O xadrez prende seu mestre em suas próprias correntes, acorrentando a mente e o cérebro, de modo que até a liberdade interior do mais forte acaba sofrendo.",
      "Albert Einstein"
    ),
    Quote(
      "As coisas humanas são como uma partida de xadrez: só quem não as leva a sério pode ser chamado de bom jogador.",
      "Hong Zicheng"
    ),
    Quote(
      "As capivaradas estão todas ali no tabuleiro, esperando para ser cometidas.",
      "Savielly Tartakower"
    ),
    Quote(
      "Por meio das casas do tabuleiro de xadrez, os indianos explicam a passagem do tempo e das eras, as influências superiores que regem o mundo e os laços que unem o xadrez à alma humana.",
      "Al-Masudi"
    ),
    Quote("Não é hora de jogar xadrez quando a casa está pegando fogo.", "Provérbio italiano"),
    Quote(
      "Você se senta diante do tabuleiro e, de repente, seu coração dispara. Sua mão treme para pegar a peça e movê-la. Mas o que o xadrez ensina é que você deve ficar ali, com calma, e pensar se aquela é mesmo uma boa ideia e se não há outras melhores.",
      "Stanley Kubrick"
    ),
    Quote(
      "Ideias ousadas são como peças de xadrez que avançam: podem ser capturadas, mas também podem dar início a uma partida vencedora.",
      "Johann Wolfgang von Goethe"
    ),
    Quote(
      "De todos os meus livros russos, A Defesa é o que contém e irradia mais “calor”, o que pode parecer estranho, considerando como o xadrez é tido como supremamente abstrato.",
      "Vladimir Nabokov"
    ),
    Quote(
      "De todas as drogas do mundo, o xadrez deve ser, com certeza, a que dá o prazer mais duradouro.",
      "Assiac"
    ),
    Quote(
      "Conhecer a fundo os padrões típicos de mate torna as mais complicadas combinações de sacrifício que levam a eles não só fáceis, mas quase naturais.",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Os problemas de xadrez exigem do compositor as mesmas virtudes que caracterizam toda arte digna desse nome: originalidade, invenção, concisão, harmonia, complexidade e uma esplêndida insinceridade.",
      "Vladimir Nabokov"
    ),
    Quote(
      "Pessoalmente, até anseio pelo dia em que um programa de computador vença o Campeonato Mundial de Xadrez. A humanidade precisa de uma lição de humildade.",
      "Richard Dawkins"
    ),
    Quote(
      "O menino não faz a menor ideia do que é xadrez, e não há futuro algum para ele nessa profissão. (sobre Anatoly Karpov, então com 12 anos)",
      "Mikhail Botvinnik"
    ),
    Quote(
      "À medida que eu os derrubava um a um, minha superioridade logo ficou evidente.",
      "José Raúl Capablanca"
    ),
    Quote(
      "Embora a maioria das pessoas adore ver as partidas dos grandes mestres do ataque, alguns dos jogadores mais bem-sucedidos da história foram os discretos jogadores posicionais. Eles vão sufocando você aos poucos, tirando seu espaço, amarrando suas peças e deixando você praticamente sem nada para fazer!",
      "Yasser Seirawan"
    ),
    Quote(
      "Deve ter havido um tempo em que os homens eram semideuses, ou não teriam conseguido inventar o xadrez.",
      "Gustav Schenk"
    ),
    Quote("O xadrez é, na verdade, noventa e nove por cento cálculo.", "Andrew Soltis"),
    Quote("O xadrez é a ginástica da mente.", "Blaise Pascal"),
    Quote(
      "O jogo de xadrez não é um mero passatempo ocioso; por meio dele se adquirem e se fortalecem várias qualidades muito valiosas da mente, que se tornam hábitos prontos para qualquer ocasião; pois a vida é uma espécie de xadrez.",
      "Benjamin Franklin"
    ),
    Quote("Vencer não é tudo... mas perder não é nada.", "Edmar Mednis"),
    Quote(
      "Veja o Garry Kasparov. Depois de perder, ele invariavelmente ganha a partida seguinte. Simplesmente acaba com o próximo. Isso é algo que precisamos aprender a fazer.",
      "Maurice Ashley"
    ),
    Quote("Falta xadrez na televisão.", "David Letterman"),
    Quote(
      "Evite a multidão. Pense por conta própria, com independência. Seja o jogador, não a peça.",
      "Ralph Charell"
    ),
    Quote(
      "O xadrez é um jogo terrível. Se você não tem centro, seu adversário tem uma posição mais livre. Se você tem centro, aí sim tem com o que se preocupar!",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Qualquer mudança material numa posição só pode acontecer por mate, captura ou promoção de peão.",
      "Cecil Purdy"
    ),
    Quote(
      "Não sabemos ao certo como o jogo foi inventado, embora haja suspeitas. Assim que descobrirmos os culpados, avisaremos.",
      "Bruce Pandolfini"
    ),
    Quote(
      "A batalha pela verdade definitiva nunca será vencida. E é por isso que o xadrez é tão fascinante.",
      "Hans Kmoch"
    ),
    Quote(
      "Ainda sou uma vítima do xadrez. Ele tem toda a beleza da arte, e muito mais. Não pode ser comercializado. Em sua posição social, o xadrez é muito mais puro que a arte.",
      "Marcel Duchamp"
    ),
    Quote("Bendita seja a memória de quem deu ao mundo este jogo imortal.", "A. G. Gardiner"),
    Quote(
      "Na combinação perfeita de xadrez, como num conto de primeira linha, toda a trama e a contratrama devem levar a um desfecho marcante, sem que o interesse diminua até o último instante.",
      "Yates e Winter"
    ),
    Quote("Roque cedo e sempre.", "Rob Sillars"),
    Quote(
      "Acredito que o xadrez possui uma magia que também ajuda na idade avançada. Durante uma partida, a gente esquece o joelho reumático, e outros acontecimentos parecem bem insignificantes diante de uma catástrofe no tabuleiro.",
      "Vlastimil Hort"
    ),
    Quote(
      "O xadrez é um jogo mais altamente simbólico, mas, por isso mesmo, as agressões são representadas nele de maneira ainda mais franca. Provavelmente começou como um jogo de guerra, isto é, a representação de uma batalha em miniatura entre as forças de dois reinos.",
      "Karl Meninger"
    ),
    Quote("Nenhum Grande Mestre de xadrez é normal; eles só diferem no grau de loucura.", "Viktor Korchnoi"),
    Quote("O xadrez é 99 por cento tática.", "Richard Teichmann"),
    Quote("Prefiro ter um peão a ter um dedo.", "Reuben Fine"),
    Quote("A maestria no xadrez consiste, essencialmente, em analisar.", "Mikhail Botvinnik"),
    Quote(
      "Se o seu adversário não pode fazer nada de ativo, não apresse a posição; deixe-o ali, sentado, sofrendo e implorando pelo empate.",
      "Jeremy Silman"
    ),
    Quote(
      "As peças de xadrez são o alfabeto que dá forma aos pensamentos; e esses pensamentos, embora componham um desenho visual no tabuleiro, expressam sua beleza de forma abstrata, como um poema.",
      "Marcel Duchamp"
    ),
    Quote(
      "Examine os lances que golpeiam! Ter bom olho para os golpes é muito mais importante do que conhecer os princípios da estratégia.",
      "Cecil Purdy"
    ),
    Quote("O xadrez é como a vida.", "Boris Spassky"),
    Quote(
      "O xadrez ensina a controlar a empolgação inicial que você sente ao ver algo que parece bom e treina você a pensar com objetividade quando está em apuros.",
      "Stanley Kubrick"
    ),
    Quote("Que o perfeccionista jogue xadrez postal.", "Yasser Seirawan"),
    Quote(
      "Se o xadrez é uma ciência, é a mais inexata delas. Se é uma arte, é exigente demais para ser visto como tal. Se é um esporte, é esotérico demais. Se é um jogo, é exigente demais para ser só um jogo. Se é uma amante, é das mais exigentes. Se é uma paixão, é das mais gratificantes. Se é a vida, é uma vida triste.",
      "Anônimo"
    ),
    Quote(
      "O xadrez é um recurso tolo para fazer gente ociosa acreditar que está fazendo algo muito inteligente, quando está apenas perdendo tempo.",
      "George Bernard Shaw"
    ),
    Quote(
      "Você precisa levar o adversário para uma floresta escura e profunda, onde 2+2=5 e a trilha de saída só tem largura para um.",
      "Mikhail Tal"
    ),
    Quote(
      "Sinto-me como uma peça numa partida de xadrez quando o adversário diz a respeito dela: essa peça não pode ser movida.",
      "Søren Kierkegaard"
    ),
    Quote(
      "Quando a sua casa está pegando fogo, você não vai se preocupar com os vizinhos. Ou, como dizemos no xadrez, se o seu rei está sob ataque, você não se preocupa em perder um peão na ala da dama.",
      "Garry Kasparov"
    ),
    Quote(
      "O homem é uma criatura frívola e enganosa e, como o enxadrista, se importa mais com o processo de alcançar o objetivo do que com o objetivo em si.",
      "Fiódor Dostoiévski"
    ),
    Quote(
      "Quando me perguntaram: “Como é que você escolhe lances melhores que os dos seus adversários?”, respondi: “Fico muito feliz que tenha perguntado, porque a resposta é bem simples. Eu penso nos meus próprios lances e faço meu adversário pensar nos dele.”",
      "Alexander Alekhine"
    ),
    Quote("A desconfiança é a característica mais necessária ao enxadrista.", "Siegbert Tarrasch"),
    Quote(
      "Qual é o objetivo de jogar um gambito? Ganhar a fama de jogador ousado ao preço de perder a partida.",
      "Siegbert Tarrasch"
    ),
    Quote("Os peões são a alma deste jogo; só eles formam o ataque e a defesa.", "François-André Philidor"),
    Quote("Pelo menos no xadrez, os corajosos herdarão a terra.", "Edmar Mednis"),
    Quote(
      "Há duas classes de homens: os que se contentam em ceder às circunstâncias e jogam uíste, e os que procuram controlar as circunstâncias e jogam xadrez.",
      "Mortimer Collins"
    ),
    Quote(
      "O tático precisa saber o que fazer quando há algo a fazer; o estrategista precisa saber o que fazer quando não há nada a fazer.",
      "Savielly Tartakower"
    ),
    Quote("Todo enxadrista deveria ter um hobby.", "Savielly Tartakower"),
    Quote(
      "Joguei xadrez com ele e às vezes o teria vencido, só que ele sempre voltava o último lance e dava outro rumo à partida.",
      "Mark Twain"
    ),
    Quote("No xadrez, como na vida, a felicidade de hoje pode ser o veneno de amanhã.", "Assiac"),
    Quote(
      "Você pode aprender muito mais com uma partida que perde do que com uma que ganha. Será preciso perder centenas de partidas antes de se tornar um bom jogador.",
      "José Raúl Capablanca"
    ),
    Quote("A maneira como um homem joga xadrez revela toda a sua natureza.", "Stanley Ellin"),
    Quote("Você só pode ficar bom em xadrez se amar o jogo.", "Bobby Fischer"),
    Quote("Quem volta um lance no xadrez é capaz de bater uma carteira.", "Richard Fenton"),
    Quote(
      "Quem não vê outro objetivo no jogo além de dar mate no adversário nunca se tornará um bom enxadrista.",
      "Max Euwe"
    ),
    Quote("No blitz, o cavalo é mais forte que o bispo.", "Vlastimil Hort"),
    Quote("O xadrez é um jogo de luta puramente intelectual e que inclui o acaso.", "Richard Réti"),
    Quote("O xadrez é um mar em que um mosquito pode beber e um elefante pode se banhar.", "Provérbio hindu"),
    Quote("Os finais de peões são para o xadrez o que a tacada final é para o golfe.", "Cecil Purdy"),
    Quote("O xadrez abre e enriquece a sua mente.", "Saudin Robovic"),
    Quote("O peão isolado espalha melancolia por todo o tabuleiro.", "Aron Nimzowitsch"),
    Quote(
      "Para mim, xadrez é vida, e cada partida é como uma vida. Todo enxadrista vive muitas vidas em uma só.",
      "Eduard Gufeld"
    ),
    Quote(
      "O xadrez é uma ótima maneira de as crianças construírem a autoimagem e a autoestima.",
      "Saudin Robovic"
    ),
    Quote("Se um governante não entende de xadrez, como pode governar um reino?", "Rei Cosroes II"),
    Quote("O xadrez é um banho frio para a mente.", "Sir John Simon"),
    Quote(
      "Ter sucesso no xadrez permite descobrir a própria personalidade. É isso que eu quero para as crianças a quem ensino.",
      "Saudin Robovic"
    ),
    Quote(
      "O xadrez é tão inspirador que não acredito que um bom jogador seja capaz de ter um mau pensamento durante a partida.",
      "Wilhelm Steinitz"
    ),
    Quote("Você é, para mim, a dama em d8, e eu sou o peão em d7!!", "Eduard Gufeld"),
    Quote(
      "Jogando xadrez, portanto, podemos aprender: primeiro, a previdência; segundo, a circunspecção; terceiro, a cautela. E, por fim, aprendemos com o xadrez o hábito de não desanimar diante das más aparências do momento, o hábito de esperar por uma oportunidade favorável e o de perseverar na busca de recursos.",
      "Benjamin Franklin"
    ),
    Quote("Prefiro perder uma partida realmente boa a ganhar uma ruim.", "David Levy"),
    Quote("A captura do rei adversário é o objetivo final do jogo, mas não o primeiro.", "Wilhelm Steinitz"),
    Quote(
      "Quando jogo de brancas, ganho porque estou de brancas; quando jogo de pretas, ganho porque sou Bogoljubov.",
      "Efim Bogoljubov"
    ),
    Quote("Todo peão é uma dama em potencial.", "James Mason"),
    Quote(
      "O xadrez é, na essência, um jogo; na forma, uma arte; e, na execução, uma ciência.",
      "Barão von der Lasa"
    ),
    Quote("Nenhum preço é alto demais pelo escalpo do rei inimigo.", "Alexander Koblents"),
    Quote(
      "Na vida, como no xadrez, os nossos próprios peões nos bloqueiam o caminho. A riqueza, o conforto, o lazer, os filhos e os livros de um homem, que deveriam ajudá-lo a vencer, com mais frequência lhe dão xeque-mate.",
      "Charles Buxton"
    ),
    Quote(
      "O xadrez faz parte da cultura e, se uma cultura está em declínio, o xadrez também declinará.",
      "Mikhail Botvinnik"
    ),
    Quote(
      "Um bom sacrifício não é necessariamente correto, mas deixa o adversário atordoado e confuso.",
      "Rudolf Spielmann"
    ),
    Quote(
      "O xadrez, como qualquer atividade criativa, só pode existir graças aos esforços conjuntos de quem tem talento criador e de quem tem a capacidade de organizar o trabalho criativo.",
      "Mikhail Botvinnik"
    ),
    Quote("Um lance ruim anula quarenta bons.", "I. A. Horowitz"),
    Quote(
      "Coloque o conteúdo da caixa de xadrez num chapéu, sacuda com força, despeje sobre o tabuleiro de uma altura de sessenta centímetros e você terá o estilo de Steinitz.",
      "H. E. Bird"
    ),
    Quote(
      "Nunca na vida joguei a Defesa Francesa, que é a mais monótona de todas as aberturas.",
      "Wilhelm Steinitz"
    ),
    Quote("Os peões nascem livres, mas por toda parte estão acorrentados.", "Rick Kennedy"),
    Quote(
      "O que você deve procurar não é um lance, nem mesmo o melhor lance, mas um plano realizável.",
      "Eugene Znosko-Borovsky"
    ),
    Quote("Quem diz que entende de xadrez não entende nada.", "Robert Hübner"),
    Quote("O bom ataque e a boa defesa começam, ambos, com um bom desenvolvimento.", "Bruce A. Moon"),
    Quote(
      "Botvinnik tentou tirar o mistério do xadrez, sempre relacionando-o a situações da vida comum. Ele dizia que o xadrez é um típico problema inexato, parecido com os que as pessoas precisam resolver o tempo todo no dia a dia.",
      "Garry Kasparov"
    ),
    Quote("Um bom jogador sempre tem sorte.", "José Raúl Capablanca"),
    Quote(
      "A marca de um grande mestre é a capacidade de ganhar uma partida ganha de forma rápida e indolor.",
      "Irving Chernev"
    ),
    Quote(
      "Um desses lancezinhos modestos pode incomodar mais o seu adversário do que a maior das ameaças.",
      "Siegbert Tarrasch"
    ),
    Quote("Viva, perca e aprenda a vencer observando o seu adversário.", "Amber Steenbock"),
    Quote("Quanto mais envelheço, mais valorizo os peões.", "Paul Keres"),
    Quote("Tudo está em constante mudança, e isso inclui o mundo do xadrez.", "Mikhail Botvinnik"),
    Quote("A beleza de um lance não está na aparência, mas no pensamento por trás dele.", "Aron Nimzowitsch"),
    Quote("Meu Deus, Bobby Fischer joga com tanta simplicidade!", "Alexei Suetin"),
    Quote("Você não precisa jogar bem; basta ajudar o adversário a jogar mal.", "Genrikh Chepukaitis"),
    Quote(
      "É difícil jogar contra a teoria de Einstein. (sobre sua primeira derrota para Fischer)",
      "Mikhail Tal"
    ),
    Quote("A única coisa que os enxadristas têm em comum é o xadrez.", "Lodewijk Prins"),
    Quote("Bobby simplesmente solta as peças, e elas caem nas casas certas.", "Miguel Najdorf"),
    Quote(
      "Precisamos garantir que o xadrez não fique como uma língua morta: muito interessante, mas para um grupo muito pequeno.",
      "Sytze Faber"
    ),
    Quote("A paixão por jogar xadrez é uma das mais inexplicáveis do mundo.", "H. G. Wells"),
    Quote(
      "O xadrez é tão interessante em si mesmo que dispensa a perspectiva de lucro para atrair jogadores; por isso, nunca é jogado a dinheiro.",
      "Benjamin Franklin"
    ),
    Quote(
      "A enorme resistência mental, sem a qual nenhum enxadrista pode existir, estava tão tomada pelo xadrez que ele nunca conseguia libertar a mente desse jogo.",
      "Albert Einstein"
    ),
    Quote("Hoje em dia, se você não é Grande Mestre aos 14 anos, pode esquecer.", "Viswanathan Anand"),
    Quote(
      "Você percebe que Fischer quase nunca tem peças ruins? Ele as troca, e as peças ruins ficam com os adversários.",
      "Yuri Balashov"
    ),
    Quote("É sempre melhor sacrificar as peças do adversário.", "Savielly Tartakower"),
    Quote(
      "No xadrez, tal como é jogado pelos mestres, o acaso está praticamente eliminado.",
      "Emanuel Lasker"
    ),
    Quote(
      "Você sabe que vai perder. Mesmo quando eu estava em vantagem, sabia que ia perder. (sobre jogar contra Fischer)",
      "Andrew Soltis"
    ),
    Quote(
      "Não jogo mais com você. Você ofendeu meu amigo! (a um adversário que xingou a si mesmo por causa de uma capivarada)",
      "Miguel Najdorf"
    ),
    Quote(
      "Sabe, camarada Pachman, eu não gosto de ser ministro; preferiria jogar xadrez como você.",
      "Che Guevara"
    ),
    Quote(
      "Começava a parecer que você estava jogando contra o próprio xadrez. (sobre jogar contra Bobby Fischer)",
      "Walter Shipman"
    ),
    Quote(
      "Quando você joga com Bobby, a questão não é se vai ganhar ou perder. A questão é se vai sobreviver.",
      "Boris Spassky"
    ),
    Quote("Quando você não faz a menor ideia do que fazer, é hora de entrar em pânico.", "John van der Wiel"),
    Quote("Nós gostamos de pensar.", "Garry Kasparov"),
    Quote("Combinações deslumbrantes são para muitos; manobrar a madeira é para poucos.", "Georg Kieninger"),
    Quote("Em posições complicadas, Bobby Fischer não precisava ter medo de quase ninguém.", "Paul Keres"),
    Quote(
      "Para mim estava claro que o ponto vulnerável do Grande Mestre americano (Bobby Fischer) eram as posições de dois gumes, instáveis e irracionais, nas quais ele muitas vezes não conseguia encontrar a vitória, mesmo em posição ganha.",
      "Efim Geller"
    ),
    Quote(
      "Adoro todas as posições. Dê-me uma partida posicional difícil, e eu a jogo. Mas posições totalmente ganhas, essas eu não suporto.",
      "Hein Donner"
    ),
    Quote(
      "Nas mãos de Fischer, uma pequena vantagem teórica vale tanto quanto uma dama a mais.",
      "Isaac Kashdan"
    ),
    Quote(
      "O atual estado mental de Bobby Fischer é mesmo uma tragédia. Um dos maiores enxadristas do mundo: o orgulho e a tristeza do xadrez americano.",
      "Frank Brady"
    ),
    Quote("Fischer é uma tragédia do xadrez americano comparável a Morphy e Pillsbury.", "Mig Greengard"),
    Quote("Em matéria de xadrez, bobagem era a última coisa que interessava a Fischer.", "Elie Agur"),
    Quote("Fischer é o jogador mais forte do mundo. Na verdade, o mais forte que já existiu.", "Larry Evans"),
    Quote("Se você não tem medo de Spassky, então eu acabei de eliminar o fator dinheiro.", "Jim Slater"),
    Quote("Acho que se espera certa dose de temperamento dos gênios do xadrez.", "Ron Gross"),
    Quote(
      "Fischer sacrificou praticamente tudo o que a maioria de nós, fracotes (para usar o termo dele), valoriza, respeita e preza, em nome de um engenhoso e muitas vezes belo jogo de tabuleiro, pelo privilégio ambivalente de ser o seu maior mestre.",
      "Paul Kollar"
    ),
    Quote(
      "O xadrez de Fischer era sempre afiadíssimo, racional e brilhante. Um dos melhores de todos os tempos.",
      "Dave Regis"
    ),
    Quote("Fischer queria dar aos russos uma dose do próprio remédio.", "Larry Evans"),
    Quote(
      "Com ou sem o título, Bobby Fischer foi, sem dúvida, o maior jogador do seu tempo.",
      "Burt Hochberg"
    ),
    Quote(
      "Fischer é completamente natural. Não representa papel nenhum. É como uma criança. Muito, muito simples.",
      "Zita Rajcsanyi"
    ),
    Quote("Spassky não vai se deixar abalar por Fischer.", "Mike Goodall"),
    Quote(
      "Aos 15 anos ele já era Grande Mestre, um recorde na época, e sua luta para chegar ao topo foi o pano de fundo de todos os grandes eventos de xadrez dos anos 1960.",
      "Tim Harding"
    ),
    Quote(
      "Fischer, que pode ou não ser completamente maluco, tem todo o direito de estar horrorizado.",
      "Jeremy Silman"
    ),
    Quote(
      "Quando perguntei a Fischer por que ele não tinha feito certo lance em nossa partida, ele respondeu: “Ora, você riu quando eu o anotei!”",
      "Mikhail Tal"
    ),
    Quote("Eu vejo um lance à frente... o melhor!", "Siegbert Tarrasch"),
    Quote("Fischer prefere entrar sozinho na história do xadrez.", "Miguel Najdorf"),
    Quote(
      "Bobby é a celebridade mais incompreendida e mais citada errado sobre a face da Terra.",
      "Yasser Seirawan"
    ),
    Quote(
      "Quando você não souber o que jogar, espere que uma ideia ocorra ao adversário. Pode ter certeza de que essa ideia estará errada.",
      "Siegbert Tarrasch"
    ),
    Quote("Não há remorso como o remorso do xadrez.", "H. G. Wells"),
    Quote(
      "Por essa medida (a distância entre Fischer e seus contemporâneos), eu o considero o maior campeão mundial.",
      "Garry Kasparov"
    ),
    Quote(
      "Pela beleza de suas partidas, pela clareza de seu jogo e pelo brilho de suas ideias, Fischer fez de si um artista da mesma estatura de Brahms, Rembrandt e Shakespeare.",
      "David Levy"
    ),
    Quote(
      "Muitos enxadristas ficaram surpresos quando, depois da partida, Fischer explicou calmamente: “Eu já tinha analisado essa possibilidade”, numa posição que eu julgava impossível de prever desde a abertura.",
      "Mikhail Tal"
    ),
    Quote(
      "De repente ficou óbvio para mim que, na minha análise, eu não tinha visto o que Fischer encontrou no tabuleiro com a maior facilidade.",
      "Mikhail Botvinnik"
    ),
    Quote("O rei é uma peça de combate. Use-o!", "Wilhelm Steinitz"),
    Quote("Bobby Fischer é o maior gênio do xadrez de todos os tempos!", "Alexander Kotov"),
    Quote(
      "As leis do xadrez não permitem a livre escolha: você tem de jogar, queira ou não.",
      "Emanuel Lasker"
    ),
    Quote(
      "Jogadores de primeira classe perdem para jogadores de segunda porque os de segunda às vezes jogam uma partida de primeira.",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Bobby é o melhor enxadrista que este país já produziu. Sua memória para os lances, seu brilho para imaginar combinações e sua feroz determinação de vencer são impressionantes.",
      "John Collins"
    ),
    Quote(
      "Depois de uma abertura ruim, há esperança no meio-jogo. Depois de um meio-jogo ruim, há esperança no final. Mas, quando você chega ao final, a hora da verdade chegou.",
      "Edmar Mednis"
    ),
    Quote(
      "Os pontos fracos, ou buracos, na posição do adversário devem ser ocupados por peças, não por peões.",
      "Siegbert Tarrasch"
    ),
    Quote("Só há uma coisa que Fischer faz no xadrez sem prazer: perder!", "Boris Spassky"),
    Quote("Bobby Fischer é o maior enxadrista que já existiu.", "Ken Smith"),
    Quote(
      "Até aqui, as brancas seguiram análises bem conhecidas. Mas agora cometem um erro fatal: começam a usar a própria cabeça.",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Fischer era um mestre da clareza e um rei do posicionamento engenhoso. Os adversários viam para onde ele estava indo, mas eram impotentes para detê-lo.",
      "Bruce Pandolfini"
    ),
    Quote(
      "Nenhum outro mestre tem uma vontade de vencer tão formidável. No tabuleiro, ele irradia perigo, e até os adversários mais fortes tendem a ficar paralisados, como coelhos que farejam uma pantera. Até as fraquezas dele são perigosas.",
      "Especialista alemão anônimo"
    ),
    Quote(
      "As brancas perderam porque não se lembraram da continuação certa e tiveram de inventar os lances por conta própria.",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Não só prevejo o triunfo dele sobre Botvinnik como vou além: ele provavelmente será o maior enxadrista que já existiu.",
      "John Collins"
    ),
    Quote("Considero Fischer um dos maiores especialistas em aberturas de todos os tempos.", "Keith Hayward"),
    Quote(
      "Gosto de dizer que Bobby Fischer foi o maior jogador de todos os tempos. Mas o que fez dele um gênio foi a capacidade de misturar o frescor e o pragmatismo americanos com as ideias russas sobre estratégia.",
      "Bruce Pandolfini"
    ),
    Quote(
      "Neste momento, Fischer está simplesmente um nível acima de todos os melhores enxadristas do mundo.",
      "John Jacobs"
    ),
    Quote("Sempre sinto uma leve pena do homem que não conhece o xadrez.", "Siegbert Tarrasch"),
    Quote(
      "Nunca houve um enxadrista com um conhecimento tão completo das sutilezas do jogo e uma vontade de vencer tão absolutamente indomável. Acho que Bobby é o maior jogador que já existiu.",
      "Lisa Lane"
    ),
    Quote("Quem captura o peão do cavalo da dama vai dormir na rua.", "Anônimo"),
    Quote(
      "Tive dor de dente durante a primeira partida. Na segunda, tive dor de cabeça. Na terceira, foi um ataque de reumatismo. Na quarta, eu não estava me sentindo bem. E na quinta? Ora, será que é preciso ganhar todas as partidas?",
      "Siegbert Tarrasch"
    ),
    Quote("O estômago é uma parte essencial do mestre de xadrez.", "Bent Larsen"),
    Quote(
      "Não sou uma pessoa materialista, no sentido de que não sofro com a falta nem com a perda de dinheiro. Não lamento a ausência de bens mundanos. Porque o xadrez é uma forma de ser tão materialista quanto eu quiser sem ter de vender a alma.",
      "Jamie Walter Adams"
    ),
    Quote(
      "Isto não são peças, são homens! Cada homem que entrar na linha de fogo será um a menos no seu exército para lutar por você. Valorize cada soldado e use-o com sabedoria; não o jogue aos cães, pois ele está ali para servir ao seu rei.",
      "Jamie Walter Adams"
    ),
    Quote("O xadrez não é um jogo de velocidade; é um jogo de diálogo por meio de ações.", "Matt Selman"),
    Quote("A vida, como o xadrez, é saber fazer o lance certo na hora certa.", "Kaleb Rivera"),
    Quote("Vamos lá, Harry!", "Simon Williams"),
    Quote(
      "Algumas pessoas acham que, se o adversário joga uma bela partida, tudo bem perder. Eu não. É preciso ser implacável.",
      "Magnus Carlsen"
    ),
    Quote("É um daqueles tipos de posição em que ele tem peças em casas.", "John ~ZugAddict~ Chernoff"),
    Quote("Pelo lado bom, não tenho mais nenhuma peça para perder.", "John ~ZugAddict~ Chernoff"),
    Quote(
      "Tática... a tática é sua amiga. Mas é uma amiga esquisita, que faz coisas estranhas.",
      "John ~ZugAddict~ Chernoff"
    ),
    Quote(
      "Você não pode capturar o peão, porque aí o outro vira dama. Tipo os poderes dos Supergêmeos.",
      "John ~ZugAddict~ Chernoff"
    ),
    Quote(
      "A maioria dos deuses joga dados, mas o Destino joga xadrez, e você só descobre tarde demais que ele estava usando duas damas o tempo todo.",
      "Terry Pratchett"
    ),
    Quote(
      "O xadrez atômico é igualzinho ao xadrez normal, só que você está explodindo, tudo está explodindo e você está num inferno de balas.",
      "Unihedron 0"
    ),
    Quote(
      "Numa troca, a questão principal nem sempre é o valor das peças trocadas, mas o que fica no tabuleiro.",
      "Dan Heisman"
    ),
    Quote(
      "Detesto os finais. Uma partida bem jogada deve estar praticamente decidida no meio-jogo.",
      "David Janowski"
    ),
    Quote(
      "Muitos homens, muitos estilos; o que é o estilo no xadrez senão a expressão intangível da vontade de vencer?",
      "Aron Nimzowitsch"
    ),
    Quote("Nunca jogue pela vitória, nunca jogue pelo empate: apenas jogue xadrez!", "Alexander Khalifman"),
    Quote(
      "No xadrez, o conhecimento é algo muito passageiro. Muda tão rápido que até um simples escorregão do mouse às vezes altera a avaliação.",
      "Viswanathan Anand"
    ),
    Quote(
      "Ter boas estratégias no xadrez costuma ser um bom indício de que se tem foco na vida.",
      "Martin Dansky"
    ),
    Quote(
      "O xadrez é um jogo infinitamente complexo, que pode ser jogado de maneiras infinitamente numerosas e variadas.",
      "Vladimir Kramnik"
    ),
    Quote(
      "Xadrez: é como o álcool. É uma droga. Preciso controlá-lo, ou ele pode me dominar.",
      "Charles Krauthammer"
    ),
    Quote(
      "Tirar conclusões gerais sobre as suas principais fraquezas pode ser um grande estímulo para continuar crescendo.",
      "Alexander Kotov"
    ),
    Quote(
      "O bom do xadrez é que, com muita frequência, os melhores lances são os mais bonitos. A beleza da lógica.",
      "Boris Gelfand"
    ),
    Quote(
      "Todo jogador experiente sabe como uma mudança no caráter do jogo influencia o seu estado psicológico.",
      "Garry Kasparov"
    ),
    Quote("Seja um crítico severo das suas próprias vitórias.", "Vasilios Kotronias"),
    Quote(
      "Os bons jogadores desenvolvem um instinto tático, uma percepção do que é possível ou provável e do que não vale a pena calcular.",
      "Samuel Reshevsky"
    ),
    Quote(
      "A falta de paciência é provavelmente o motivo mais comum para perder uma partida ou empatar partidas que deveriam ter sido ganhas.",
      "Bent Larsen"
    ),
    Quote(
      "O plano de uma partida segue linhas posicionais; a decisão, em regra, vem por meio de combinações.",
      "Richard Réti"
    ),
    Quote(
      "A coisa mais importante da vida é acreditar em si mesmo, não importa o que os outros digam.",
      "Hikaru Nakamura"
    ),
    Quote(
      "Quem ataca pode às vezes se arrepender de lances ruins, mas é muito pior se arrepender para sempre de uma oportunidade que deixou passar.",
      "Garry Kasparov"
    ),
    Quote("Minha vitória favorita é aquela em que nem dá para saber onde o adversário errou.", "Peter Leko"),
    Quote("Vença com elegância, perca com dignidade.", "Susan Polgar"),
    Quote(
      "E os peões também são peças tão fascinantes... tão pequenos, quase insignificantes, e mesmo assim podem derrubar reis.",
      "Lavie Tidhar"
    ),
    Quote("O lance está ali, mas é preciso enxergá-lo.", "Savielly Tartakower"),
    Quote(
      "Os reis são uma boa metáfora do ser humano: totalmente limitados pelas regras do jogo, indefesos contra o bombardeio que vem de todos os lados, capazes apenas de escapar do desastre por algum tempo, dando um passo em qualquer direção.",
      "Jennifer duBois"
    ),
    Quote(
      "Se o xadrez é uma arte, Alekhine. Se o xadrez é uma ciência, Capablanca. Se o xadrez é uma luta, Lasker. (sobre quem considerava o melhor jogador)",
      "Savielly Tartakower"
    ),
    Quote("O xadrez é uma boa amante, mas um mau senhor.", "Gerald Abrahams"),
    Quote("Muitas vezes faço um lance que eu mesmo sei refutar.", "Bent Larsen"),
    Quote("Primeiro restringir, depois bloquear e, por fim, destruir.", "Aron Nimzowitsch"),
    Quote(
      "Se não souber o que fazer, encontre a sua pior peça e procure uma casa melhor para ela.",
      "Gerard Schwarz"
    ),
    Quote(
      "Os jogadores que torcem o nariz para o xadrez de um minuto não estão vendo o quadro completo. Não deveriam se preocupar com os erros a mais que vão cometer: deveriam esfregar as mãos de alegria pensando em todos os erros que os adversários vão cometer.",
      "Hikaru Nakamura"
    ),
    Quote(
      "Uma partida de xadrez se divide em três etapas: a primeira, quando você espera ter vantagem; a segunda, quando acredita ter vantagem; e a terceira... quando sabe que vai perder!",
      "Savielly Tartakower"
    ),
    Quote(
      "Um sacrifício de dama, mesmo quando é bastante óbvio, sempre alegra o coração de quem ama o xadrez.",
      "Savielly Tartakower"
    ),
    Quote(
      "Uma partida de xadrez é, afinal, uma luta em que se devem aproveitar todos os fatores possíveis e em que conhecer as qualidades e os defeitos do adversário é da maior importância.",
      "Emanuel Lasker"
    ),
    Quote("Um enxadrista nunca tem um infarto numa posição boa.", "Bent Larsen"),
    Quote("Um computador me venceu no xadrez, mas não foi páreo para mim no kickboxing.", "Emo Phillips"),
    Quote(
      "Uma atração precoce pelos estudos compostos teve papel considerável na formação do meu estilo.",
      "Vasily Smyslov"
    ),
    Quote("O espírito derrotista leva inevitavelmente ao desastre.", "Eugene Znosko-Borovsky"),
    Quote(
      "Pode-se conseguir o empate não só repetindo lances, mas também com um único lance fraco.",
      "Savielly Tartakower"
    ),
    Quote(
      "Um empate pode ser o resultado belo e lógico de ótimos ataques e defesas; e o público deveria apreciar essas partidas, ao contrário, claro, dos empates por medo e preguiça.",
      "Bent Larsen"
    ),
    Quote(
      "Um gambito nunca vira pura rotina enquanto você tiver medo de perder o final de rei e peões!",
      "Bent Larsen"
    ),
    Quote("Um grande enxadrista sempre tem uma memória muito boa.", "Leonid Shamkovich"),
    Quote("Um final de cavalos é, na verdade, um final de peões.", "Mikhail Botvinnik"),
    Quote(
      "O escorpião macho é morto a ferroadas depois do acasalamento. No xadrez, a poderosa dama muitas vezes faz o mesmo com o rei, sem lhe dar a satisfação de um amante.",
      "Gregor Piatigorsky"
    ),
    Quote(
      "Um peão separado de seus companheiros raramente ou nunca fará fortuna.",
      "François-André Philidor"
    ),
    Quote("Faz-se um plano para alguns lances apenas, não para a partida inteira.", "Reuben Fine"),
    Quote(
      "Na abertura ou no meio-jogo, o jogador às vezes pode se dar ao luxo de um lance impreciso, ou até de um erro claro, sem necessariamente ficar em posição perdida. No final... um erro pode ser decisivo, e raramente temos uma segunda chance.",
      "Paul Keres"
    ),
    Quote(
      "Um verdadeiro sacrifício envolve uma mudança radical no caráter da partida, que não pode ser feita sem visão, fantasia e disposição para arriscar.",
      "Leonid Shamkovich"
    ),
    Quote(
      "Um esporte, uma luta por resultados e uma briga por prêmios. Acho que a discussão sobre “xadrez é ciência ou xadrez é arte” já não cabe mais. O objetivo do xadrez moderno é alcançar um resultado.",
      "Alexander Morozevich"
    ),
    Quote(
      "Um jogador forte precisa de apenas alguns minutos de reflexão para chegar ao cerne do conflito. Você vê a solução imediatamente e, meia hora depois, apenas se convence de que a intuição não o enganou.",
      "David Bronstein"
    ),
    Quote(
      "A vitória dá uma sensação de autoafirmação, e o sucesso, uma sensação de autoexpressão, mas só uma harmonização sensata desses impulsos pode trazer conquistas realmente grandes no xadrez.",
      "Oleg Romanishin"
    ),
    Quote(
      "Acima de tudo, antes de competir, o jogador deve cuidar da saúde, pois, se estiver com a saúde abalada, não pode esperar sucesso. Nesse sentido, o melhor de todos os tônicos são 15 a 20 dias ao ar livre, no campo.",
      "Mikhail Botvinnik"
    ),
    Quote(
      "Segundo grandes jogadores de ataque como Bronstein e Tal, a maioria das combinações é inspirada pela lembrança que o jogador tem de partidas anteriores.",
      "Pal Benko"
    ),
    Quote(
      "Depois que ganhei o título, fui confrontado com o mundo real. As pessoas já não se comportam com naturalidade: a hipocrisia está por toda parte.",
      "Boris Spassky"
    ),
    Quote(
      "Depois de muita discussão na literatura soviética sobre a definição correta de combinação, decidiu-se que, do ponto de vista metódico, o melhor era adotar esta: combinação é uma variante forçada com sacrifício.",
      "Alexander Kotov"
    ),
    Quote(
      "Aceitar empates no meio-jogo, em posição igual ou não, tira de você a oportunidade de praticar os finais, e o final é provavelmente o que você mais precisa praticar.",
      "Pal Benko"
    ),
    Quote(
      "Todos os mestres de xadrez já jogaram alguma vez uma partida magnífica e depois a perderam por um erro bobo, talvez no apuro de tempo, e pode até parecer injusto que todas as suas belas ideias não recebam outro reconhecimento além de um zero na tabela do torneio.",
      "Bent Larsen"
    ),
    Quote(
      "Todo enxadrista sabe o que é uma combinação. Quer a faça, quer seja vítima dela, quer leia a respeito, ela se destaca do resto da partida e desperta admiração.",
      "Eugene Znosko-Borovsky"
    ),
    Quote("Todas as concepções do jogo de xadrez têm uma base geométrica.", "Eugene Znosko-Borovsky"),
    Quote(
      "Todas as linhas de jogo que levam ao aprisionamento do bispo devem ser condenadas por princípio. (sobre a Ruy López fechada)",
      "Siegbert Tarrasch"
    ),
    Quote("Tudo o que importa no tabuleiro são os bons lances.", "Bobby Fischer"),
    Quote(
      "Tudo o que agora parece se interpor entre Nigel e a perspectiva da coroa mundial é o infeliz fato de que o destino o trouxe a este mundo apenas dois anos depois de Kasparov.",
      "Garry Kasparov (comentário profético, em 1987)"
    ),
    Quote(
      "Junto com a minha aposentadoria do xadrez, parece que o trabalho analítico também se foi.",
      "Mikhail Botvinnik"
    ),
    Quote(
      "Embora em geral se considere que o cavalo tem a mesma força do bispo, este é um pouco mais forte na maioria dos casos em que os dois se enfrentam.",
      "José Raúl Capablanca"
    ),
    Quote(
      "Amberley era excelente no xadrez: sinal, Watson, de uma mente ardilosa.",
      "Sir Arthur Conan Doyle"
    ),
    Quote(
      "Os americanos realmente não sabem muito sobre xadrez. Mas acho que, quando eu vencer Spassky, vão se interessar mais pelo jogo. Os americanos gostam de vencedores.",
      "Bobby Fischer"
    ),
    Quote(
      "Entre os grandes mestres de elite, a Holandesa é uma defesa rara, o que é um bom motivo para jogá-la! Muitos adversários não a estudaram a fundo, e a teoria, baseada num pequeno número de partidas “confiáveis”, deve ser bem pouco confiável.",
      "Bent Larsen"
    ),
    Quote(
      "Um fato divertido: até onde me lembro, jogando a Ruy López, nunca na vida tive de enfrentar o Ataque Marshall!",
      "Anatoly Karpov"
    ),
    Quote(
      "Uma novidade não precisa ser especialmente engenhosa, mas precisa ser bem trabalhada.",
      "Paul Keres"
    ),
    Quote("Um peão isolado espalha melancolia por todo o tabuleiro.", "Savielly Tartakower"),
    Quote(
      "A análise é uma oportunidade brilhante de treinamento: é justamente nela que se cultivam a capacidade de trabalho, a perseverança e a resistência, qualidades que, na verdade, são tão necessárias ao enxadrista quanto ao maratonista.",
      "Lev Polugaevsky"
    ),
    Quote(
      "A análise, quando feita com a concentração total das próprias forças, forma e completa o enxadrista.",
      "Lev Polugaevsky"
    ),
    Quote(
      "Quem quiser aprender a jogar bem xadrez deve conhecer a fundo o jogo nas posições em que os lados fizeram roques opostos.",
      "Alexander Kotov"
    ),
    Quote(
      "Fora os erros diretos, nada é mais desastroso do que o jogo de rotina, cujo objetivo é o desenvolvimento mecânico.",
      "Alexei Suetin"
    ),
    Quote(
      "Assim como Rousseau não conseguia compor sem o seu gato ao lado, eu não consigo jogar xadrez sem o meu bispo do rei. Na ausência dele, o jogo para mim fica sem vida e vazio. Falta o fator vitalizante, e não consigo conceber nenhum plano de ataque.",
      "Siegbert Tarrasch"
    ),
    Quote(
      "Um enxadrista precisa ser capaz de controlar os sentimentos; precisa ser frio como uma máquina.",
      "Levon Aronian"
    ),
    Quote(
      "Em regra, os finais de peões têm caráter forçado e podem ser calculados até a conclusão.",
      "Mark Dvoretsky"
    ),
    Quote(
      "Em regra, os chamados sacrifícios “posicionais” são considerados mais difíceis e, portanto, mais dignos de elogio do que aqueles baseados exclusivamente no cálculo exato das possibilidades táticas.",
      "Alexander Alekhine"
    ),
    Quote(
      "Em regra, quanto mais erros há numa partida, mais memorável ela fica, porque você sofreu e se preocupou com cada erro diante do tabuleiro.",
      "Viktor Korchnoi"
    ),
    Quote(
      "Enquanto meu adversário ainda não rocou, a cada lance eu procuro um pretexto para uma ofensiva. Mesmo quando percebo que o rei não está em perigo.",
      "Mikhail Tal"
    ),
    Quote(
      "Com frequência, sua estratégia consiste em sufocar a atividade das pretas e depois vencer no final, graças à sua estrutura de peões superior.",
      "Neil McDonald"
    ),
    Quote("Ataque! Ataque sempre!", "Adolf Anderssen"),
    Quote("Evitar erros é o começo, assim como é o fim, da maestria no xadrez.", "Eugene Znosko-Borovsky"),
    Quote(
      "Barcza é o jogador mais versátil na abertura. Às vezes joga g2-g3 no primeiro lance, às vezes no segundo, às vezes no terceiro e às vezes só no quarto.",
      "atribuída a Harry Golombek"
    ),
    Quote("Antes de Geller, nós não entendíamos a Defesa Índia do Rei.", "Mikhail Botvinnik"),
    Quote(
      "Fora daqui, cavaleiro ignorante e insolente! Nem mesmo no xadrez se pode capturar um rei.",
      "Rei Luís VI (atribuída; teria dito isso a um cavaleiro em 1110, depois de quase ser capturado por forças inimigas)"
    ),
    Quote("A casa d5 das pretas é fraca demais.", "Ulf Andersson (sobre a Variante do Dragão)"),
    Quote("O blitz mata as suas ideias.", "Bobby Fischer"),
    Quote(
      "Bobby Fischer começava cada partida com uma grande vantagem: depois da abertura, tinha gastado menos tempo que o adversário e, portanto, tinha mais tempo disponível depois. O principal motivo de ele nunca ter passado por sérios apuros de tempo era que seu jogo rápido na abertura simplesmente deixava tempo suficiente para o meio-jogo.",
      "Edmar Mednis"
    ),
    Quote(
      "Livros sobre aberturas há em abundância; tampouco faltam obras sobre finais; mas os que tratam do meio-jogo podem ser contados nos dedos de uma mão.",
      "Harry Golombek"
    ),
    Quote(
      "Boris Vasilievich foi o único jogador de elite da sua geração que jogou gambitos regularmente e sem medo... em 30 anos, não perdeu uma única partida com o Gambito do Rei, e entre os derrotados havia muitos jogadores fortes de todas as gerações, de Averbakh, Bronstein e Fischer a Seirawan.",
      "Garry Kasparov"
    ),
    Quote(
      "Botvinnik tentou tirar o mistério do xadrez, sempre relacionando-o a situações da vida comum. Ele dizia que o xadrez é um típico problema inexato, parecido com os que as pessoas precisam resolver o tempo todo no dia a dia.",
      "Garry Kasparov"
    ),
    Quote(
      "Mas, ai! Como tantos outros desfechos ardentemente desejados, a realização acabou sendo decepcionante. (sobre o tão aguardado match Lasker-Capablanca, em 1921)",
      "Fred Reinfeld"
    ),
    Quote(
      "Mas como pode ser difícil conquistar o desejado ponto inteiro contra um adversário de força inferior, quando a situação no torneio assim exige!",
      "Anatoly Karpov"
    ),
    Quote(
      "Mas, diga você o que disser e diga eu o que disser, uma máquina capaz de jogar xadrez com as pessoas é uma das maravilhas mais extraordinárias do nosso século XX!",
      "David Bronstein"
    ),
    Quote(
      "Mas, veja bem, quando reproduzo uma partida de Bobby, não há estilo. Bobby jogava com perfeição. E a perfeição não tem estilo.",
      "Miguel Najdorf"
    ),
    Quote(
      "Estude, sem dúvida, as partidas dos grandes enxadristas, mas não as engula inteiras. Elas são valiosas não pelos lances isolados, mas pela visão de xadrez, pela maneira de pensar.",
      "Anatoly Karpov"
    ),
    Quote(
      "No jogo posicional, o mestre procura provar e explorar valores verdadeiros, enquanto nas combinações procura refutar valores falsos... uma combinação produz uma inesperada reavaliação dos valores.",
      "Emanuel Lasker"
    ),
    Quote(
      "Alguns entusiastas ardorosos elevaram o xadrez a ciência ou a arte. Ele não é nem uma coisa nem outra; sua principal característica parece ser aquilo em que a natureza humana mais se deleita: uma luta.",
      "Emanuel Lasker"
    ),
    Quote(
      "Seguindo à risca a regra de Botvinnik sobre a análise minuciosa das próprias partidas, com os anos percebi que ela é a base para o desenvolvimento contínuo da maestria no xadrez.",
      "Garry Kasparov"
    ),
    Quote(
      "Em meados dos anos 1990, o número de pessoas com alguma experiência em computadores era muitas ordens de grandeza maior que nos anos 1960. Na derrota de Kasparov, elas reconheceram um grande triunfo dos programadores, mas não um triunfo capaz de competir com a inteligência humana que nos ajuda a conduzir a vida.",
      "Igor Aleksander"
    ),
    Quote(
      "Quando um jogador chega a Grande Mestre, quase todo o seu tempo de treino é dedicado a essa primeira fase. A abertura é a única fase com potencial para a verdadeira criatividade e para fazer algo inteiramente novo.",
      "Garry Kasparov"
    ),
    Quote(
      "Com que direito as brancas, numa posição absolutamente igual, como a que surge depois do primeiro lance, quando os dois lados avançaram o peão do rei, sacrificam um peão cuja recuperação é bastante incerta e abrem a própria ala do rei ao ataque? E ainda continuam essa política deixando aberto o xeque da dama preta? Com direito nenhum!",
      "Emanuel Lasker"
    ),
    Quote(
      "Você consegue imaginar o alívio de uma mãe quando o filho se distrai em silêncio por horas a fio?",
      "Klara Polgar"
    ),
    Quote(
      "Capablanca não se dedicou à teoria das aberturas (na qual, por isso, nunca realizou muito), mas mergulhou a fundo no estudo dos finais e de outras posições simples, que respondem mais à técnica do que à imaginação.",
      "Max Euwe"
    ),
    Quote(
      "O xadrez pode ajudar a criança a desenvolver o pensamento lógico, a tomada de decisões, o raciocínio e o reconhecimento de padrões, o que, por sua vez, pode ajudar nas habilidades matemáticas e verbais.",
      "Susan Polgar"
    ),
    Quote(
      "O xadrez pode aprender muito com o pôquer. Primeiro, a mídia e os patrocinadores do xadrez deveriam destacar seu lado glamoroso: viagens pelo mundo, festas e fuga das responsabilidades da vida real.",
      "Jennifer Shahade"
    ),
    Quote(
      "O xadrez nunca alcançará seu auge seguindo o caminho da ciência... façamos, portanto, um esforço e, com a ajuda da imaginação, transformemos a luta da técnica numa batalha de ideias.",
      "José Raúl Capablanca"
    ),
    Quote(
      "O xadrez continua avançando com o tempo, de modo que os jogadores do futuro inevitavelmente vão me superar na qualidade do jogo, supondo que as regras e os regulamentos permitam que joguem xadrez a sério. Mas provavelmente vai demorar muito até que alguém passe 20 anos seguidos como número um, como eu passei.",
      "Garry Kasparov"
    ),
    Quote(
      "O xadrez é um laço de fraternidade entre todos os amantes do nobre jogo, tão perfeito quanto a maçonaria. É um nivelador de posições: título, riqueza, nacionalidade, política, religião, tudo é esquecido diante do tabuleiro.",
      "Frederick Milnes Edge"
    ),
    Quote(
      "O xadrez contribui para o saldo de infelicidade humana, já que o prazer da vitória é amplamente superado pela dor da derrota.",
      "Bill Hartston"
    ),
    Quote("O xadrez é uma cura para a dor de cabeça.", "John Maynard Keynes"),
    Quote(
      "O xadrez é um jogo rico o bastante em significado para conter, com facilidade, elementos tanto de tragédia quanto de comédia.",
      "Luke McShane"
    ),
    Quote("O xadrez é o jogo que mais honra o espírito humano.", "Voltaire"),
    Quote(
      "O xadrez é um grande jogo. Por melhor que você seja, sempre há alguém melhor. Por pior que você seja, sempre há alguém pior.",
      "I. A. Horowitz"
    ),
    Quote(
      "O xadrez é uma questão de julgamento delicado: saber quando bater e como se esquivar.",
      "Bobby Fischer"
    ),
    Quote("O xadrez é uma questão de vaidade.", "Alexander Alekhine"),
    Quote("O xadrez é uma meritocracia.", "Lawrence Day"),
    Quote(
      "O xadrez é uma versão em miniatura da vida. Para ter sucesso, você precisa ter disciplina, avaliar recursos, considerar escolhas responsáveis e se adaptar quando as circunstâncias mudam.",
      "Susan Polgar"
    ),
    Quote("O xadrez é um barato cerebral natural.", "Walter Browne"),
    Quote("O xadrez é um esporte. Um esporte violento.", "Marcel Duchamp"),
    Quote("O xadrez é um teste de vontades.", "Paul Keres"),
    Quote(
      "O xadrez é um ponto de encontro cognitivo único, um lugar onde arte e ciência se unem na mente humana e são refinadas e aprimoradas pela experiência.",
      "Garry Kasparov"
    ),
    Quote("O xadrez é bonito o bastante para se desperdiçar a vida com ele.", "Hans Ree"),
    Quote("O xadrez é, eminente e enfaticamente, o jogo do filósofo.", "Paul Morphy"),
    Quote(
      "O xadrez é complexo demais para ser definitivamente resolvido com qualquer tecnologia que possamos conceber hoje. Mas o nosso primo menosprezado, o jogo de damas, sofreu esse destino há bem pouco tempo, graças ao trabalho de Jonathan Schaeffer, na Universidade de Alberta, e ao seu programa imbatível, o Chinook.",
      "Garry Kasparov"
    ),
    Quote(
      "O xadrez é infinito, e basta um único lance impensado para que os sonhos mais loucos do adversário se tornem realidade.",
      "David Bronstein"
    ),
    Quote(
      "O xadrez é como uma língua: os melhores jogadores são muito fluentes nela. O talento pode ser desenvolvido cientificamente, mas primeiro você precisa descobrir em que é bom.",
      "Viswanathan Anand"
    ),
    Quote(
      "O xadrez é como a musculação. Se você treina todos os dias, se mantém em plena forma. Com o cérebro é a mesma coisa: xadrez é questão de treino diário.",
      "Vladimir Kramnik"
    ),
    Quote("O xadrez é a minha vida.", "Viktor Korchnoi"),
    Quote(
      "O xadrez é a minha profissão. Sou meu próprio patrão; sou livre. Gosto de literatura e de música, principalmente clássica. Sou, na verdade, bastante normal; tenho uma profissão boêmia sem ser boêmio. Não sou conformista nem grande revolucionário.",
      "Bent Larsen"
    ),
    Quote(
      "O xadrez não é para os fracos de coração; ele absorve a pessoa por inteiro. Para chegar ao fundo deste jogo, é preciso entregar-se a ele como escravo. O xadrez é difícil, exige trabalho, reflexão séria e pesquisa dedicada.",
      "Wilhelm Steinitz"
    ),
    Quote("O xadrez não é para os tímidos.", "Irving Chernev"),
    Quote("O xadrez não é relaxante; é estressante, mesmo quando você vence.", "Jennifer Shahade"),
    Quote("O xadrez é um longo arrependimento.", "Stephen Leacock"),
    Quote("O xadrez é apenas uma recreação, não uma ocupação.", "Vladimir Lênin"),
    Quote(
      "O xadrez é mais do que um jogo. É uma diversão intelectual que tem algo de arte e muito de ciência.",
      "José Raúl Capablanca"
    ),
    Quote("O xadrez é a pedra de toque do intelecto.", "Johann Wolfgang von Goethe"),
    Quote(
      "O xadrez vai de vento em popa. Há cada vez menos torneios de todos contra todos e cada vez mais campeões mundiais.",
      "Robert Hübner"
    ),
    Quote(
      "Tanto os mestres quanto os computadores de xadrez merecem menos reverência do que o público lhes concede.",
      "Eliot Hearst"
    ),
    Quote(
      "Os programas de xadrez são nossos inimigos: destroem o romantismo do xadrez. Tiram a beleza do jogo. Tudo pode ser calculado.",
      "Levon Aronian"
    ),
    Quote(
      "A estratégia do xadrez, como tal, ainda está de fraldas, apesar da afirmação de Tarrasch de que “vivemos hoje um belo tempo de progresso em todos os campos”. Não se fez nem a menor tentativa de explorar e formular as leis da estratégia do xadrez.",
      "Aron Nimzowitsch"
    ),
    Quote(
      "A força no xadrez em geral e a força num match específico não são, de modo algum, a mesma coisa.",
      "Garry Kasparov"
    ),
    Quote(
      "O xadrez sempre vai patinar como esporte de espectadores enquanto o empate tiver o mesmo valor matemático de um resultado decisivo.",
      "Michael Basman"
    ),
    Quote("O xadrez, como o amor, é contagioso em qualquer idade.", "Salo Flohr"),
    Quote(
      "As combinações com sacrifício de dama estão entre as mais marcantes e memoráveis...",
      "Anatoly Karpov"
    ),
    Quote(
      "Concentre-se nos ganhos materiais. Pegue tudo o que o adversário lhe der, a não ser que veja um bom motivo para não pegar.",
      "Bobby Fischer"
    ),
    Quote(
      "Condenado pela teoria, o Allgaier, sem dúvida um dos gambitos mais românticos, costuma dar certo na prática (e, no entanto, é tão pouco jogado). Por que o defensor tantas vezes parece hipnotizado, completamente desmoralizado?",
      "Tony Santasiere"
    ),
    Quote(
      "A confiança é muito importante, até mesmo fingir que se está confiante. Se você cometer um erro, mas não deixar o adversário perceber o que está pensando, ele pode não notar o erro.",
      "Viswanathan Anand"
    ),
    Quote(
      "Ao contrário de muitos colegas jovens, acredito que faz sentido estudar os clássicos.",
      "Magnus Carlsen"
    ),
    Quote(
      "Deschapelles se tornou um jogador de primeira classe em três dias, lá pelos trinta anos. Ninguém jamais acreditou nisso, nem o próprio Deschapelles, embora seu biógrafo afirme que ele contou a mentira tantas vezes que acabou esquecendo os fatos.",
      "Frederick Milnes Edge"
    ),
    Quote(
      "Apesar do desenvolvimento da teoria, ainda há muito de secreto e inexplorado no xadrez.",
      "Vasily Smyslov"
    ),
    Quote(
      "Não saia com a dama cedo demais.",
      "do poema “Sobre o jogo de xadrez”, de Francesco Bernardino Caldogno, c. 1500"
    ),
    Quote(
      "Não se deixe apaixonar pelos finais a ponto de excluir as partidas completas. É bom conhecer toda a história de como aconteceu; a peça inteira, não só o desenlace. Não abrace o ragtime e o vaudeville do xadrez.",
      "Emanuel Lasker"
    ),
    Quote(
      "Não escolha um lance de uma lista de linhas do computador: use a própria cabeça. Isso é importante, principalmente para os jovens. É melhor estudar bem uma linha pior do que reproduzir uma linha melhor do computador.",
      "Laszlo Hazai"
    ),
    Quote("Não tenha medo de perder; tenha medo de jogar uma partida e não aprender nada.", "Dan Heisman"),
    Quote(
      "Não se preocupe com o seu rating; trabalhe a sua força de jogo, e o rating virá atrás.",
      "Dan Heisman"
    ),
    Quote(
      "Não se preocupem, garotos, vocês vão encontrar trabalho. Afinal, minha máquina vai precisar de enxadristas-programadores fortes. Vocês serão os primeiros.",
      "Mikhail Botvinnik (a Karpov e outros alunos, 1965)"
    ),
    Quote(
      "Partidas empatadas são, às vezes, mais cintilantes do que qualquer disputa com vencedor.",
      "Savielly Tartakower"
    ),
    Quote(
      "Durante um torneio de xadrez, o mestre deve se imaginar como um cruzamento entre um monge asceta e uma fera.",
      "Alexander Alekhine"
    ),
    Quote(
      "No fim do período vitoriano, a maioria das revistas de xadrez publicava um número cada vez maior de histórias cômicas, poemas e anedotas sobre as agonias e as tolices das mulheres enxadristas, supostamente como antídoto para a reação alarmada dos homens ao fato de que elas estavam invadindo o “território” deles.",
      "British Chess Magazine"
    ),
    Quote(
      "A instabilidade emocional pode ser um dos fatores que levam os enxadristas a fracassar em duelos importantes. Sob a influência de emoções intensas (e não necessariamente negativas), às vezes perdemos a concentração e deixamos de avaliar com objetividade o que está acontecendo no tabuleiro.",
      "Mark Dvoretsky"
    ),
    Quote(
      "Os finais de uma torre e peões são talvez os mais comuns que surgem no tabuleiro. Embora ocorram com tanta frequência, poucos os dominam por completo. Muitas vezes são de natureza muito difícil e, às vezes, embora pareçam bem simples, são na realidade extremamente intrincados.",
      "José Raúl Capablanca"
    ),
    Quote(
      "Uma enorme confiança em si mesmo, intuição, capacidade de arriscar no momento crítico e de entrar num jogo muito perigoso, com contrachances para o adversário: são exatamente essas as qualidades que distinguem os grandes jogadores.",
      "Garry Kasparov"
    ),
    Quote(
      "Os erros não têm nada a ver com sorte; são causados por apuro de tempo, desconforto ou desconhecimento da posição, distrações, sensação de intimidação, tensão nervosa, ambição exagerada, cautela excessiva e dezenas de outros fatores psicológicos.",
      "Pal Benko"
    ),
    Quote(
      "Mesmo no Gambito do Rei... as brancas já não tentam atacar a qualquer custo. Tiveram de adaptar sua abordagem e procurar lances com uma base posicional sólida.",
      "Neil McDonald"
    ),
    Quote(
      "Mesmo no calor de uma batalha de meio-jogo, o mestre ainda precisa ter em mente os contornos de um possível final.",
      "David Bronstein"
    ),
    Quote(
      "Até os melhores grandes mestres do mundo tiveram de trabalhar duro para adquirir a técnica dos finais de torres.",
      "Paul Keres"
    ),
    Quote(
      "Até os jogadores mais ilustres sofreram, ao longo da carreira, grandes decepções por desconhecerem as melhores linhas ou por deixarem de lado o próprio bom senso.",
      "Tigran Petrosian"
    ),
    Quote(
      "Mesmo depois de alcançado o controle de tempo, há uma situação em que você deve agir como se ele não tivesse chegado: quando a sua posição está absolutamente perdida.",
      "Edmar Mednis"
    ),
    Quote("Todo mestre de xadrez já foi um principiante.", "Irving Chernev"),
    Quote(
      "Todo grande mestre achará útil ter sua própria teoria das aberturas, que só ele conhece, uma teoria intimamente ligada a planos para o meio-jogo.",
      "Mikhail Botvinnik"
    ),
    Quote(
      "Todo mês eu vejo cerca de dez mil partidas, para não perder nenhuma ideia ou tendência.",
      "Vladimir Kramnik"
    ),
    Quote("Todo lance cria uma fraqueza.", "Siegbert Tarrasch"),
    Quote(
      "Excelente! Ainda vou chegar a tempo para o balé!",
      "José Raúl Capablanca (ao derrotar Ossip Bernstein na famosa partida de exibição de 29 lances, em Moscou, em 1914, antes de seguir de carruagem para o Teatro Bolshoi)"
    ),
    Quote(
      "Ser excelente no xadrez é considerado há muito tempo um símbolo de inteligência geral. Na minha opinião, essa é uma suposição incorreta, por mais agradável que seja.",
      "Garry Kasparov"
    ),
    Quote(
      "A experiência e a análise constante das mais variadas posições formam, na mente do jogador, um acervo de conhecimento que muitas vezes lhe permite avaliar num relance esta ou aquela posição.",
      "Alexander Kotov"
    ),
    Quote(
      "Deixar de abrir o centro no momento certo, um erro comum das brancas na Variante das Trocas da Ruy López, pode dar às pretas uma partida excelente.",
      "Andrew Soltis"
    ),
    Quote(
      "Nem de longe todos os lances óbvios, daqueles que dispensam explicação, são corretos.",
      "David Bronstein"
    ),
    Quote("Poucas coisas são tão brutais psicologicamente quanto o xadrez.", "Garry Kasparov"),
    Quote(
      "Antes de mais nada, é essencial compreender a essência, a ideia geral de qualquer variante da moda, e só então incluí-la no repertório. Do contrário, as árvores táticas esconderão do jogador a visão estratégica da floresta, na qual ele provavelmente vai se perder.",
      "Lev Polugaevsky"
    ),
    Quote("Fischer é Fischer, mas um cavalo é um cavalo!", "Mikhail Tal"),
    Quote("Para um jogo, é sério demais; para coisa séria, é jogo demais.", "Moses Mendelssohn"),
    Quote("Para cada porta que os computadores fecharam, abriram uma nova.", "Viswanathan Anand"),
    Quote(
      "Para mim, neste momento, ser o número um do mundo é mais importante do que ser campeão mundial, porque acho que mostra melhor quem joga o melhor xadrez. Pode soar como autopromoção, mas acho que também é verdade. (2012)",
      "Magnus Carlsen"
    ),
    Quote(
      "Para mim, o xadrez é uma língua e, se não é a minha língua materna, é uma que aprendi bem cedo, pelo método da imersão.",
      "Garry Kasparov"
    ),
    Quote(
      "Para mim, o xadrez é ao mesmo tempo um jogo, um esporte, uma ciência e uma arte. E talvez até mais do que isso. Há algo difícil de explicar a quem não conhece bem o jogo. É preciso primeiro aprender a jogá-lo corretamente para saborear sua riqueza.",
      "Bent Larsen"
    ),
    Quote(
      "Para mim, o xadrez não é uma profissão, é um modo de vida, uma paixão. As pessoas podem achar que conquistei o topo e que não vou mais precisar lutar. Financeiramente, talvez seja verdade; mas, no xadrez, ainda estou aprendendo muito!",
      "Viswanathan Anand"
    ),
    Quote(
      "Devo minha vitória sobre Capablanca principalmente à minha superioridade no campo da psicologia. Capablanca jogava confiando quase exclusivamente em seu rico talento intuitivo. Mas, hoje em dia, a luta no xadrez exige um conhecimento sutil da natureza humana, uma compreensão da psicologia do adversário.",
      "Alexander Alekhine"
    ),
    Quote(
      "Por prazer, você pode ler as coletâneas de partidas de Anderssen e Chigorin; mas, para tirar proveito, deve estudar Tarrasch, Keres e Bronstein.",
      "Mikhail Tal"
    ),
    Quote(
      "Felizmente tenho um caráter fraco e, por isso, nunca decidi me dedicar a uma só das minhas profissões. E fico muito contente. Afinal, se eu tivesse rejeitado o xadrez ou a música, minha vida não teria sido duas, mas cem vezes menos interessante.",
      "Mark Taimanov"
    ),
    Quote(
      "De tempos em tempos, como muitos outros jogadores, dou uma olhada nas minhas partidas de anos atrás e volto a posições e variantes que saíram de uso. Tento restaurá-las, encontrar ideias e planos.",
      "Efim Geller"
    ),
    Quote(
      "Furman me impressionou com a profundidade do seu xadrez, uma profundidade que ele revelava com facilidade e naturalidade, como se estivesse apenas expondo verdades bem conhecidas.",
      "Anatoly Karpov"
    ),
    Quote(
      "O GM Naiditsch calculou que eu jogar a Índia do Rei contra Anand era algo parecido com um samurai correndo de espada na mão contra uma metralhadora.",
      "Hikaru Nakamura"
    ),
    Quote(
      "Gênio. É uma palavra. O que ela significa de verdade? Se eu ganho, sou um gênio. Se não ganho, não sou.",
      "Bobby Fischer"
    ),
    Quote(
      "Calcule as variantes detalhadas no seu tempo, pense na posição de forma geral no tempo do adversário, e logo você verá que entra menos em apuros de tempo, que suas partidas têm mais conteúdo e que o nível geral delas sobe.",
      "Alexander Kotov"
    ),
    Quote(
      "Se eu não tivesse jogado a Siciliana de pretas, teria me poupado do trabalho de estudar, por mais de 20 anos, todas as linhas mais populares dessa abertura, que devem representar mais de 25 por cento de toda a teoria de aberturas já publicada!",
      "Bent Larsen"
    ),
    Quote(
      "Será que ele tem alguma antipatia psicológica pelo realismo? Não sou psicólogo e não sei dizer. O fato é que Euwe comete os erros mais inexplicáveis em posições totalmente favoráveis, e essa fraqueza sempre manchou o seu histórico.",
      "Hans Kmoch"
    ),
    Quote(
      "A pressa nunca é mais perigosa do que quando você sente que a vitória está ao seu alcance.",
      "Eugene Znosko-Borovsky"
    ),
    Quote("A pressa, a grande inimiga.", "Eugene Znosko-Borovsky"),
    Quote(
      "Depois de passar pedaços assustadoramente grandes da minha vida estudando o lado branco da Siciliana Aberta, eu me pego perguntando: por que me dei ao trabalho?",
      "Daniel King"
    ),
    Quote(
      "Ele jogava com enorme energia e grande espírito de luta. Oferecer empate a ele era perda de tempo. Recusava com educação, mas com firmeza. “Não, obrigado”, dizia, e a luta continuava, e continuava, e continuava.",
      "Lubomir Kavalek (sobre Bent Larsen)"
    ),
    Quote(
      "Quem tem uma pequena desvantagem joga com mais atenção, inventividade e ousadia do que o adversário, que ou relaxa ou quer demais. Por isso, é muito comum ver uma pequena desvantagem se converter numa boa e sólida vantagem.",
      "Emanuel Lasker"
    ),
    Quote(
      "Eis uma definição que reflete corretamente o curso do pensamento e da ação de um grande mestre: o plano, numa partida de xadrez, é a soma total de operações estratégicas sucessivas, cada uma executada segundo ideias distintas que surgem das exigências da posição.",
      "Alexander Kotov"
    ),
    Quote(
      "Por que as coisinhas incomodam tanto quando você está numa posição ruim? Nas posições boas, elas não incomodam.",
      "Yasser Seirawan"
    ),
    Quote(
      "Por mais desesperadora que a situação pareça, sempre existe a possibilidade de oferecer uma resistência obstinada.",
      "Paul Keres"
    ),
    Quote(
      "Eu... tenho duas vocações: o xadrez e a engenharia. Se eu jogasse só xadrez, acredito que meu sucesso não teria sido muito maior. Só consigo jogar bem quando me recuperei completamente do xadrez e quando a “fome de xadrez” desperta outra vez em mim.",
      "Mikhail Botvinnik"
    ),
    Quote("Sempre recomendo aos jogadores que estudem problemas compostos e finais.", "Pal Benko"),
    Quote(
      "Fico triste e contente, ao mesmo tempo, porque, em seu último torneio, Rashid Gibiatovich veio à minha terra, a Letônia. Não ficou em primeiro lugar, mas o prêmio de beleza, como sempre, levou consigo. Os jogadores morrem, os torneios são esquecidos, mas as obras dos grandes artistas ficam e vivem para sempre. (sobre Nezhmetdinov)",
      "Mikhail Tal"
    ),
    Quote(
      "Fico contente por ter conseguido, num match pelo Campeonato Mundial, conduzir uma partida ao estilo de Akiba Rubinstein, em que todo o rumo estratégico foi mantido do primeiro ao último lance. (sobre a 7ª partida do match de 2012 contra Anand)",
      "Boris Gelfand"
    ),
    Quote(
      "Eu tento vencer o cara sentado à minha frente e escolher os lances mais desagradáveis para ele e para o estilo dele.",
      "Magnus Carlsen"
    ),
    Quote(
      "Acredito em magia... há magia na faculdade criadora que os grandes poetas e filósofos possuem de modo tão evidente, e também no mestre de xadrez criativo.",
      "Emanuel Lasker"
    ),
    Quote(
      "Acredito firmemente que não basta lidar com os problemas do tabuleiro; é preciso também fazer todo o esforço para combater os pensamentos e a vontade do adversário.",
      "Mikhail Tal"
    ),
    Quote(
      "Acredito que o melhor estilo é o universal, tático e posicional ao mesmo tempo...",
      "Susan Polgar"
    ),
    Quote(
      "Não consigo imaginar que um jogador que ame o jogo de verdade sinta prazer apenas com o número de pontos conquistados, por mais impressionante que seja o total. Não falo de mim, mas, para os mestres da geração mais velha, com cujas partidas aprendemos, o lado estético era o mais importante.",
      "Alexander Kotov"
    ),
    Quote(
      "Já perdi a conta das vezes em que fiquei para trás, aparentemente sem esperança, e ninguém além de mim achava que eu podia ganhar. Mas consegui sair de situações desesperadoras. Quando você está atrás, há duas estratégias: contra-atacar ou pôr todo mundo na defesa. Sou bom em encontrar o equilíbrio certo entre elas.",
      "Magnus Carlsen"
    ),
    Quote(
      "Afirmo que nada é tão eficaz para estimular o crescimento da força no xadrez quanto essa análise independente, tanto das partidas dos grandes jogadores quanto das suas próprias.",
      "Mikhail Botvinnik"
    ),
    Quote("Cuidado com os cavalos traiçoeiros.", "ChessNetwork"),
    Quote("Acho que o crazyhouse melhora o seu xadrez padrão.", "ChessNetwork"),
    Quote(
      "A melhor ferramenta para evoluir no xadrez é jogar contra adversários mais fortes.",
      "Peter Svidler"
    ),
    Quote("O xadrez é uma batalha entre a sua aversão a pensar e a sua aversão a perder.", "Anônimo"),
    Quote("Dizem que, certa vez, Tal sacrificou 9 peões por um ataque.", "Mato Jelic"),
    Quote("Esteja tão bem preparado que a preparação não faça diferença.", "Magnus Carlsen"),
    Quote("Eu não estudo; eu crio.", "Viktor Korchnoi"),
    Quote(
      "Durante a análise, descobri algo muito curioso: o tabuleiro é simplesmente pequeno demais para duas damas da mesma cor. Elas só atrapalham uma à outra. Sei que pode parecer bobagem, mas falo muito sério. A vantagem é muito menor do que se esperaria contando o material.",
      "Viktor Korchnoi"
    ),
    Quote("Você ficaria surpreso com as pessoas para quem eu já perdi jogando on-line.", "Magnus Carlsen"),
    Quote(
      "...mesmo extremamente bêbado, minha força e meu conhecimento de xadrez continuam nos ossos.",
      "Magnus Carlsen"
    ),
    Quote(
      "Não jogo aberturas pouco ortodoxas. Prefiro dar o meu próprio toque às aberturas tradicionais.",
      "Magnus Carlsen"
    ),
    Quote(
      "Jogar partidas longas on-line simplesmente toma tempo demais. É divertido jogar blitz de vez em quando, porque aí você pode confiar mais na intuição e nos instintos do que no puro cálculo e na análise.",
      "Magnus Carlsen"
    ),
    Quote("A sorte favorece os sortudos!", "Robert Houdart (autor do Houdini)"),
    Quote("Eu não dou berserk, não sou um homem das cavernas.", "Magnus Carlsen"),
    Quote(
      "1.e4 é o lance que você joga quando é jovem, ingênuo e acredita que o mundo lhe deve alguma coisa. Posições abertas, horizontes infinitos... como não amar? Pois tenho uma notícia para você, meu amigo: é um tabuleiro cruel lá fora.",
      "John Bartholomew"
    ),
    Quote("Como jogo, o xadrez é sério demais; como ocupação séria, é frívolo demais.", "Moses Mendelssohn"),
    Quote("O xadrez faz de mim uma pessoa melhor.", "Albert Badosa"),
    Quote(
      "Antes eu jogava para me divertir, depois para estudar, mas agora jogo para criar.",
      "Vera Menchik"
    ),
    Quote("Perder não é uma catástrofe, é um desafio para melhorar.", "Mariya Muzychuk"),
    Quote(
      "O principal é definir um objetivo e fazer tudo o que estiver ao seu alcance para alcançá-lo. Lembre-se de que cada momento tem valor, cada minuto é importante. Ninguém sabe o que a vida trará; mas o principal é que, no fim, você saberá que tentou e que se esforçou para ser melhor a cada dia.",
      "Alexandra Kosteniuk"
    ),
    Quote(
      "Claro que seria absurdo dizer que não tenho talento e que trabalhei pouco no xadrez; o mais importante, porém, é que eu amo muito o xadrez.",
      "Xie Jun"
    ),
    Quote(
      "Talvez este seja o efeito colateral do progresso: quanto mais você sabe, mais percebe como é fraco.",
      "Xie Jun"
    ),
    Quote(
      "Para ser sincera, quando paro para refletir sobre mim mesma, acho que Nona Gaprindashvili realmente só entende de xadrez, e não consigo imaginar minha vida sem ele.",
      "Nona Gaprindashvili"
    ),
    Quote(
      "...foi graças ao xadrez que pude me realizar e me tornar verdadeiramente feliz.",
      "Nona Gaprindashvili"
    ),
    Quote("Todo enxadrista gosta de jogo de ataque.", "Zhu Chen"),
    Quote(
      "Não penso muito em termos gerais, como melhor conquista, melhor partida ou melhor torneio. Procuro jogar xadrez, me divertir e, claro, se ganho, me divirto mais.",
      "Antoaneta Stefanova"
    ),
    Quote("...se você perder, não é o fim do mundo.", "Hou Yifan"),
    Quote(
      "O sucesso no xadrez exige muitos fatores, como ambiente, treino duro, treinador, talento... Quando somos crianças, não devemos ter como meta virar um super grande mestre. Não jogue xadrez por pressão; deixe que o xadrez se torne a sua alegria, e o sucesso virá naturalmente.",
      "Lê Quang Liêm"
    ),
    Quote(
      "No xadrez só existe um erro: superestimar o adversário. Todo o resto é azar ou fraqueza.",
      "Savielly Tartakower"
    ),
    Quote(
      "Não imponho limites a mim mesmo. Vou continuar jogando xadrez enquanto sentir prazer em competir e aprender coisas novas.",
      "Lê Quang Liêm"
    ),
    Quote("No xadrez, como na vida, o adversário mais perigoso de um homem é ele mesmo.", "Vasily Smyslov"),
    Quote(
      "Você só pode se tornar um grande mestre no xadrez se enxergar os próprios erros e falhas. Exatamente como na vida.",
      "Alexander Alekhine"
    ),
    Quote(
      "A beleza do xadrez está em como ele absorve a mente e exige toda a sua atenção... porque cada lance é um problema a resolver.",
      "Irina Krush"
    ),
    Quote(
      "A vida tem altos e baixos, e o que faz a diferença é como reagimos e lidamos com eles. Essa é uma lição que o xadrez me ensinou.",
      "Humpy Koneru"
    ),
    Quote(
      "Quando você termina uma partida, fica muito feliz e se sente um rei, mas depois vê tantos erros.",
      "Pia Cramling"
    ),
    Quote(
      "Quando comecei no xadrez, foi como ler um livro: um mundo novo se abre para você, e logo percebi que amava esse mundo. Eu amava competir, jogar, vencer.",
      "Pia Cramling"
    ),
    Quote(
      "Acho muito importante ser inclusivo, principalmente porque isso faz parte da beleza do nosso jogo. Ele permite que tantas pessoas diferentes, de idades diferentes e do mundo inteiro, se reúnam, e deveríamos aproveitar essa força.",
      "Jennifer Shahade"
    ),
    Quote("...apaixone-se pelo processo, não pelos resultados.", "Jennifer Shahade"),
    Quote(
      "O xadrez não é só um jogo, mas uma cultura e uma forma de se conectar com pessoas, do passado e do presente, que à primeira vista podem parecer muito diferentes de nós.",
      "Jennifer Shahade"
    ),
    Quote(
      "Principalmente nos meus primeiros anos, a beleza do xadrez era mais importante para mim do que ganhar a partida. Mas precisei aprender que, neste esporte, o resultado pesa muito mais do que a beleza do xadrez.",
      "Judit Polgar"
    ),
    Quote(
      "Quando me tornei campeã mundial, ganhei 900 rublos, o que é simplesmente ridículo. Tenho 5 medalhas de ouro de campeonatos mundiais e 11 medalhas olímpicas; venci muitos torneios e não ganhei nada com isso.",
      "Nona Gaprindashvili"
    ),
    Quote("O bom do xadrez é que todo mundo pode aprender a jogar, em qualquer idade.", "Mariya Muzychuk"),
    Quote(
      "Não é sobre ganhar ou perder, mas é claro que, no fim das contas, é sobre ganhar ou perder.",
      "Garry Kasparov"
    ),
    Quote(
      "Ok, podemos trocar, entende? É uma troca igual: troco uma peça de ataque por uma de defesa, mas ainda tenho peças suficientes para dar mate nele.",
      "Garry Kasparov"
    ),
    Quote("A segurança do rei é a prioridade número um.", "Garry Kasparov"),
    Quote("Magnus é uma combinação letal de Fischer e Karpov...", "Garry Kasparov"),
    Quote(
      "Naquela época, não era grande surpresa eu conseguir vencer 32 computadores ao mesmo tempo. Para mim, aquela foi a era de ouro. As máquinas eram fracas, e meu cabelo era forte.",
      "Garry Kasparov"
    ),
    Quote("Pergunte ao cavalo de g1 o que ele acha do lance f3.", "Eduard Gufeld"),
    Quote("Todo enxadrista deveria ter um hobby.", "Savielly Tartakower"),
    Quote(
      "Um match demonstra menos do que um torneio. Mas um torneio não demonstra absolutamente nada.",
      "Savielly Tartakower"
    ),
    Quote("...a ameaça é mais forte que a execução.", "Aron Nimzowitsch"),
    Quote("Com um cavalo em f8, ninguém jamais me dá mate.", "Bent Larsen"),
    Quote("Já os finais de cavalos com um peão a mais... em regra, são ganhos.", "Mark Dvoretsky"),
    Quote(
      "Às vezes acho que criei um monstro de Frankenstein com este sistema [Elo], porque alguns jovens jogadores se tornam como aqueles frequentadores de hipódromo que nunca veem de fato uma corrida; só ficam examinando as tabelas de apostas.",
      "Arpad Elo"
    ),
    // lichess facts
    Quote("Eu nunca perco. Ou ganho, ou aprendo.", "Nelson Mandela"),
    // showdrez-play: autores de língua portuguesa, só trechos conferidos na fonte
    Quote(
      "Das qualidades necessárias ao xadrez, Iaiá possuía as duas essenciais: vista pronta e paciência beneditina; qualidades preciosas na vida, que também é um xadrez, com seus problemas e partidas, umas ganhas, outras perdidas, outras nulas.",
      "Machado de Assis, Iaiá Garcia"
    ),
    Quote(
      "Meu bom xadrez, meu querido xadrez, tu que és o jogo dos silenciosos, como te podes dar naquele tumulto de frequentadores?",
      "Machado de Assis, A Semana (1894)"
    ),
    Quote(
      "...imagem da anarquia, onde a rainha come o peão, o peão come o bispo, o bispo come o cavalo, o cavalo come a rainha, e todos comem a todos.",
      "Machado de Assis, A Semana (1894), sobre o xadrez"
    ),
    Quote(
      "...uma lei de solidariedade, espécie de troca de serviços, entre o enxadrista e os seus trebelhos.",
      "Machado de Assis, Esaú e Jacó"
    ),
    Quote(
      "Há ainda a diferença da cor, branca e preta, mas esta não tira o poder da marcha de cada peça, e afinal umas e outras podem ganhar a partida, e assim vai o mundo.",
      "Machado de Assis, Esaú e Jacó"
    ),
    Quote(
      "Fico em casa. Se aparecer algum enxadrista, jogarei xadrez; se apenas jogar cartas, cartas. Se não vier ninguém, atiro-me a compor um poema de cabeça.",
      "Machado de Assis, Memorial de Aires"
    ),
    Quote(
      "O que levamos desta vida inútil / Tanto vale se é / A glória, a fama, o amor, a ciência, a vida, / Como se fosse apenas / A memória de um jogo bem jogado / E uma partida ganha / A um jogador melhor.",
      "Ricardo Reis (Fernando Pessoa), “Os jogadores de xadrez”"
    ),
    Quote(
      "O jogo do xadrez / Prende a alma toda, mas, perdido, pouco / Pesa, pois não é nada.",
      "Ricardo Reis (Fernando Pessoa), “Os jogadores de xadrez”"
    ),
    Quote(
      "Quando o rei de marfim está em perigo, / Que importa a carne e o osso / Das irmãs e das mães e das crianças?",
      "Ricardo Reis (Fernando Pessoa), “Os jogadores de xadrez”"
    ),
    Quote(
      "Mesmo que o jogo seja apenas sonho / E não haja parceiro, / Imitemos os persas desta história.",
      "Ricardo Reis (Fernando Pessoa), “Os jogadores de xadrez”"
    ),
    Quote(
      "...para o xadrez recreativo [...] basta apenas se divertir e ter interesse no jogo.",
      "Rafael Leitão, em entrevista a O Imparcial (2016)"
    )
  )

  given OWrites[Quote] = OWrites { q =>
    Json.obj(
      "text" -> q.text,
      "author" -> q.author
    )
  }
