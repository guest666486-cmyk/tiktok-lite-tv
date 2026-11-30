package com.tiktoklite.tv;

import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;

public class TikTokChromeClient extends WebChromeClient {
    @Override
    public void onPermissionRequest(PermissionRequest request) {
        request.deny();
    }
}
