#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
pub fn android_main(app: android_activity::AndroidApp) {
    let data_dir = app
        .internal_data_path()
        .expect("Android did not provide the app's internal data directory");
    std::env::set_current_dir(data_dir).expect("could not enter Horizon's Android data directory");
    horizon_client::entry::main();
}
