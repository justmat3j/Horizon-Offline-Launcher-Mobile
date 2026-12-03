#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
pub fn android_main(app: android_activity::AndroidApp) {
    let data_dir = app
        .internal_data_path()
        .expect("Android did not provide the app's internal data directory");
    std::env::set_current_dir(data_dir).expect("could not enter Hydrogen's Android data directory");
    if let Ok(name) = std::fs::read_to_string(".horizon-mobile-player-name") {
        let name = name.trim();
        if !name.is_empty()
            && name.len() <= 16
            && name
                .bytes()
                .all(|byte| byte.is_ascii_alphanumeric() || byte == b'_')
        {
            // SAFETY: this runs before Hydrogen starts any worker threads.
            unsafe { std::env::set_var("HORIZON_PLAYER_NAME", name) };
        }
    }
    horizon_client::entry::main_android(app);
}
