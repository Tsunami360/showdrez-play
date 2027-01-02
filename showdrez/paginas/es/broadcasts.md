---
chave: broadcasts
titulo: Sobre las transmisiones
---
Una transmisión muestra, en vivo, las partidas de un torneo que se juega en otro lugar: en una sala, con tableros electrónicos o con alguien anotando las jugadas.

## Cómo verlas

- Abre **Ver > [Transmisiones](/broadcast)** y elige el torneo. No hace falta cuenta.
- En **Tableros** aparecen todas las partidas de la ronda. Toca una para seguirla jugada a jugada, con análisis del ordenador.
- Las jugadas llegan solas, sin recargar la página. Algunas organizaciones piden un retraso de unos minutos.
- Con una cuenta, suscríbete para saber cuándo empieza la próxima ronda.

La página de transmisiones muestra las **oficiales**, elegidas por el equipo de Showdrez. Las **de la comunidad** se abren con el enlace que comparte la organización.

## ¿Quieres transmitir tu torneo?

Solo las cuentas autorizadas crean transmisiones. Para pedir la autorización, escribe a **showdrez@gmail.com** con:

1. el nombre de tu cuenta en Showdrez Play;
2. el nombre, la ciudad y las fechas del torneo;
3. de dónde vendrán las jugadas (mira las fuentes abajo).

Con la cuenta autorizada, abre **Transmisiones > Mis transmisiones** y crea una nueva. Primero registras el torneo y después cada ronda.

## De dónde pueden venir las jugadas

### LiveChess Cloud (tableros DGT)

Elige **Un enlace de PGN o de LiveChess Cloud (DGT)** y pega la dirección de la transmisión con el número de ronda al final: `https://view.livechesscloud.com/#código-del-torneo/1`.

### Enlace de PGN

Sirve la dirección pública de cualquier archivo PGN que se actualice durante la ronda. Showdrez consulta el enlace cada pocos segundos. Debe abrirse sin contraseña y sin redirigir a otro.

### Showdrez Live

[Showdrez Live](https://live.showdrez.com) es nuestra aplicación de planilla electrónica. En el panel del árbitro de Live, abre el torneo, entra en la sección de transmisión, busca el enlace de PGN de cada ronda y cópialo. Aquí, elige **Un enlace de PGN o de LiveChess Cloud (DGT)** y pégalo. Es así: `https://live.showdrez.com/api/live/v1/nombre-del-torneo/rodada/1.pgn`.

Deja vacío el campo **Retraso en segundos**: el retraso configurado en Live ya viene aplicado, y los dos se sumarían.

### Envío por la API

Para programas que mandan las jugadas directamente. Elige **Envío por la API o subida de PGN** y guarda la ronda: la pantalla muestra la dirección de envío. El programa necesita una [clave de acceso](/account/oauth/token) con el permiso `study:write`. En cada jugada envía el PGN de las partidas con todas las jugadas hasta ese momento:

```
POST https://showdrez.com/api/broadcast/round/CÓDIGO-DE-LA-RONDA/push
Authorization: Bearer TU-CLAVE
Content-Type: text/plain
```

La clave vale como una contraseña: no la compartas.

### Subida de PGN

Elige **Envío por la API o subida de PGN**, guarda, abre la página de la ronda, ve a la pestaña **1 Partida** (debajo del chat) y usa **Añadir nuevo capítulo**, pestaña **PGN**. Útil para publicar las partidas después de la ronda.

## Consejos

- Haz una prueba antes, con una transmisión **privada** y un PGN antiguo.
- Cada ronda muestra hasta 100 partidas.
- Comprueba que la organización del torneo permite transmitir.

¿Dudas? Mira la página de [Contacto](/contact).
