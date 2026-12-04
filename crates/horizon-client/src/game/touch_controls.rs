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
}

#[derive(Clone, Copy)]
struct Button {
    input: Input,
    x: f32,
    y: f32,
    width: f32,
    height: f32,
    label: &'static str,
    visible: bool,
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
        self.screen != Screen::Playing
            || self.container.is_some()
            || self.station.is_some()
            || self.craft_table.is_some()
    }

    fn touch_controls_visible(&self) -> bool {
        (self.screen == Screen::Playing
            || self.screen == Screen::Chat
            || (self.touch_controls_gui_open() && self.player.is_some()))
            && self.title.is_none()
            && self.player.is_some()
            && !self.options.headless
            && !self.screen_over_playing()
            && self.sleeping.is_none()
            && !self.prompt_open()
            && !self.dialog_open()
            && self.server_packs.prompt.is_none()
            && self.studio_replay.is_none()
    }

    fn touch_controls_buttons(&self, width: f32, height: f32) -> Vec<Button> {
        if self.screen == Screen::Chat {
            return vec![top_button(Input::Key(KeyCode::Escape), width - 54.0, "ESC")];
        }
        if self.touch_controls_gui_open() {
            return gui_buttons(width, height, self.settings.controller.show_gamepad_in_guis);
        }
        buttons(width, height, true, self.ui.hide_gui)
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
        }
    }
}

fn top_button(input: Input, x: f32, label: &'static str) -> Button {
    Button {
        input,
        x,
        y: 14.0,
        width: 40.0,
        height: 40.0,
        label,
        visible: true,
    }
}

fn gui_buttons(width: f32, height: f32, show_gamepad: bool) -> Vec<Button> {
    let mut controls = if show_gamepad {
        let mut controls = buttons(width, height, false, false);
        if let Some(inventory) = controls
            .iter_mut()
            .find(|button| button.input == Input::Key(KeyCode::KeyE))
        {
            inventory.x -= 46.0;
        }
        controls
    } else {
        Vec::new()
    };
    controls.push(top_button(Input::Key(KeyCode::Escape), width - 54.0, "ESC"));
    controls
}

fn buttons(width: f32, height: f32, hotbar: bool, gui_hidden: bool) -> Vec<Button> {
    let size = 56.0;
    let make = |input, x, y, label| Button {
        input,
        x,
        y,
        width: size,
        height: size,
        label,
        visible: true,
    };
    let dpad_left = 14.0;
    // Keep the bottom row clear of Android's gesture edge.
    let dpad_top = height - (size * 3.0 + 2.0 * 8.0 + 36.0);
    let right = width - size - 14.0;
    let left_of_right = right - size - 8.0;
    let top_size = 40.0;
    let top_gap = 6.0;
    let top_start = (width - (top_size * 4.0 + top_gap * 3.0)) / 2.0;
    let mut result = vec![
        make(
            Input::Key(KeyCode::KeyW),
            dpad_left + size + 8.0,
            dpad_top,
            "W",
        ),
        make(
            Input::Key(KeyCode::KeyA),
            dpad_left,
            dpad_top + size + 8.0,
            "A",
        ),
        make(
            Input::Key(KeyCode::ShiftLeft),
            dpad_left + size + 8.0,
            dpad_top + size + 8.0,
            "CROUCH",
        ),
        make(
            Input::Key(KeyCode::KeyD),
            dpad_left + (size + 8.0) * 2.0,
            dpad_top + size + 8.0,
            "D",
        ),
        make(
            Input::Key(KeyCode::KeyS),
            dpad_left + size + 8.0,
            dpad_top + (size + 8.0) * 2.0,
            "S",
        ),
        make(
            Input::Mouse(MouseButton::Left),
            right,
            height - size - 38.0,
            "HIT",
        ),
        make(
            Input::Key(KeyCode::Space),
            right,
            height - (size * 2.0 + 46.0),
            "JUMP",
        ),
        make(
            Input::Mouse(MouseButton::Right),
            left_of_right,
            height - size - 38.0,
            "USE",
        ),
        top_button(Input::Key(KeyCode::KeyE), width - top_size - 14.0, "INV"),
        top_button(Input::Key(KeyCode::Escape), top_start, "MENU"),
        top_button(
            Input::Key(KeyCode::F3),
            top_start + top_size + top_gap,
            "F3",
        ),
        top_button(
            Input::Key(KeyCode::F5),
            top_start + (top_size + top_gap) * 2.0,
            "F5",
        ),
        top_button(
            Input::Key(KeyCode::KeyT),
            top_start + (top_size + top_gap) * 3.0,
            "CHAT",
        ),
        top_button(
            Input::Key(KeyCode::F1),
            14.0,
            if gui_hidden { "SHOW" } else { "HIDE" },
        ),
    ];
    if hotbar {
        for i in 0..9 {
            let key = [
                KeyCode::Digit1,
                KeyCode::Digit2,
                KeyCode::Digit3,
                KeyCode::Digit4,
                KeyCode::Digit5,
                KeyCode::Digit6,
                KeyCode::Digit7,
                KeyCode::Digit8,
                KeyCode::Digit9,
            ][i];
            result.push(Button {
                input: Input::Key(key),
                x: width / 2.0 - 91.0 + i as f32 * 20.0,
                y: height - 22.0,
                width: 20.0,
                height: 22.0,
                label: "",
                visible: false,
            });
        }
    }
    result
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
                point.0 >= b.x
                    && point.0 < b.x + b.width
                    && point.1 >= b.y
                    && point.1 < b.y + b.height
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

/// Draw the touch controls over gameplay and, by preference, open GUIs. Hiding them also
/// releases held inputs, so opening a screen cannot leave a movement key down.
pub(super) fn draw(game: &mut Game<'_>, batch: &mut HudBatch) {
    if !game.touch_controls_visible() {
        release_all(game);
        return;
    }
    let atlas = &game.gui.atlas;
    for button in game.touch_controls_buttons(batch.width, batch.height) {
        if !button.visible {
            continue;
        }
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
        batch.fill(atlas, button.x, button.y, button.width, button.height, fill);
        batch.fill(atlas, button.x, button.y, button.width, 1.0, edge);
        batch.fill(
            atlas,
            button.x,
            button.y + button.height - 1.0,
            button.width,
            1.0,
            edge,
        );
        batch.fill(atlas, button.x, button.y, 1.0, button.height, edge);
        batch.fill(
            atlas,
            button.x + button.width - 1.0,
            button.y,
            1.0,
            button.height,
            edge,
        );
        let text_width = HudBatch::text_width(atlas, button.label);
        let text_x = button.x + (button.width - text_width) / 2.0;
        let text_y = button.y + (button.height - 8.0) / 2.0;
        batch.text(atlas, button.label, text_x, text_y, u32::MAX, true);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn gui_controls_always_have_an_escape_button_without_overlapping_inventory() {
        let escape =
            |button: &Button| button.input == Input::Key(KeyCode::Escape) && button.label == "ESC";
        let controls = gui_buttons(800.0, 600.0, false);
        assert_eq!(controls.len(), 1);
        assert!(controls.iter().any(escape));

        let controls = gui_buttons(800.0, 600.0, true);
        let inventory = controls
            .iter()
            .find(|button| button.input == Input::Key(KeyCode::KeyE))
            .unwrap();
        let escape = controls.iter().find(|button| escape(button)).unwrap();
        assert!(inventory.x + inventory.width <= escape.x);
    }
}
