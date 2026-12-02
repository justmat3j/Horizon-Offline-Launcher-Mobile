//! On-screen controls for Android: a small Bedrock-style movement pad and
//! action buttons drawn by the game's HUD and routed through its key mappings.
use super::{Game, Screen};
use horizon_client::{
    debug_keys::KeyAction,
    held::Source,
    hud::{HudBatch, rgba},
};
use std::collections::HashMap;
use winit::{
    event::{MouseButton, TouchPhase},
    keyboard::KeyCode,
};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Hash)]
enum Input {
    Key(KeyCode),
    Mouse(MouseButton),
    GuiClose,
}

#[derive(Clone, Copy)]
struct Button {
    input: Input,
    x: f32,
    y: f32,
    size: f32,
    label: &'static str,
}

#[derive(Default)]
pub(super) struct TouchControls {
    /// A touch keeps the button it started on until it lifts, even if it drifts outside.
    active: HashMap<u64, Input>,
}

/// Convert window-pixel input to the GUI coordinates of the capped render surface.
pub(super) fn logical_position(game: &Game<'_>, x: f64, y: f64) -> Option<(f32, f32)> {
    game.pointer_gui_position(x, y)
}

impl Game<'_> {
    fn touch_controls_gui_open(&self) -> bool {
        matches!(
            self.screen,
            Screen::Inventory | Screen::Creative | Screen::Paused
        ) || self.container.is_some()
            || self.station.is_some()
            || self.craft_table.is_some()
    }

    fn touch_controls_visible(&self) -> bool {
        matches!(
            self.screen,
            Screen::Playing | Screen::Inventory | Screen::Creative | Screen::Paused
        ) && self.title.is_none()
            && self.player.is_some()
            && !self.options.headless
            && !self.ui.hide_gui
            && !self.screen_over_playing()
            && self.sleeping.is_none()
            && !self.prompt_open()
            && !self.dialog_open()
            && self.server_packs.prompt.is_none()
            && self.studio_replay.is_none()
    }

    fn touch_controls_buttons(&self, width: f32, height: f32) -> Vec<Button> {
        if self.touch_controls_gui_open() {
            let size = 38.0;
            return vec![Button {
                input: Input::GuiClose,
                x: width - size - 14.0,
                y: 14.0,
                size,
                label: "ESC",
            }];
        }
        buttons(width, height)
    }

    fn touch_controls_release(&mut self, input: Input) {
        let still_held = self
            .touch_controls
            .active
            .values()
            .any(|held| *held == input);
        if still_held {
            return;
        }
        match input {
            Input::Key(key) => {
                if key == KeyCode::F3 {
                    self.physical_keys.remove(&key);
                    if self.debug_key(key, KeyAction::Release) {
                        return;
                    }
                }
                if let Err(error) = self.mapped_key_event(key, false, false) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
            Input::Mouse(button) => {
                if let Err(error) = self.mouse_mapping(button, false, Source::Keyboard) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
            Input::GuiClose => {
                if let Err(error) = self.mapped_key_event(KeyCode::Escape, false, false) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
        }
    }

    fn touch_controls_press(&mut self, id: u64, input: Input) {
        if self
            .touch_controls
            .active
            .iter()
            .any(|(touch, held)| *touch != id && *held == input)
        {
            return;
        }
        match input {
            Input::Key(key) => {
                if key == KeyCode::F3 {
                    self.physical_keys.insert(key);
                    if self.debug_key(key, KeyAction::Press) {
                        return;
                    }
                }
                if let Err(error) = self.mapped_key_event(key, true, false) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
            Input::Mouse(button) => {
                if let Err(error) = self.mouse_mapping(button, true, Source::Keyboard) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
            Input::GuiClose => {
                if self.screen == Screen::Playing {
                    self.close_container();
                    self.capture(true);
                } else if let Err(error) = self.mapped_key_event(KeyCode::Escape, true, false) {
                    log::warn!("Horizon touch controls: {error}");
                }
            }
        }
    }
}

fn buttons(width: f32, height: f32) -> Vec<Button> {
    let size = 38.0;
    let dpad_left = 14.0;
    // Keep the bottom row clear of Android's gesture edge.
    let dpad_top = height - 136.0;
    let right = width - size - 14.0;
    let left_of_right = right - size - 8.0;
    let top_start = (width - (size * 4.0 + 8.0 * 3.0)) / 2.0;
    vec![
        Button {
            input: Input::Key(KeyCode::KeyW),
            x: dpad_left + size + 8.0,
            y: dpad_top,
            size,
            label: "W",
        },
        Button {
            input: Input::Key(KeyCode::KeyA),
            x: dpad_left,
            y: dpad_top + size + 8.0,
            size,
            label: "A",
        },
        Button {
            input: Input::Key(KeyCode::ShiftLeft),
            x: dpad_left + size + 8.0,
            y: dpad_top + size + 8.0,
            size,
            label: "CROUCH",
        },
        Button {
            input: Input::Key(KeyCode::KeyD),
            x: dpad_left + (size + 8.0) * 2.0,
            y: dpad_top + size + 8.0,
            size,
            label: "D",
        },
        Button {
            input: Input::Key(KeyCode::KeyS),
            x: dpad_left + size + 8.0,
            y: dpad_top + (size + 8.0) * 2.0,
            size,
            label: "S",
        },
        Button {
            input: Input::Mouse(MouseButton::Left),
            x: right,
            y: height - 104.0,
            size,
            label: "HIT",
        },
        Button {
            input: Input::Key(KeyCode::Space),
            x: right,
            y: height - 150.0,
            size,
            label: "JUMP",
        },
        Button {
            input: Input::Mouse(MouseButton::Right),
            x: left_of_right,
            y: height - 104.0,
            size,
            label: "USE",
        },
        Button {
            input: Input::Key(KeyCode::KeyE),
            x: width - size - 14.0,
            y: 14.0,
            size,
            label: "INV",
        },
        Button {
            input: Input::Key(KeyCode::Escape),
            x: top_start,
            y: 14.0,
            size,
            label: "MENU",
        },
        Button {
            input: Input::Key(KeyCode::F3),
            x: top_start + size + 8.0,
            y: 14.0,
            size,
            label: "F3",
        },
        Button {
            input: Input::Key(KeyCode::F5),
            x: top_start + (size + 8.0) * 2.0,
            y: 14.0,
            size,
            label: "F5",
        },
        Button {
            input: Input::Key(KeyCode::KeyT),
            x: top_start + (size + 8.0) * 3.0,
            y: 14.0,
            size,
            label: "CHAT",
        },
    ]
}

/// Capture Android touches that begin on a button. World touches outside the
/// controls continue through the ordinary look and interaction path.
pub(super) fn handle(game: &mut Game<'_>, id: u64, phase: TouchPhase, x: f64, y: f64) -> bool {
    if matches!(phase, TouchPhase::Ended | TouchPhase::Cancelled) {
        if let Some(input) = game.touch_controls.active.remove(&id) {
            game.touch_controls_release(input);
            return true;
        }
        return false;
    }
    if phase == TouchPhase::Started {
        if !game.touch_controls_visible() {
            return false;
        }
        let Some(point) = logical_position(game, x, y) else {
            return false;
        };
        let size = game
            .renderer
            .as_ref()
            .map(|r| HudBatch::new([r.config.width, r.config.height]))
            .map(|b| (b.width, b.height));
        let Some((width, height)) = size else {
            return false;
        };
        let Some(button) = game
            .touch_controls_buttons(width, height)
            .into_iter()
            .find(|b| {
                point.0 >= b.x && point.0 < b.x + b.size && point.1 >= b.y && point.1 < b.y + b.size
            })
        else {
            return false;
        };
        game.touch_controls.active.insert(id, button.input);
        game.touch_controls_press(id, button.input);
        game.last_input = std::time::Instant::now();
        return true;
    }
    game.touch_controls.active.contains_key(&id)
}

pub(super) fn release_all(game: &mut Game<'_>) {
    let active = std::mem::take(&mut game.touch_controls.active);
    let mut released = std::collections::HashSet::new();
    for input in active.into_values() {
        if released.insert(input) {
            game.touch_controls_release(input);
        }
    }
}

/// Draw the touch controls only over active gameplay. Hiding them also
/// releases held inputs, so opening a screen cannot leave a movement key down.
pub(super) fn draw(game: &mut Game<'_>, batch: &mut HudBatch) {
    if !game.touch_controls_visible() {
        release_all(game);
        return;
    }
    let atlas = &game.gui.atlas;
    for button in game.touch_controls_buttons(batch.width, batch.height) {
        let pressed = game
            .touch_controls
            .active
            .values()
            .any(|input| *input == button.input);
        let fill = if pressed {
            rgba(116, 94, 168, 190)
        } else {
            rgba(24, 21, 33, 118)
        };
        let edge = rgba(224, 214, 248, if pressed { 230 } else { 160 });
        batch.fill(atlas, button.x, button.y, button.size, button.size, fill);
        batch.fill(atlas, button.x, button.y, button.size, 1.0, edge);
        batch.fill(
            atlas,
            button.x,
            button.y + button.size - 1.0,
            button.size,
            1.0,
            edge,
        );
        batch.fill(atlas, button.x, button.y, 1.0, button.size, edge);
        batch.fill(
            atlas,
            button.x + button.size - 1.0,
            button.y,
            1.0,
            button.size,
            edge,
        );
        let text_width = HudBatch::text_width(atlas, button.label);
        let text_x = button.x + (button.size - text_width) / 2.0;
        let text_y = button.y + (button.size - 8.0) / 2.0;
        batch.text(atlas, button.label, text_x, text_y, u32::MAX, true);
    }
}
