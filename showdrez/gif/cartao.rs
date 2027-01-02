//! Showdrez: link preview card of a game (1200x630 JPEG). All the texts come ready from lila.

use std::sync::{LazyLock, OnceLock};

use axum::{
    Json,
    http::{StatusCode, header::CONTENT_TYPE},
    response::{IntoResponse, Response},
};
use jpeg_encoder::{ColorType, Encoder, SamplingFactor};
use rusttype::{Font, Scale, point};
use serde::Deserialize;
use serde_with::{DisplayFromStr, serde_as};
use shakmaty::{fen::Fen, uci::UciMove};

use crate::{
    api::{CheckSquare, Orientation},
    assets::{BoardTheme, PieceSet},
    render::board_rgb,
    theme::Themes,
};

const W: usize = 1200;
const H: usize = 630;
const BOARD: usize = 540;
const BOARD_LEFT: usize = 45;
const BOARD_TOP: usize = 45;
const LEFT: f32 = 636.0;
const RIGHT: f32 = 1156.0;

type Rgb = [f32; 3];
const GOLD: Rgb = [232.0, 178.0, 58.0];
const PURPLE: Rgb = [124.0, 58.0, 237.0];
const LILAC: Rgb = [196.0, 181.0, 253.0];
const WHITE: Rgb = [255.0, 255.0, 255.0];
const GREY: Rgb = [139.0, 128.0, 166.0];

static EXTRA: LazyLock<Font<'static>> =
    LazyLock::new(|| font(include_bytes!("../theme/font/Montserrat-ExtraBold.ttf")));
static BOLD: LazyLock<Font<'static>> =
    LazyLock::new(|| font(include_bytes!("../theme/font/Montserrat-Bold.ttf")));
static SEMI: LazyLock<Font<'static>> =
    LazyLock::new(|| font(include_bytes!("../theme/font/Montserrat-SemiBold.ttf")));

fn font(data: &'static [u8]) -> Font<'static> {
    Font::try_from_bytes(data).expect("parse font")
}

#[derive(Deserialize)]
pub struct Jogador {
    #[serde(default)]
    titulo: String,
    nome: String,
    #[serde(default)]
    rating: String,
    /// "1", "0" or "½"; empty while the game is being played
    #[serde(default)]
    placar: String,
    #[serde(default)]
    venceu: bool,
}

#[serde_as]
#[derive(Deserialize)]
pub struct Cartao {
    #[serde_as(as = "DisplayFromStr")]
    fen: Fen,
    #[serde_as(as = "Option<DisplayFromStr>")]
    #[serde(default, rename = "lastMove")]
    last_move: Option<UciMove>,
    #[serde(default)]
    check: CheckSquare,
    #[serde(default)]
    orientation: Orientation,
    #[serde(default)]
    theme: BoardTheme,
    #[serde(default)]
    piece: PieceSet,
    white: Jogador,
    black: Jogador,
    ritmo: String,
    lances: String,
    resultado: String,
    #[serde(default)]
    detalhe: String,
    /// "AO VIVO" badge, in the language of the card
    #[serde(default, rename = "aoVivo")]
    ao_vivo: Option<String>,
}

struct Canvas(Vec<u8>);

impl Canvas {
    fn blend(&mut self, x: i32, y: i32, color: Rgb, alpha: f32) {
        if x < 0 || y < 0 || x >= W as i32 || y >= H as i32 || alpha <= 0.0 {
            return;
        }
        let i = (y as usize * W + x as usize) * 3;
        let a = alpha.min(1.0);
        for (p, c) in self.0[i..i + 3].iter_mut().zip(color) {
            *p = (f32::from(*p) * (1.0 - a) + c * a + 0.5) as u8;
        }
    }

    /// Rounded rectangle. `paint` gets the signed distance to the edge (negative inside) and the
    /// horizontal position (0 to 1), and returns color and opacity.
    fn rect(
        &mut self,
        (x0, y0, x1, y1): (f32, f32, f32, f32),
        radius: f32,
        margin: f32,
        paint: impl Fn(f32, f32) -> (Rgb, f32),
    ) {
        let (cx, cy) = ((x0 + x1) / 2.0, (y0 + y1) / 2.0);
        let (hw, hh) = ((x1 - x0) / 2.0 - radius, (y1 - y0) / 2.0 - radius);
        for y in (y0 - margin) as i32..=(y1 + margin) as i32 {
            for x in (x0 - margin) as i32..=(x1 + margin) as i32 {
                let (px, py) = (x as f32 + 0.5, y as f32 + 0.5);
                let (dx, dy) = ((px - cx).abs() - hw, (py - cy).abs() - hh);
                let dist = dx.max(0.0).hypot(dy.max(0.0)) + dx.max(dy).min(0.0) - radius;
                let (color, alpha) = paint(dist, (px - x0) / (x1 - x0));
                self.blend(x, y, color, alpha);
            }
        }
    }

    fn fill(&mut self, area: (f32, f32, f32, f32), radius: f32, color: Rgb, alpha: f32) {
        self.rect(area, radius, 1.0, |d, _| {
            (color, (0.5 - d).clamp(0.0, 1.0) * alpha)
        });
    }

    fn border(&mut self, area: (f32, f32, f32, f32), radius: f32, width: f32, color: Rgb) {
        self.rect(area, radius, 1.0, |d, _| {
            let edge = (0.5 - d).clamp(0.0, 1.0) * (d + width + 0.5).clamp(0.0, 1.0);
            (color, edge)
        });
    }

    fn glow(&mut self, area: (f32, f32, f32, f32), radius: f32, size: f32, color: Rgb, alpha: f32) {
        self.rect(area, radius, size, |d, _| {
            let t = (1.0 - d.max(0.0) / size).clamp(0.0, 1.0);
            (color, t * t * alpha)
        });
    }

    fn text(
        &mut self,
        font: &Font,
        size: f32,
        (x, baseline): (f32, f32),
        color: Rgb,
        spacing: f32,
        text: &str,
    ) -> f32 {
        let mut pen = x;
        for c in text.chars() {
            let glyph = glyph(font, c).scaled(Scale::uniform(size));
            let advance = glyph.h_metrics().advance_width;
            let glyph = glyph.positioned(point(pen, baseline));
            if let Some(bb) = glyph.pixel_bounding_box() {
                glyph.draw(|gx, gy, v| {
                    self.blend(bb.min.x + gx as i32, bb.min.y + gy as i32, color, v);
                });
            }
            pen += advance + spacing;
        }
        pen - spacing
    }
}

/// Montserrat lacks some letters (Greek, for instance): falls back to the font of the GIFs.
fn glyph<'a>(font: &'a Font, c: char) -> rusttype::Glyph<'a> {
    static NOTO: LazyLock<Font<'static>> =
        LazyLock::new(|| font_noto(include_bytes!("../theme/font/NotoSans-Regular.ttf")));
    fn font_noto(data: &'static [u8]) -> Font<'static> {
        Font::try_from_bytes(data).expect("parse font")
    }
    let g = font.glyph(c);
    if g.id().0 == 0 { NOTO.glyph(c) } else { g }
}

fn width(font: &Font, size: f32, spacing: f32, text: &str) -> f32 {
    text.chars()
        .map(|c| {
            glyph(font, c)
                .scaled(Scale::uniform(size))
                .h_metrics()
                .advance_width
                + spacing
        })
        .sum::<f32>()
        - if text.is_empty() { 0.0 } else { spacing }
}

/// Shrinks down to `min`; if it is still too wide, cuts with "…".
fn fit(font: &Font, max: f32, min: f32, room: f32, text: &str) -> (f32, String) {
    let mut text: String = text.chars().take(80).collect();
    let mut size = max;
    while size > min && width(font, size, 0.0, &text) > room {
        size -= 1.0;
    }
    if width(font, size, 0.0, &text) > room {
        while !text.is_empty() && width(font, size, 0.0, &format!("{text}…")) > room {
            text.pop();
        }
        text = format!("{}…", text.trim_end());
    }
    (size, text)
}

fn mix(a: Rgb, b: Rgb, t: f32) -> Rgb {
    std::array::from_fn(|i| a[i] + (b[i] - a[i]) * t.clamp(0.0, 1.0))
}

/// Dark sky, purple lights and the chess floor of the Showdrez artwork. Drawn only once.
fn background() -> &'static [u8] {
    static BACKGROUND: OnceLock<Vec<u8>> = OnceLock::new();
    BACKGROUND.get_or_init(|| {
        let horizon = 496.0;
        let light = |x: f32, y: f32, cx: f32, cy: f32, rx: f32, ry: f32| {
            let d = ((x - cx) / rx).hypot((y - cy) / ry);
            (1.0 - d).max(0.0).powi(2)
        };
        let mut out = Vec::with_capacity(W * H * 3);
        for py in 0..H {
            for px in 0..W {
                let (x, y) = (px as f32 + 0.5, py as f32 + 0.5);
                let mut c = mix([9.0, 5.0, 17.0], [22.0, 11.0, 44.0], y / H as f32);
                c = mix(c, PURPLE, 0.55 * light(x, y, 300.0, 300.0, 620.0, 480.0));
                c = mix(c, PURPLE, 0.34 * light(x, y, 1150.0, 20.0, 520.0, 330.0));
                if y > horizon {
                    let depth = 60.0 / (y - horizon + 4.0);
                    let (u, v) = ((x - 600.0) * depth / 62.0 + 0.5, depth * 5.0);
                    let dark = (u.floor() + v.floor()).rem_euclid(2.0) < 1.0;
                    let tile = if dark {
                        [13.0, 7.0, 26.0]
                    } else {
                        mix(
                            [70.0, 32.0, 140.0],
                            PURPLE,
                            light(x, y, 620.0, 560.0, 700.0, 120.0),
                        )
                    };
                    c = mix(c, tile, ((y - horizon) / 46.0).min(1.0) * 0.72);
                }
                // dithering, so that the gradients do not show bands
                let noise = ((px * 7 + py * 13) % 5) as f32 * 0.25 - 0.5;
                out.extend(c.map(|v| (v + noise).clamp(0.0, 255.0) as u8));
            }
        }
        out
    })
}

fn draw_board(canvas: &mut Canvas, board: &[u8], side: usize) {
    let area = (
        BOARD_LEFT as f32,
        BOARD_TOP as f32,
        (BOARD_LEFT + BOARD) as f32,
        (BOARD_TOP + BOARD) as f32,
    );
    let frame = (area.0 - 5.0, area.1 - 5.0, area.2 + 5.0, area.3 + 5.0);
    canvas.glow(frame, 8.0, 38.0, PURPLE, 0.8);
    canvas.rect(frame, 8.0, 1.0, |d, x| {
        let shine = 1.0 - (x - 0.3).abs() * 1.3;
        let gold = mix([160.0, 108.0, 22.0], [255.0, 222.0, 128.0], shine);
        (gold, (0.5 - d).clamp(0.0, 1.0))
    });

    // area average, so that the pieces stay smooth
    let ratio = side as f32 / BOARD as f32;
    let spans: Vec<Vec<(usize, f32)>> = (0..BOARD)
        .map(|i| {
            let (from, to) = (i as f32 * ratio, (i + 1) as f32 * ratio);
            (from as usize..(to.ceil() as usize).min(side))
                .map(|s| (s, to.min(s as f32 + 1.0) - from.max(s as f32)))
                .filter(|(_, weight)| *weight > 0.0)
                .collect()
        })
        .collect();
    for (y, rows) in spans.iter().enumerate() {
        for (x, cols) in spans.iter().enumerate() {
            let mut sum = [0.0f32; 3];
            for (sy, wy) in rows {
                for (sx, wx) in cols {
                    let i = (sy * side + sx) * 3;
                    for (s, p) in sum.iter_mut().zip(&board[i..i + 3]) {
                        *s += f32::from(*p) * wx * wy;
                    }
                }
            }
            let i = ((BOARD_TOP + y) * W + BOARD_LEFT + x) * 3;
            for (p, s) in canvas.0[i..i + 3].iter_mut().zip(sum) {
                *p = (s / (ratio * ratio) + 0.5) as u8;
            }
        }
    }
}

fn draw_player(canvas: &mut Canvas, player: &Jogador, white: bool, top: f32) {
    let area = (LEFT, top, RIGHT, top + 98.0);
    if player.venceu {
        canvas.glow(area, 16.0, 16.0, GOLD, 0.22);
        canvas.fill(area, 16.0, [38.0, 20.0, 72.0], 0.95);
        canvas.border(area, 16.0, 2.5, GOLD);
    } else {
        canvas.fill(area, 16.0, [24.0, 14.0, 46.0], 0.9);
        canvas.border(area, 16.0, 1.5, [74.0, 48.0, 128.0]);
    }

    // without a rating (computer, anonymous), the name goes to the middle
    let drop = if player.rating.is_empty() { 14.0 } else { 0.0 };
    let disc = (
        LEFT + 22.0,
        top + 24.0 + drop,
        LEFT + 46.0,
        top + 48.0 + drop,
    );
    canvas.fill(
        disc,
        12.0,
        if white { WHITE } else { [12.0, 8.0, 20.0] },
        1.0,
    );
    canvas.border(disc, 12.0, 2.0, if white { WHITE } else { LILAC });

    let score_room = if player.placar.is_empty() { 20.0 } else { 78.0 };
    let mut x = LEFT + 62.0;
    let mut room = RIGHT - score_room - x;
    let whole = if player.titulo.is_empty() {
        player.nome.clone()
    } else {
        format!("{} {}", player.titulo, player.nome)
    };
    let (size, _) = fit(&BOLD, 40.0, 27.0, room, &whole);
    if !player.titulo.is_empty() {
        let after = canvas.text(
            &EXTRA,
            size,
            (x, top + 49.0 + drop),
            GOLD,
            0.0,
            &player.titulo,
        );
        room -= after + size * 0.28 - x;
        x = after + size * 0.28;
    }
    let (size, name) = fit(&BOLD, size, 24.0, room, &player.nome);
    canvas.text(&BOLD, size, (x, top + 49.0 + drop), WHITE, 0.0, &name);
    canvas.text(
        &SEMI,
        29.0,
        (LEFT + 62.0, top + 82.0),
        LILAC,
        0.0,
        &player.rating,
    );

    if !player.placar.is_empty() {
        let w = width(&EXTRA, 62.0, 0.0, &player.placar);
        canvas.text(
            &EXTRA,
            62.0,
            (RIGHT - 40.0 - w / 2.0, top + 69.0),
            if player.venceu { GOLD } else { GREY },
            0.0,
            &player.placar,
        );
    }
}

fn draw(themes: &'static Themes, card: Cartao) -> Vec<u8> {
    let mut canvas = Canvas(background().to_vec());

    let (board, side) = board_rgb(
        themes,
        card.theme,
        card.piece,
        card.orientation,
        card.fen,
        card.last_move,
        card.check,
    );
    draw_board(&mut canvas, &board, side);

    // pace on the left, number of moves (or the live badge) on the right
    let moves_w = width(&SEMI, 30.0, 0.0, &card.lances);
    let mut right = RIGHT;
    if let Some(live) = &card.ao_vivo {
        let w = width(&EXTRA, 27.0, 1.5, live) + 52.0;
        let area = (right - w, 44.0, right, 86.0);
        canvas.glow(area, 21.0, 18.0, GOLD, 0.35);
        canvas.fill(area, 21.0, GOLD, 1.0);
        let ink = [30.0, 14.0, 52.0];
        canvas.fill((area.0 + 16.0, 59.0, area.0 + 28.0, 71.0), 6.0, ink, 1.0);
        canvas.text(&EXTRA, 27.0, (area.0 + 36.0, 74.0), ink, 1.5, live);
        right -= w;
    } else {
        canvas.text(
            &SEMI,
            30.0,
            (right - moves_w, 77.0),
            LILAC,
            0.0,
            &card.lances,
        );
        right -= moves_w;
    }
    let (size, pace) = fit(&EXTRA, 38.0, 22.0, right - LEFT - 24.0, &card.ritmo);
    canvas.text(&EXTRA, size, (LEFT, 79.0), GOLD, 0.0, &pace);

    // the player at the bottom of the board stays at the bottom here too
    let (top, bottom) = card
        .orientation
        .fold((&card.black, false), (&card.white, true));
    draw_player(&mut canvas, top, bottom, 108.0);
    let (player, white) = card
        .orientation
        .fold((&card.white, true), (&card.black, false));
    draw_player(&mut canvas, player, white, 218.0);

    let room = RIGHT - LEFT;
    let (size, result) = fit(&EXTRA, 56.0, 30.0, room, &card.resultado);
    let x = LEFT + (room - width(&EXTRA, size, 0.0, &result)) / 2.0;
    canvas.text(&EXTRA, size, (x, 387.0), WHITE, 0.0, &result);

    if !card.detalhe.is_empty() {
        let area = (LEFT, 412.0, RIGHT, 482.0);
        canvas.glow(area, 35.0, 24.0, [168.0, 60.0, 255.0], 0.5);
        canvas.rect(area, 35.0, 1.0, |d, x| {
            let color = mix(PURPLE, [88.0, 28.0, 190.0], (x - 0.5).abs() * 2.0);
            (color, (0.5 - d).clamp(0.0, 1.0))
        });
        canvas.border(area, 35.0, 2.0, [192.0, 132.0, 252.0]);
        let (size, detail) = fit(&BOLD, 39.0, 24.0, room - 50.0, &card.detalhe);
        let x = LEFT + (room - width(&BOLD, size, 0.0, &detail)) / 2.0;
        canvas.text(&BOLD, size, (x, 459.0), WHITE, 0.0, &detail);
    }

    let site = "showdrez.com";
    let w = width(&SEMI, 32.0, 0.0, site);
    canvas.text(&SEMI, 32.0, (RIGHT - w, 572.0), LILAC, 0.0, site);

    canvas.0
}

pub async fn cartao(themes: &'static Themes, Json(card): Json<Cartao>) -> Response {
    let pixels = draw(themes, card);
    let mut jpeg = Vec::with_capacity(160 * 1024);
    let mut encoder = Encoder::new(&mut jpeg, 90);
    encoder.set_sampling_factor(SamplingFactor::F_1_1);
    encoder.set_optimized_huffman_tables(true);
    match encoder.encode(&pixels, W as u16, H as u16, ColorType::Rgb) {
        Ok(()) => ([(CONTENT_TYPE, "image/jpeg")], jpeg).into_response(),
        Err(_) => StatusCode::INTERNAL_SERVER_ERROR.into_response(),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn card(json: &str) -> Vec<u8> {
        let themes: &'static Themes = Box::leak(Box::new(Themes::new()));
        draw(themes, serde_json::from_str(json).expect("card"))
    }

    #[test]
    fn draws_extreme_names() {
        for name in ["a", "Щукин Ωμέγα 漢字", &"W".repeat(300), ""] {
            let json = format!(
                r#"{{"fen":"8/8/8/4k3/8/4K3/8/8 w - - 0 1","ritmo":"Blitz 3+2","lances":"60 lances","resultado":"{name} venceu",
                "white":{{"titulo":"GMF","nome":"{name}","rating":"2500","placar":"½"}},"black":{{"nome":"{name}"}}}}"#
            );
            assert_eq!(card(&json).len(), W * H * 3);
        }
    }

    #[test]
    fn long_text_is_cut_to_fit() {
        let (size, text) = fit(&BOLD, 40.0, 24.0, 300.0, &"Wm".repeat(60));
        assert!(text.ends_with('…') && width(&BOLD, size, 0.0, &text) <= 300.0);
    }
}
