# Coincheck Official Website

Static, zero-build website for **Coincheck** designed to match the native Android application's exact light-mode palette, Inter typography, radii, and components.

## Configure Release & Repository URLs

Edit `website/config.js` before deploying:

```js
window.COINCHECK_CONFIG = {
  GITHUB_REPOSITORY_URL: "https://github.com/YOUR_USERNAME/coincheck",
  APK_DOWNLOAD_URL: "https://github.com/YOUR_USERNAME/coincheck/releases/latest/download/Coincheck.apk",
  APP_VERSION: "v1.0.0",
  APK_FILE_SIZE: "12 MB",
  SUPPORTED_ANDROID: "Android 7.0+ (API 24)"
};
```

## Deploy

Deploy the `website/` directory directly to **GitHub Pages**, **Vercel**, **Netlify**, or **Cloudflare Pages** (no build step required; publish directory = `website`).
