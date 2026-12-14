(function () {
  const cfg = window.COINCHECK_CONFIG || {};
  const repoUrl = (cfg.GITHUB_REPOSITORY_URL || "").replace(/\/+$/, "");
  const apkUrl = cfg.APK_DOWNLOAD_URL || "#";
  const appVersion = cfg.APP_VERSION || "v1.0.0";
  const apkSize = cfg.APK_FILE_SIZE || "12 MB";
  const supportedAndroid = cfg.SUPPORTED_ANDROID || "Android 7.0+ (API 24)";

  document.querySelectorAll("[data-app-version]").forEach((el) => {
    el.textContent = appVersion;
  });

  document.querySelectorAll("[data-apk-size]").forEach((el) => {
    el.textContent = apkSize;
  });

  document.querySelectorAll("[data-supported-android]").forEach((el) => {
    el.textContent = supportedAndroid;
  });

  const apkLink = document.getElementById("apkDownloadLink");
  if (apkLink) {
    apkLink.href = apkUrl;
  }

  const allReleasesLink = document.getElementById("allReleasesLink");
  if (allReleasesLink && repoUrl) {
    allReleasesLink.href = `${repoUrl}/releases`;
  }

  const repoLinks = [
    document.getElementById("githubRepoLink"),
    document.getElementById("footerGithubLink"),
  ];
  repoLinks.forEach((link) => {
    if (link && repoUrl) {
      link.href = repoUrl;
    }
  });

  const menuToggle = document.getElementById("mobileMenuToggle");
  const mobileDrawer = document.getElementById("mobileDrawer");

  if (menuToggle && mobileDrawer) {
    menuToggle.addEventListener("click", () => {
      const isOpen = mobileDrawer.classList.toggle("is-open");
      menuToggle.setAttribute("aria-expanded", String(isOpen));
    });

    mobileDrawer.querySelectorAll("a").forEach((anchor) => {
      anchor.addEventListener("click", () => {
        mobileDrawer.classList.remove("is-open");
        menuToggle.setAttribute("aria-expanded", "false");
      });
    });
  }
})();
