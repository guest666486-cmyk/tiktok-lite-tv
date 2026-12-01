use jni::objects::{JObject, JValue};

fn url_allowed(url: &str) -> bool {
    let u = url.to_lowercase();
    if u.starts_with("about:blank") || u.starts_with("data:") || u.starts_with("blob:") {
        return true;
    }
    // Chan Live / Shop
    if u.contains("/live")
        || u.contains("/shop")
        || u.contains("webcast.tiktok.com")
        || u.contains("shop.tiktok.com")
        || u.contains("tiktokglobalshop.com")
    {
        return false;
    }
    // Cho phep TikTok va cac nha cung cap dang nhap
    u.contains("tiktok.com")
        || u.contains("tiktokcdn.com")
        || u.contains("google.com")
        || u.contains("gstatic.com")
        || u.contains("facebook.com")
        || u.contains("apple.com")
        || u.contains("appleid.apple.com")
}

#[no_mangle]
pub extern "system" fn Java_com_tiktoklite_tv_PolicyClient_shouldAllow<'caller>(
    mut env: jni::EnvUnowned<'caller>,
    _class: jni::objects::JClass<'caller>,
    url: jni::objects::JString<'caller>,
) -> jni::sys::jboolean {
    use jni::errors::ThrowRuntimeExAndDefault;
    env.with_env(|env| -> jni::errors::Result<_> {
        let url_str: String = env.get_string(&url).map(|s| s.into()).unwrap_or_default();
        Ok(url_allowed(&url_str))
    })
    .resolve::<ThrowRuntimeExAndDefault>()
}

#[no_mangle]
pub extern "system" fn Java_com_tiktoklite_tv_MainActivity_nativeStart<'caller>(
    mut env: jni::EnvUnowned<'caller>,
    _this: JObject<'caller>,
    activity: JObject<'caller>,
) -> jni::sys::jboolean {
    use jni::errors::ThrowRuntimeExAndDefault;
    env.with_env(|env| -> jni::errors::Result<_> {
        setup_webview(env, &activity)?;
        Ok(true)
    })
    .resolve::<ThrowRuntimeExAndDefault>()
}

fn setup_webview(env: &mut jni::Env, activity: &JObject) -> jni::errors::Result<()> {
    // --- WebView ---
    let webview_cls = env.find_class(jni::jni_str!("android/webkit/WebView"))?;
    let webview = env.new_object(
        webview_cls,
        jni::jni_sig!("(Landroid/content/Context;)V"),
        &[JValue::Object(activity)],
    )?;

    // --- Settings ---
    let settings = env
        .call_method(
            &webview,
            jni::jni_str!("getSettings"),
            jni::jni_sig!("()Landroid/webkit/WebSettings;"),
            &[],
        )?
        .l()?;

    let _ = env.call_method(
        &settings,
        jni::jni_str!("setJavaScriptEnabled"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setDomStorageEnabled"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setDatabaseEnabled"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setMediaPlaybackRequiresUserGesture"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(false)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setUseWideViewPort"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setLoadWithOverviewMode"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setAllowFileAccess"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(false)],
    );
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setJavaScriptCanOpenWindowsAutomatically"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(false)],
    );
    // Uu tien cache de mo lai nhanh hon (LOAD_CACHE_ELSE_NETWORK = 1)
    let _ = env.call_method(
        &settings,
        jni::jni_str!("setCacheMode"),
        jni::jni_sig!("(I)V"),
        &[JValue::Int(1)],
    );

    // User agent may tinh (desktop) - TikTok tra ve giao dien web day du, on dinh tren TV
    if let Ok(ua) = env.new_string(
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 \
         (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36",
    ) {
        let _ = env.call_method(
            &settings,
            jni::jni_str!("setUserAgentString"),
            jni::jni_sig!("(Ljava/lang/String;)V"),
            &[JValue::Object(&ua)],
        );
    }

    // --- Cookie (de dang nhap TikTok) ---
    if let Ok(client_cls) = env.find_class(jni::jni_str!("com/tiktoklite/tv/PolicyClient")) {
        let _ = env.call_static_method(
            &client_cls,
            jni::jni_str!("enableCookies"),
            jni::jni_sig!("(Landroid/webkit/WebView;)V"),
            &[JValue::Object(&webview)],
        );
    }

    // --- WebChromeClient (video / fullscreen) ---
    if let Ok(chrome_cls) = env.find_class(jni::jni_str!("com/tiktoklite/tv/ChromeClient")) {
        if let Ok(chrome) = env.new_object(&chrome_cls, jni::jni_sig!("()V"), &[]) {
            let _ = env.call_method(
                &webview,
                jni::jni_str!("setWebChromeClient"),
                jni::jni_sig!("(Landroid/webkit/WebChromeClient;)V"),
                &[JValue::Object(&chrome)],
            );
        }
    }

    // --- WebViewClient (PolicyClient) ---
    let client_cls = env.find_class(jni::jni_str!("com/tiktoklite/tv/PolicyClient"))?;
    let client = env.new_object(client_cls, jni::jni_sig!("()V"), &[])?;
    let _ = env.call_method(
        &webview,
        jni::jni_str!("setWebViewClient"),
        jni::jni_sig!("(Landroid/webkit/WebViewClient;)V"),
        &[JValue::Object(&client)],
    );

    // Nen den de tranh nhay trang
    let _ = env.call_method(
        &webview,
        jni::jni_str!("setBackgroundColor"),
        jni::jni_sig!("(I)V"),
        &[JValue::Int(0xFF000000u32 as i32)],
    );

    // Cho phep WebView nhan focus / chuot
    let _ = env.call_method(
        &webview,
        jni::jni_str!("setFocusable"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &webview,
        jni::jni_str!("setFocusableInTouchMode"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );
    let _ = env.call_method(
        &webview,
        jni::jni_str!("setClickable"),
        jni::jni_sig!("(Z)V"),
        &[JValue::Bool(true)],
    );

    // --- Load URL ---
    let url = env.new_string("https://www.tiktok.com/")?;
    let _ = env.call_method(
        &webview,
        jni::jni_str!("loadUrl"),
        jni::jni_sig!("(Ljava/lang/String;)V"),
        &[JValue::Object(&url)],
    );

    // --- ContentView ---
    let _ = env.call_method(
        activity,
        jni::jni_str!("setContentView"),
        jni::jni_sig!("(Landroid/view/View;)V"),
        &[JValue::Object(&webview)],
    );

    // --- Focus ---
    let _ = env.call_method(
        &webview,
        jni::jni_str!("requestFocus"),
        jni::jni_sig!("()Z"),
        &[],
    );

    Ok(())
}
