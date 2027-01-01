package lila.core.i18n

/* showdrez-play: avisos de erro escritos em português onde não se sabe o idioma de quem vai ler (validação
 * de formulários, entrada em torneios, CNE). Quem mostra o aviso passa por aqui: Avisos(texto).
 * Sem tradução nesta lista, o texto sai como está. */
object Avisos:

  def apply(msg: String)(using t: Translate): String =
    if t.lang.language == "pt" then msg
    else
      fixos
        .get(msg)
        .orElse(
          comValor.collectFirst(
            Function.unlift((re, en, es) =>
              re.findFirstMatchIn(msg).map(m => (en.replace("{}", m.group(1)), es.replace("{}", m.group(1))))
            )
          )
        )
        .fold(msg)((en, es) => tres(msg, en, es))

  private val fixos: Map[String, (String, String)] = Map(
    // formulários
    "Caracteres inválidos: use só letras, números e pontuação comum." -> (
      "Invalid characters; only letters, numbers, and common punctuation marks are accepted.",
      "Caracteres no válidos: usa solo letras, números y puntuación común."
    ),
    "Caracteres inválidos: use só letras, números e hífens." -> (
      "Invalid characters; only letters, numbers, and dashes are accepted.",
      "Caracteres no válidos: usa solo letras, números y guiones."
    ),
    "Não pode conter \"lichess\"" -> ("Must not contain \"lichess\"", "No puede contener \"lichess\""),
    "Posição inválida" -> ("Invalid position", "Posición no válida"),
    "A data precisa estar no futuro" -> (
      "The date must be set in the future",
      "La fecha debe estar en el futuro"
    ),
    "Máximo de 5000 nomes de usuário" -> ("5000 usernames max", "Máximo 5000 nombres de usuario"),
    "Não pode conter um título de xadrez" -> (
      "Must not contain a chess title",
      "No puede contener un título de ajedrez"
    ),
    "Escolha pelo menos uma variante" -> ("Choose at least one variant", "Elige al menos una variante"),
    "Tempo extra do anfitrião inválido." -> (
      "Invalid host extra time.",
      "Tiempo adicional del anfitrión no válido."
    ),
    "Relógio inválido" -> ("Invalid clock", "Reloj no válido"),
    "Relógio inválido para partidas com bots" -> (
      "Invalid clock for bot games",
      "Reloj no válido para partidas con bots"
    ),
    "Emparceiramentos inválidos; talvez um jogador apareça duas vezes?" -> (
      "Invalid pairings, maybe a player is paired twice?",
      "Emparejamientos no válidos; ¿quizá un jugador aparece dos veces?"
    ),
    "Partidas de variantes em 15s e 0+1 não podem valer pontos" -> (
      "15s and 0+1 variant games cannot be rated",
      "Las partidas de variantes de 15s y 0+1 no pueden ser por puntos"
    ),
    "São necessárias pelo menos 2 equipes" -> (
      "At least 2 teams are needed",
      "Se necesitan al menos 2 equipos"
    ),
    "Não é possível mudar a variante depois que jogadores entraram" -> (
      "Can't change variant after players have joined",
      "No se puede cambiar la variante después de que se unan jugadores"
    ),
    "Não é possível mudar o ritmo depois que jogadores entraram" -> (
      "Can't change time control after players have joined",
      "No se puede cambiar el ritmo después de que se unan jugadores"
    ),
    "Não é possível mudar a regra sobre bots depois que o torneio começou" -> (
      "Can't change bot entry condition after the tournament started",
      "No se puede cambiar la regla sobre bots después de que empiece el torneo"
    ),
    "Não é possível mudar a data de uma batalha de equipes depois que 10 jogadores entraram" -> (
      "Can't change start date of a team battle after 10 players have joined",
      "No se puede cambiar la fecha de una batalla de equipos después de que se unan 10 jugadores"
    ),
    "Aumente a duração do torneio ou diminua o tempo das partidas" -> (
      "Increase tournament duration, or decrease game clock",
      "Aumenta la duración del torneo o reduce el tiempo de las partidas"
    ),
    "Reduza a duração do torneio ou aumente o tempo das partidas" -> (
      "Reduce tournament duration, or increase game clock",
      "Reduce la duración del torneo o aumenta el tiempo de las partidas"
    ),
    "O perfil de treinador exige título público." -> (
      "The coach profile requires a public title.",
      "El perfil de entrenador exige un título público."
    ),
    // selo e título: fotos
    "A imagem precisa ser JPG, PNG ou WEBP." -> (
      "The image must be JPG, PNG or WEBP.",
      "La imagen debe ser JPG, PNG o WEBP."
    ),
    // entrada em torneios
    "Código de entrada incorreto" -> ("Wrong entry code", "Código de entrada incorrecto"),
    "Sua pausa ainda não terminou" -> ("Your pause is not over yet", "Tu pausa aún no ha terminado"),
    "Você não atende às condições do torneio" -> (
      "You don't meet the tournament requirements",
      "No cumples los requisitos del torneo"
    ),
    "Falta escolher a equipe" -> ("You need to pick a team", "Falta elegir el equipo"),
    "Você não tem permissão para entrar em arenas" -> (
      "You are not allowed to join arenas",
      "No tienes permiso para unirte a arenas"
    ),
    "Você não tem permissão para jogar torneios com prêmio" -> (
      "You are not allowed to play in prized tournaments",
      "No tienes permiso para jugar torneos con premio"
    ),
    "Você está entrando em torneios demais" -> (
      "You are joining too many tournaments",
      "Te estás uniendo a demasiados torneos"
    ),
    "Este torneio não existe mais" -> ("This tournament no longer exists", "Este torneo ya no existe"),
    "Não foi possível entrar no torneio" -> (
      "Couldn't join the tournament",
      "No fue posible unirse al torneo"
    ),
    "Você não faz parte da equipe deste torneio" -> (
      "You are not in the team of this tournament",
      "No formas parte del equipo de este torneo"
    ),
    "Não é mais possível entrar neste torneio" -> (
      "This tournament can no longer be joined",
      "Ya no es posible unirse a este torneo"
    ),
    // reabrir conta
    "Esta conta já está ativa." -> ("This account is already active.", "Esta cuenta ya está activa."),
    "Essa conta não tem e-mail e não pode ser reaberta." -> (
      "That account doesn't have any associated email, and cannot be reopened.",
      "Esa cuenta no tiene correo electrónico y no se puede reabrir."
    ),
    "Essa conta tem outro endereço de e-mail." -> (
      "That account has a different email address.",
      "Esa cuenta tiene otra dirección de correo electrónico."
    ),
    "Essa conta não pode mais ser reaberta." -> (
      "That account can no longer be reopened.",
      "Esa cuenta ya no se puede reabrir."
    ),
    "Você pediu que essa conta nunca pudesse ser reaberta." -> (
      "You explicitly requested that this account could never be reopened.",
      "Pediste que esa cuenta nunca se pudiera reabrir."
    ),
    // CNE
    "Cole o link do QR code." -> ("Paste the QR code link.", "Pega el enlace del código QR."),
    "Esse link não é do Chess ID (chessid.com.br)." -> (
      "This link is not from Chess ID (chessid.com.br).",
      "Este enlace no es de Chess ID (chessid.com.br)."
    ),
    "O link precisa ser o do QR code da carteirinha (com o código de segurança). Só o número não basta." -> (
      "The link must be the one in the card's QR code (with the security code). The number alone is not enough.",
      "El enlace debe ser el del código QR del carné (con el código de seguridad). El número solo no basta."
    ),
    "Não reconheci o link. Cole o endereço que abre ao ler o QR code da carteirinha." -> (
      "Link not recognised. Paste the address that opens when you scan the card's QR code.",
      "No reconocimos el enlace. Pega la dirección que se abre al leer el código QR del carné."
    ),
    "O Chess ID não confirmou essa CNE." -> (
      "Chess ID did not confirm this CNE.",
      "Chess ID no confirmó esta CNE."
    ),
    "O código de segurança do QR não foi aceito pelo Chess ID." -> (
      "Chess ID did not accept the QR security code.",
      "Chess ID no aceptó el código de seguridad del QR."
    ),
    "Essa CNE está vencida. Renove no Chess ID e tente de novo." -> (
      "This CNE has expired. Renew it on Chess ID and try again.",
      "Esta CNE está vencida. Renuévala en Chess ID e inténtalo de nuevo."
    ),
    "O Chess ID não encontrou essa CNE." -> (
      "Chess ID could not find this CNE.",
      "Chess ID no encontró esta CNE."
    ),
    "Essa CNE não está válida no Chess ID." -> (
      "This CNE is not valid on Chess ID.",
      "Esta CNE no es válida en Chess ID."
    ),
    "Essa CNE não pode ser usada para o selo." -> (
      "This CNE cannot be used for the badge.",
      "Esta CNE no se puede usar para la insignia."
    ),
    "Resposta inesperada do Chess ID." -> (
      "Unexpected answer from Chess ID.",
      "Respuesta inesperada de Chess ID."
    ),
    "Muitas tentativas. Espere uma hora e tente de novo." -> (
      "Too many attempts. Wait one hour and try again.",
      "Demasiados intentos. Espera una hora e inténtalo de nuevo."
    ),
    "O código de segurança do QR não confere. Use o link do QR da carteirinha atual." -> (
      "The QR security code doesn't match. Use the QR link of the current card.",
      "El código de seguridad del QR no coincide. Usa el enlace del QR del carné actual."
    ),
    "Número de registro inválido." -> ("Invalid registration number.", "Número de registro no válido."),
    "O Chess ID pediu para esperar. Tente de novo em alguns minutos." -> (
      "Chess ID asked us to wait. Try again in a few minutes.",
      "Chess ID pidió esperar. Inténtalo de nuevo en unos minutos."
    ),
    "Não consegui falar com o Chess ID agora. Tente de novo mais tarde." -> (
      "Could not reach Chess ID right now. Try again later.",
      "No pudimos comunicarnos con Chess ID ahora. Inténtalo más tarde."
    ),
    "Essa CNE já está ligada a outra conta do Showdrez Play." -> (
      "This CNE is already linked to another Showdrez Play account.",
      "Esta CNE ya está vinculada a otra cuenta de Showdrez Play."
    )
  )

  // avisos com um valor no meio
  private val comValor = List(
    (
      "^Escolha uma destas opções: (.+)$".r,
      "Must be one of: {}",
      "Elige una de estas opciones: {}"
    ),
    (
      "^Não pode ter mais de (.+) emojis ou outros símbolos$".r,
      "Must not contain more than {} emojis or other symbols",
      "No puede tener más de {} emojis u otros símbolos"
    ),
    (
      "^A data precisa ser antes de (.+)$".r,
      "The date must be set before {}",
      "La fecha debe ser anterior a {}"
    ),
    (
      "^Máximo de emparceiramentos proibidos: (.+)$".r,
      "Maximum forbidden pairings: {}",
      "Máximo de emparejamientos prohibidos: {}"
    ),
    (
      "^Máximo de emparceiramentos manuais: (.+)$".r,
      "Maximum manual pairings: {}",
      "Máximo de emparejamientos manuales: {}"
    ),
    (
      "^Uma batalha de equipes pode ter no máximo (.+) equipes\\.$".r,
      "A team battle can have at most {} teams.",
      "Una batalla de equipos puede tener como máximo {} equipos."
    ),
    (
      "^A imagem passa de (.+) MB\\.$".r,
      "The image is larger than {} MB.",
      "La imagen supera los {} MB."
    )
  )
